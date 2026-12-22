package com.example.domain

import android.content.Context
import android.net.Uri
import android.system.Os
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class RuntimeInstallResult(
    val success: Boolean,
    val javaMajor: Int,
    val installDir: String,
    val sha256: String?,
    val extractedFiles: Int,
    val libJvmFound: Boolean,
    val javaBinaryFound: Boolean,
    val message: String
)

/**
 * Real OpenJDK runtime archive installer & repair manager.
 *
 * Supports:
 * 1) Auto-extracting the bundled legitimate OpenJDK 21 ARM64 archive
 *    (assets/components/jre21/jre21-android-arm64.tar.xz) via Commons Compress + Tukaani XZ.
 * 2) User-imported .zip OpenJDK archives via zero-permission Storage Access Framework.
 *
 * Preserves symlinks & POSIX executable flags, prevents path traversal (zip-slip / tar-slip),
 * computes real SHA-256 digests, and verifies ELF magic on libjvm.so.
 */
object RuntimePackageInstaller {

    private val ELF_MAGIC = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())
    const val BUNDLED_JRE17_ASSET = "components/jre17/jre17-android-arm64.tar.xz"
    const val BUNDLED_JRE21_ASSET = "components/jre21/jre21-android-arm64.tar.xz"
    const val BUNDLED_JRE25_ASSET = "components/jre25/jre25-android-arm64.tar.xz"

    fun bundledAssetForJava(javaMajor: Int): String? = when (javaMajor) {
        17 -> BUNDLED_JRE17_ASSET
        21 -> BUNDLED_JRE21_ASSET
        25 -> BUNDLED_JRE25_ASSET
        else -> null
    }

    fun runtimeDir(context: Context, javaMajor: Int): File =
        File(context.filesDir, "runtimes/java$javaMajor")

    fun componentsDir(context: Context): File =
        File(context.filesDir, "components")

    fun manifestFile(context: Context, javaMajor: Int): File =
        File(runtimeDir(context, javaMajor), "lush_runtime_manifest.json")

    fun hasBundledJre(context: Context, javaMajor: Int): Boolean {
        val assetPath = bundledAssetForJava(javaMajor) ?: return false
        return runCatching {
            context.assets.open(assetPath).use { true }
        }.getOrDefault(false)
    }

    fun hasBundledJre21(context: Context): Boolean = hasBundledJre(context, 21)

    fun isJreInstalledAndVerified(context: Context, javaMajor: Int): Boolean {
        val dir = runtimeDir(context, javaMajor)
        val libJvm = listOf(
            File(dir, "lib/server/libjvm.so"),
            File(dir, "lib/aarch64/server/libjvm.so")
        ).firstOrNull { it.exists() }
        return libJvm != null && isValidElf(libJvm)
    }

    /** Extracts bundled LWJGL 3.3.3 & 3.4.1 JARs, LWJGL 3.4.1 ARM64 natives, Caciocavallo 17 JARs, and Log4j security patches. */
    suspend fun ensureBundledComponentsExtracted(context: Context, onProgress: (String) -> Unit = {}): Boolean =
        withContext(Dispatchers.IO) {
            val root = componentsDir(context)
            val marker = File(root, ".lush_components_v2")
            if (marker.exists()) return@withContext true

            val folders = listOf(
                "components/lwjgl3/3.3.3",
                "components/lwjgl3/3.4.1",
                "components/lwjgl-3.4.1-natives/arm64-v8a",
                "components/caciocavallo17",
                "components/security"
            )
            var total = 0
            folders.forEach { assetFolder ->
                val list = runCatching { context.assets.list(assetFolder) }.getOrNull().orEmpty()
                val outDir = File(context.filesDir, assetFolder).apply { mkdirs() }
                list.forEach { fileName ->
                    val target = File(outDir, fileName)
                    if (!target.exists() || target.length() == 0L) {
                        context.assets.open("$assetFolder/$fileName").use { ins ->
                            FileOutputStream(target).use { fos -> ins.copyTo(fos) }
                        }
                        if (fileName.endsWith(".so")) {
                            target.setExecutable(true, false)
                        }
                        total++
                    }
                }
                onProgress("Unpacked $assetFolder ($total files)")
            }
            marker.parentFile?.mkdirs()
            marker.writeText("extracted=$total")
            total > 0
        }

    /** Extracts the real bundled OpenJDK 17, 21, or 25 ARM64 .tar.xz archive cleanly with symlinks & POSIX perms. */
    suspend fun installBundledJre(
        context: Context,
        javaMajor: Int,
        onProgress: (String) -> Unit = {}
    ): RuntimeInstallResult = withContext(Dispatchers.IO) {
        val assetPath = bundledAssetForJava(javaMajor)
        val targetDir = runtimeDir(context, javaMajor)
        if (assetPath == null) {
            return@withContext RuntimeInstallResult(
                success = false,
                javaMajor = javaMajor,
                installDir = targetDir.absolutePath,
                sha256 = null,
                extractedFiles = 0,
                libJvmFound = false,
                javaBinaryFound = false,
                message = "No bundled OpenJDK $javaMajor archive in APK. Import a valid .zip bundle."
            )
        }
        val stagingDir = File(context.filesDir, "runtimes/.staging_java$javaMajor")
        try {
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()
            onProgress("Extracting bundled OpenJDK $javaMajor ARM64…")

            val digest = MessageDigest.getInstance("SHA-256")
            var extracted = 0
            val canonicalRoot = stagingDir.canonicalPath + File.separator
            val buffer = ByteArray(32 * 1024)

            context.assets.open(assetPath).use { assetStream ->
                BufferedInputStream(assetStream, 64 * 1024).use { bis ->
                    XZCompressorInputStream(bis).use { xzis ->
                        TarArchiveInputStream(xzis).use { tais ->
                            var entry = tais.nextEntry
                            while (entry != null) {
                                val cleanName = entry.name.removePrefix("./").trimStart('/')
                                if (cleanName.isNotEmpty()) {
                                    val outFile = File(stagingDir, cleanName)
                                    if (!outFile.canonicalPath.startsWith(canonicalRoot) &&
                                        outFile.canonicalPath != stagingDir.canonicalPath
                                    ) {
                                        throw SecurityException("Blocked unsafe tar path: ${entry.name}")
                                    }
                                    when {
                                        entry.isDirectory -> outFile.mkdirs()
                                        entry.isSymbolicLink -> {
                                            outFile.parentFile?.mkdirs()
                                            if (outFile.exists()) outFile.delete()
                                            runCatching { Os.symlink(entry.linkName, outFile.absolutePath) }
                                        }
                                        else -> {
                                            outFile.parentFile?.mkdirs()
                                            FileOutputStream(outFile).use { fos ->
                                                while (true) {
                                                    val r = tais.read(buffer)
                                                    if (r == -1) break
                                                    digest.update(buffer, 0, r)
                                                    fos.write(buffer, 0, r)
                                                }
                                                fos.flush()
                                            }
                                            if ((entry.mode and 0b001_000_000) != 0 || cleanName.startsWith("bin/")) {
                                                outFile.setExecutable(true, false)
                                            }
                                            extracted++
                                            if (extracted % 40 == 0) {
                                                onProgress("Extracted $extracted OpenJDK $javaMajor files…")
                                            }
                                        }
                                    }
                                }
                                entry = tais.nextEntry
                            }
                        }
                    }
                }
            }

            val libJvm = listOf(
                File(stagingDir, "lib/server/libjvm.so"),
                File(stagingDir, "lib/aarch64/server/libjvm.so")
            ).firstOrNull { it.exists() && isValidElf(it) }
            val javaBin = File(stagingDir, "bin/java").takeIf { it.exists() }
            javaBin?.setExecutable(true, false)

            if (libJvm == null) {
                stagingDir.deleteRecursively()
                return@withContext RuntimeInstallResult(
                    success = false,
                    javaMajor = javaMajor,
                    installDir = targetDir.absolutePath,
                    sha256 = null,
                    extractedFiles = extracted,
                    libJvmFound = false,
                    javaBinaryFound = javaBin != null,
                    message = "Bundled OpenJDK $javaMajor archive extracted but libjvm.so failed ELF verification."
                )
            }

            val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
            if (targetDir.exists()) targetDir.deleteRecursively()
            targetDir.parentFile?.mkdirs()
            if (!stagingDir.renameTo(targetDir)) {
                stagingDir.copyRecursively(targetDir, overwrite = true)
                stagingDir.deleteRecursively()
            }
            manifestFile(context, javaMajor).writeText(
                JSONObject().apply {
                    put("javaMajor", javaMajor)
                    put("source", "AngelAuraMC/angelauramc-openjdk-build (download_jre$javaMajor)")
                    put("sha256", sha256Hex)
                    put("extractedFiles", extracted)
                    put("libJvmVerified", true)
                    put("installedAt", System.currentTimeMillis())
                }.toString(2)
            )
            RuntimeInstallResult(
                success = true,
                javaMajor = javaMajor,
                installDir = targetDir.absolutePath,
                sha256 = sha256Hex,
                extractedFiles = extracted,
                libJvmFound = true,
                javaBinaryFound = javaBin != null,
                message = "OpenJDK $javaMajor ARM64 extracted & ELF-verified ($extracted files)."
            )
        } catch (ex: Exception) {
            stagingDir.deleteRecursively()
            RuntimeInstallResult(
                success = false,
                javaMajor = javaMajor,
                installDir = targetDir.absolutePath,
                sha256 = null,
                extractedFiles = 0,
                libJvmFound = false,
                javaBinaryFound = false,
                message = "OpenJDK $javaMajor extraction failed: ${ex.localizedMessage ?: ex.javaClass.simpleName}"
            )
        }
    }

    suspend fun installBundledJre21(
        context: Context,
        onProgress: (String) -> Unit = {}
    ): RuntimeInstallResult = installBundledJre(context, 21, onProgress)

    suspend fun installFromZipUri(
        context: Context,
        uri: Uri,
        javaMajor: Int,
        onProgress: (String) -> Unit = {}
    ): RuntimeInstallResult = withContext(Dispatchers.IO) {
        val targetDir = runtimeDir(context, javaMajor)
        val stagingDir = File(context.filesDir, "runtimes/.staging_java$javaMajor")
        try {
            onProgress("Validating selected archive…")
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val digest = MessageDigest.getInstance("SHA-256")
            var extractedCount = 0

            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext RuntimeInstallResult(
                    success = false,
                    javaMajor = javaMajor,
                    installDir = targetDir.absolutePath,
                    sha256 = null,
                    extractedFiles = 0,
                    libJvmFound = false,
                    javaBinaryFound = false,
                    message = "Unable to open selected runtime archive."
                )

            input.use { raw ->
                BufferedInputStream(raw, 32 * 1024).use { bis ->
                    val peek = ByteArray(4)
                    bis.mark(4)
                    val readPeek = bis.read(peek)
                    bis.reset()

                    if (readPeek < 4 || peek[0] != 0x50.toByte() || peek[1] != 0x4B.toByte()) {
                        return@withContext RuntimeInstallResult(
                            success = false,
                            javaMajor = javaMajor,
                            installDir = targetDir.absolutePath,
                            sha256 = null,
                            extractedFiles = 0,
                            libJvmFound = false,
                            javaBinaryFound = false,
                            message = "Unsupported archive format. Please select a genuine OpenJDK ARM64 .zip bundle (containing bin/java and lib/server/libjvm.so)."
                        )
                    }

                    ZipInputStream(bis).use { zis ->
                        val canonicalRoot = stagingDir.canonicalPath + File.separator
                        val buffer = ByteArray(16 * 1024)
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val outFile = File(stagingDir, entry.name)
                            if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                                throw SecurityException("Blocked unsafe path in archive: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    while (true) {
                                        val r = zis.read(buffer)
                                        if (r == -1) break
                                        digest.update(buffer, 0, r)
                                        fos.write(buffer, 0, r)
                                    }
                                    fos.flush()
                                }
                                extractedCount++
                                if (extractedCount % 50 == 0) {
                                    onProgress("Extracted $extractedCount files…")
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            }

            if (extractedCount == 0) {
                stagingDir.deleteRecursively()
                return@withContext RuntimeInstallResult(
                    success = false,
                    javaMajor = javaMajor,
                    installDir = targetDir.absolutePath,
                    sha256 = null,
                    extractedFiles = 0,
                    libJvmFound = false,
                    javaBinaryFound = false,
                    message = "Archive was empty. No runtime files were installed."
                )
            }

            onProgress("Verifying ELF binaries & permissions…")
            val topEntries = stagingDir.listFiles().orEmpty()
            val effectiveRoot = if (topEntries.size == 1 && topEntries.first().isDirectory) {
                topEntries.first()
            } else stagingDir

            val libJvm = listOf(
                File(effectiveRoot, "lib/server/libjvm.so"),
                File(effectiveRoot, "lib/aarch64/server/libjvm.so")
            ).firstOrNull { it.exists() && isValidElf(it) }

            val javaBin = File(effectiveRoot, "bin/java").takeIf { it.exists() }
            javaBin?.setExecutable(true, false)

            if (libJvm == null) {
                stagingDir.deleteRecursively()
                return@withContext RuntimeInstallResult(
                    success = false,
                    javaMajor = javaMajor,
                    installDir = targetDir.absolutePath,
                    sha256 = null,
                    extractedFiles = extractedCount,
                    libJvmFound = false,
                    javaBinaryFound = javaBin != null,
                    message = "Archive extracted ($extractedCount files) but no valid ELF libjvm.so was found."
                )
            }

            val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
            if (targetDir.exists()) targetDir.deleteRecursively()
            targetDir.parentFile?.mkdirs()
            if (!effectiveRoot.renameTo(targetDir)) {
                effectiveRoot.copyRecursively(targetDir, overwrite = true)
            }
            if (stagingDir.exists()) stagingDir.deleteRecursively()

            manifestFile(context, javaMajor).writeText(
                JSONObject().apply {
                    put("javaMajor", javaMajor)
                    put("sha256", sha256Hex)
                    put("extractedFiles", extractedCount)
                    put("libJvmVerified", true)
                    put("javaBinaryPresent", javaBin != null)
                    put("installedAt", System.currentTimeMillis())
                }.toString(2)
            )

            RuntimeInstallResult(
                success = true,
                javaMajor = javaMajor,
                installDir = targetDir.absolutePath,
                sha256 = sha256Hex,
                extractedFiles = extractedCount,
                libJvmFound = true,
                javaBinaryFound = javaBin != null,
                message = "OpenJDK $javaMajor installed and ELF-verified ($extractedCount files)."
            )
        } catch (ex: Exception) {
            stagingDir.deleteRecursively()
            RuntimeInstallResult(
                success = false,
                javaMajor = javaMajor,
                installDir = targetDir.absolutePath,
                sha256 = null,
                extractedFiles = 0,
                libJvmFound = false,
                javaBinaryFound = false,
                message = "Runtime install failed: ${ex.localizedMessage ?: ex.javaClass.simpleName}"
            )
        }
    }

    suspend fun repairRuntime(context: Context, javaMajor: Int): String = withContext(Dispatchers.IO) {
        val dir = runtimeDir(context, javaMajor)
        val staging = File(context.filesDir, "runtimes/.staging_java$javaMajor")
        if (staging.exists()) staging.deleteRecursively()
        val javaBin = File(dir, "bin/java")
        if (javaBin.exists()) javaBin.setExecutable(true, false)
        if (isJreInstalledAndVerified(context, javaMajor)) {
            "OpenJDK $javaMajor verified and executable."
        } else if (hasBundledJre(context, javaMajor)) {
            val res = installBundledJre(context, javaMajor)
            res.message
        } else {
            "OpenJDK $javaMajor not installed yet. Import a valid ARM64 OpenJDK .zip archive."
        }
    }

    private fun isValidElf(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            val header = ByteArray(4)
            file.inputStream().use { it.read(header) == 4 } && header.contentEquals(ELF_MAGIC)
        }.getOrDefault(false)
    }
}
