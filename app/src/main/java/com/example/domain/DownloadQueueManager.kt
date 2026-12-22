package com.example.domain

import android.content.Context
import com.example.data.local.DownloadHistoryDao
import com.example.data.local.DownloadHistoryEntity
import com.example.data.local.InstalledContentDao
import com.example.data.local.InstalledContentEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class ActiveDownloadTask(
    val id: String,
    val title: String,
    val category: String,
    val fileName: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: String = "DOWNLOADING", // QUEUED, DOWNLOADING, VERIFYING, COMPLETED, FAILED, CANCELLED
    val error: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

class DownloadQueueManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val contentDao: InstalledContentDao,
    private val historyDao: DownloadHistoryDao,
    private val soundEngine: LushSoundEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val _tasks = MutableStateFlow<List<ActiveDownloadTask>>(emptyList())
    val tasks: StateFlow<List<ActiveDownloadTask>> = _tasks.asStateFlow()

    fun enqueueContentDownload(
        projectId: String,
        title: String,
        author: String,
        contentType: String, // MOD, MODPACK, SHADER, RESOURCEPACK
        versionNumber: String,
        gameVersion: String,
        loader: String,
        fileName: String,
        downloadUrl: String,
        expectedSize: Long,
        expectedSha1: String?,
        iconUrl: String?
    ) {
        val taskId = UUID.randomUUID().toString()
        val task = ActiveDownloadTask(
            id = taskId,
            title = title,
            category = contentType,
            fileName = fileName,
            totalBytes = expectedSize,
            status = "DOWNLOADING"
        )
        _tasks.update { listOf(task) + it }

        val folderName = when (contentType.uppercase()) {
            "SHADER" -> "shaderpacks"
            "RESOURCEPACK" -> "resourcepacks"
            "MODPACK" -> "modpacks"
            else -> "mods"
        }
        val destDir = File(context.filesDir, "minecraft/instances/${gameVersion}_${loader.lowercase()}/$folderName").apply {
            mkdirs()
        }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-+]"), "_").ifBlank { "${projectId}.bin" }
        val destFile = File(destDir, safeName)

        val job = scope.launch {
            try {
                val req = Request.Builder().url(downloadUrl).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} from download host")
                    val contentLen = resp.body?.contentLength()?.takeIf { it > 0 } ?: expectedSize
                    val input = resp.body?.byteStream() ?: throw IllegalStateException("Empty stream")
                    val buf = ByteArray(16 * 1024)
                    var readTotal = 0L
                    var lastTickNs = System.nanoTime()
                    var lastTickBytes = 0L
                    FileOutputStream(destFile).use { out ->
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            out.write(buf, 0, r)
                            readTotal += r
                            val now = System.nanoTime()
                            val elapsed = now - lastTickNs
                            if (elapsed >= 200_000_000L) {
                                val speed = (((readTotal - lastTickBytes) * 1_000_000_000.0) / elapsed).toLong()
                                lastTickNs = now
                                lastTickBytes = readTotal
                                updateTask(taskId) {
                                    it.copy(
                                        downloadedBytes = readTotal,
                                        totalBytes = contentLen.coerceAtLeast(readTotal),
                                        speedBytesPerSec = speed
                                    )
                                }
                            }
                        }
                        out.flush()
                    }
                }

                updateTask(taskId) { it.copy(status = "VERIFYING", speedBytesPerSec = 0L) }
                if (!expectedSha1.isNullOrBlank()) {
                    val actual = sha1(destFile)
                    if (!actual.equals(expectedSha1, ignoreCase = true)) {
                        destFile.delete()
                        throw IllegalStateException("SHA-1 verification failed for $safeName")
                    }
                }

                contentDao.upsert(
                    InstalledContentEntity(
                        id = "${projectId}_${gameVersion}_${loader}",
                        projectId = projectId,
                        title = title,
                        author = author,
                        contentType = contentType.uppercase(),
                        source = "MODRINTH",
                        versionNumber = versionNumber,
                        gameVersion = gameVersion,
                        loader = loader,
                        fileName = safeName,
                        filePath = destFile.absolutePath,
                        fileSizeBytes = destFile.length(),
                        sha1 = expectedSha1,
                        iconUrl = iconUrl,
                        isEnabled = true
                    )
                )
                historyDao.upsert(
                    DownloadHistoryEntity(
                        id = taskId,
                        title = title,
                        category = contentType.uppercase(),
                        fileName = safeName,
                        totalBytes = destFile.length(),
                        downloadedBytes = destFile.length(),
                        status = "COMPLETED"
                    )
                )
                updateTask(taskId) {
                    it.copy(
                        downloadedBytes = destFile.length(),
                        totalBytes = destFile.length(),
                        status = "COMPLETED"
                    )
                }
                soundEngine.playDownloadComplete()
            } catch (ex: Exception) {
                val msg = ex.localizedMessage ?: "Download failed"
                updateTask(taskId) { it.copy(status = "FAILED", error = msg, speedBytesPerSec = 0L) }
                historyDao.upsert(
                    DownloadHistoryEntity(
                        id = taskId,
                        title = title,
                        category = contentType.uppercase(),
                        fileName = safeName,
                        totalBytes = expectedSize,
                        downloadedBytes = 0L,
                        status = "FAILED",
                        errorMessage = msg
                    )
                )
                soundEngine.playError()
            } finally {
                activeJobs.remove(taskId)
            }
        }
        activeJobs[taskId] = job
    }

    fun cancelTask(taskId: String) {
        activeJobs[taskId]?.cancel()
        activeJobs.remove(taskId)
        updateTask(taskId) { it.copy(status = "CANCELLED", speedBytesPerSec = 0L) }
    }

    fun clearFinished() {
        _tasks.update { list -> list.filter { it.status == "DOWNLOADING" || it.status == "QUEUED" || it.status == "VERIFYING" } }
    }

    private fun updateTask(id: String, transform: (ActiveDownloadTask) -> ActiveDownloadTask) {
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private fun sha1(file: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { ins ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val r = ins.read(buf)
                if (r == -1) break
                md.update(buf, 0, r)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
