package com.example.domain

import android.content.Context
import android.content.Intent
import com.example.data.local.LushSettings
import com.example.game.GameSurfaceActivity
import java.io.File

data class DiagnosticsSnapshot(
    val mcVersion: String,
    val requiredJavaMajor: Int,
    val requiredLwjglVersion: String,
    val device: DeviceCompatibilityProfile,
    val runtimeAudit: RuntimeAuditResult,
    val jniLoads: List<NativeLoadResult>,
    val envConfig: RuntimeEnvironmentConfig,
    val openJdkStatus: DiagnosticStatus,
    val javaVersionStatus: DiagnosticStatus,
    val pojavExecStatus: DiagnosticStatus,
    val jniStatus: DiagnosticStatus,
    val gl4esStatus: DiagnosticStatus,
    val lwjglStatus: DiagnosticStatus,
    val nativeLibsStatus: DiagnosticStatus,
    val gpuStatus: DiagnosticStatus,
    val launchBridgeStatus: DiagnosticStatus,
    val overallReady: Boolean,
    val lastLog: String
)

/**
 * Coordinates real component verification, persistent crash/launch logging,
 * and handoff into GameSurfaceActivity when launching Minecraft Java Edition.
 */
object LaunchPipelineCoordinator {

    private fun logFile(context: Context): File =
        File(context.filesDir, "logs/latest_launch.log").apply { parentFile?.mkdirs() }

    fun writeLog(context: Context, content: String) {
        runCatching { logFile(context).writeText(content) }
    }

    fun readLog(context: Context): String {
        return runCatching {
            val f = logFile(context)
            if (f.exists()) f.readText() else "No launch log recorded yet. Tap Verify Components or Launch Check to generate one."
        }.getOrDefault("Unable to read launch log.")
    }

    fun collectDiagnostics(
        context: Context,
        settings: LushSettings,
        forceReloadJni: Boolean = false
    ): DiagnosticsSnapshot {
        val mcVer = settings.selectedVersionId
        val javaMajor = NativeBridgeLoader.requiredJavaMajor(mcVer)
        val lwjglVer = NativeBridgeLoader.requiredLwjglVersion(mcVer)
        val device = DeviceCompatibilityManager.inspect(context)
        val runtime = RuntimeEngineManager.inspectRuntime(context, javaMajor)
        val jniLoads = NativeBridgeLoader.tryLoadAll(forceRefresh = forceReloadJni)
        val effectiveRenderer = if (settings.selectedRenderer == "AUTO") device.recommendedRenderer else settings.selectedRenderer
        val env = NativeBridgeLoader.buildEnvironment(context, mcVer, javaMajor, effectiveRenderer)

        fun mapCompStatus(id: String): DiagnosticStatus {
            val comp = runtime.components.firstOrNull { it.id == id } ?: return DiagnosticStatus.MISSING
            return when (comp.status) {
                RuntimeComponentStatus.VERIFIED -> DiagnosticStatus.INSTALLED
                RuntimeComponentStatus.CORRUPT -> DiagnosticStatus.ERROR
                RuntimeComponentStatus.INCOMPATIBLE_ABI -> DiagnosticStatus.INCOMPATIBLE
                RuntimeComponentStatus.MISSING -> DiagnosticStatus.MISSING
            }
        }

        val openJdkStatus = mapCompStatus("openjdk_$javaMajor")
        val javaBinOk = File(env.javaBinary).let { it.exists() && it.canExecute() }
        val javaVersionStatus = when {
            openJdkStatus == DiagnosticStatus.INSTALLED && javaBinOk -> DiagnosticStatus.READY
            openJdkStatus == DiagnosticStatus.INSTALLED -> DiagnosticStatus.INSTALLED
            else -> openJdkStatus
        }

        val pojavLoad = jniLoads.firstOrNull { it.libraryName == "pojavexec" }
        val pojavExecStatus = if (pojavLoad?.loaded == true) DiagnosticStatus.READY else mapCompStatus("pojavexec")

        val anyJniLoaded = jniLoads.any { it.loaded }
        val jniStatus = when {
            jniLoads.all { it.loaded } -> DiagnosticStatus.READY
            anyJniLoaded -> DiagnosticStatus.INSTALLED
            else -> DiagnosticStatus.MISSING
        }

        val gl4esLoad = jniLoads.firstOrNull { it.libraryName == "ng_gl4es" }
        val gl4esStatus = if (gl4esLoad?.loaded == true) DiagnosticStatus.READY else mapCompStatus("gl4es")

        val lwjglLoad = jniLoads.firstOrNull { it.libraryName == "lwjgl" }
        val lwjglStatus = if (lwjglVer == "3.4.1") {
            mapCompStatus("lwjgl341")
        } else if (lwjglLoad?.loaded == true) {
            DiagnosticStatus.READY
        } else {
            mapCompStatus("lwjgl3")
        }

        val nativeLibsStatus = when {
            runtime.canLaunchInProcess && anyJniLoaded -> DiagnosticStatus.READY
            runtime.canLaunchInProcess -> DiagnosticStatus.INSTALLED
            else -> DiagnosticStatus.MISSING
        }

        val esNum = device.glEsMajorMinor.toFloatOrNull() ?: 2.0f
        val gpuStatus = when {
            esNum >= 3.0f && !device.gpuRenderer.contains("SwiftShader", ignoreCase = true) -> DiagnosticStatus.READY
            esNum >= 2.0f -> DiagnosticStatus.INSTALLED
            else -> DiagnosticStatus.INCOMPATIBLE
        }

        val jreReady = javaBinOk || RuntimePackageInstaller.hasBundledJre(context, javaMajor)
        val lwjglReady = lwjglStatus == DiagnosticStatus.READY || lwjglStatus == DiagnosticStatus.INSTALLED
        val overallReady = runtime.canLaunchInProcess && jreReady &&
            pojavExecStatus == DiagnosticStatus.READY &&
            gl4esStatus == DiagnosticStatus.READY &&
            lwjglReady

        val launchBridgeStatus = if (overallReady) DiagnosticStatus.READY else DiagnosticStatus.MISSING

        val diagText = buildString {
            appendLine("=== LUSH LAUNCHER RUNTIME DIAGNOSTICS ===")
            appendLine("MC Version: $mcVer | Required Java: OpenJDK $javaMajor | Required LWJGL: $lwjglVer")
            appendLine("Device: ${device.deviceModel} | Android ${device.androidRelease} (API ${device.apiLevel}) | ABI: ${device.primaryAbi}")
            appendLine("GPU: ${device.gpuVendor} / ${device.gpuRenderer} (${device.glEsVersionString})")
            appendLine("JAVA_HOME: ${env.javaHome}")
            appendLine("nativeLibraryDir: ${runtime.nativeLibraryDir}")
            appendLine("Statuses -> OpenJDK=$openJdkStatus, Java=$javaVersionStatus, PojavExec=$pojavExecStatus, JNI=$jniStatus, GL4ES=$gl4esStatus, LWJGL=$lwjglStatus, GPU=$gpuStatus, Bridge=$launchBridgeStatus")
            jniLoads.forEach {
                appendLine("  lib=${it.soname} loaded=${it.loaded} err=${it.error ?: "none"}")
            }
        }
        writeLog(context, diagText)

        return DiagnosticsSnapshot(
            mcVersion = mcVer,
            requiredJavaMajor = javaMajor,
            requiredLwjglVersion = lwjglVer,
            device = device,
            runtimeAudit = runtime,
            jniLoads = jniLoads,
            envConfig = env,
            openJdkStatus = openJdkStatus,
            javaVersionStatus = javaVersionStatus,
            pojavExecStatus = pojavExecStatus,
            jniStatus = jniStatus,
            gl4esStatus = gl4esStatus,
            lwjglStatus = lwjglStatus,
            nativeLibsStatus = nativeLibsStatus,
            gpuStatus = gpuStatus,
            launchBridgeStatus = launchBridgeStatus,
            overallReady = overallReady,
            lastLog = diagText
        )
    }

    fun openGameSurface(
        context: Context,
        settings: LushSettings,
        javaMajor: Int,
        username: String,
        uuid: String
    ) {
        val intent = Intent(context, GameSurfaceActivity::class.java).apply {
            putExtra(GameSurfaceActivity.EXTRA_VERSION_ID, settings.selectedVersionId)
            putExtra(GameSurfaceActivity.EXTRA_LOADER, settings.selectedLoader)
            putExtra(GameSurfaceActivity.EXTRA_JAVA_MAJOR, javaMajor)
            putExtra(GameSurfaceActivity.EXTRA_RENDERER, settings.selectedRenderer)
            putExtra(GameSurfaceActivity.EXTRA_RAM_MB, settings.ramAllocationMb)
            putExtra(GameSurfaceActivity.EXTRA_USERNAME, username)
            putExtra(GameSurfaceActivity.EXTRA_UUID, uuid)
            putExtra(GameSurfaceActivity.EXTRA_JVM_ARGS, settings.customJvmArgs)
        }
        context.startActivity(intent)
    }
}
