package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LushSettings
import com.example.domain.DiagnosticStatus
import com.example.domain.LaunchPipelineCoordinator
import com.example.domain.RuntimePackageInstaller
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuntimeDiagnosticsScreen(
    settings: LushSettings,
    username: String,
    uuid: String,
    onRetryGameDownload: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var snapshot by remember(settings.selectedVersionId, settings.selectedRenderer) {
        mutableStateOf(LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = false))
    }
    var selectedJavaMajor by remember { mutableIntStateOf(snapshot.requiredJavaMajor) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }

    val archivePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busyMessage = "Installing OpenJDK $selectedJavaMajor…"
                val result = RuntimePackageInstaller.installFromZipUri(
                    context = context,
                    uri = uri,
                    javaMajor = selectedJavaMajor
                ) { prog -> busyMessage = prog }
                busyMessage = null
                snapshot = LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = true)
                onNotify(result.message)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Runtime Diagnostics",
            subtitle = "Live JNI, OpenJDK, GL4ES, LWJGL & GPU verification • LoomingLush",
            onBack = onBack,
            trailing = {
                OutlinedButton(
                    onClick = {
                        snapshot = LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = true)
                        onNotify("Components re-verified.")
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("diag_verify_top")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Verify", fontSize = 11.sp)
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Overall Verdict Banner
            item {
                val verdictColor = if (snapshot.overallReady) LushEmerald else LushAmber
                LushGlassCard(borderColor = verdictColor.copy(alpha = 0.55f), padding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (snapshot.overallReady) "ALL RUNTIME CHECKS READY" else "RUNTIME MISSING — CANNOT LAUNCH IN-APK",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = verdictColor
                            )
                            Text(
                                text = "MC ${snapshot.mcVersion} • Requires OpenJDK ${snapshot.requiredJavaMajor} • LWJGL ${snapshot.requiredLwjglVersion} • ABI ${snapshot.device.primaryAbi}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            busyMessage?.let { msg ->
                                Spacer(Modifier.height(4.dp))
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = preset.tertiary)
                            }
                        }
                        LushStatusPill(
                            if (snapshot.overallReady) DiagnosticStatus.READY.name else DiagnosticStatus.MISSING.name,
                            verdictColor
                        )
                    }
                }
            }

            // Functional Action Buttons
            item {
                LushGlassCard(padding = 12.dp) {
                    Text("RUNTIME ACTIONS", style = MaterialTheme.typography.labelLarge, color = preset.primary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Target JDK:", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.CenterVertically))
                        listOf(8, 17, 21, 25).forEach { major ->
                            FilterChip(
                                selected = selectedJavaMajor == major,
                                onClick = { selectedJavaMajor = major },
                                label = { Text("Java $major", fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (RuntimePackageInstaller.hasBundledJre(context, selectedJavaMajor)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        busyMessage = "Extracting bundled OpenJDK $selectedJavaMajor ARM64…"
                                        val res = RuntimePackageInstaller.installBundledJre(context, selectedJavaMajor) { prog -> busyMessage = prog }
                                        RuntimePackageInstaller.ensureBundledComponentsExtracted(context)
                                        busyMessage = null
                                        snapshot = LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = true)
                                        onNotify(res.message)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LushEmerald, contentColor = Color(0xFF030B18)),
                                modifier = Modifier.testTag("diag_extract_bundled_jre")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Extract Bundled Java $selectedJavaMajor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { archivePicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                            modifier = Modifier.testTag("diag_install_runtime")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Import .zip JDK", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val msg = RuntimePackageInstaller.repairRuntime(context, selectedJavaMajor)
                                    snapshot = LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = true)
                                    onNotify(msg)
                                }
                            },
                            modifier = Modifier.testTag("diag_repair_runtime")
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Repair Runtime", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                snapshot = LaunchPipelineCoordinator.collectDiagnostics(context, settings, forceReloadJni = true)
                                onNotify("Verified all native components & JNI.")
                            },
                            modifier = Modifier.testTag("diag_verify_components")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Verify Components", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = onRetryGameDownload,
                            modifier = Modifier.testTag("diag_retry_download")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Retry Download", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { showLogDialog = true },
                            modifier = Modifier.testTag("diag_view_logs")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("View Logs", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                LaunchPipelineCoordinator.openGameSurface(
                                    context = context,
                                    settings = settings,
                                    javaMajor = snapshot.requiredJavaMajor,
                                    username = username,
                                    uuid = uuid
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (snapshot.overallReady) LushEmerald else preset.primary,
                                contentColor = Color(0xFF030B18)
                            ),
                            modifier = Modifier.testTag("diag_open_surface")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run Surface Diagnostic", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Bundled ARM64 binaries: libpojavexec.so (Amethyst 1.1.7), libng_gl4es.so (HolyGL4ES), libmobileglues.so, liblwjgl*.so (3.3.3 & 3.4.1), libopenal.so, libawt_xawt.so, and OpenJDK 17 / 21 / 25 ARM64 archives (MC 1.17–26.4.1).",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = preset.onSurfaceMuted
                    )
                }
            }

            // 9-Component Status Matrix
            item {
                LushGlassCard(padding = 12.dp) {
                    Text("COMPONENT STATUS MATRIX", style = MaterialTheme.typography.labelLarge, color = preset.tertiary)
                    Spacer(Modifier.height(6.dp))
                    DiagRow("OpenJDK Runtime", "JAVA_HOME: ${snapshot.envConfig.javaHome.substringAfterLast('/')}", snapshot.openJdkStatus)
                    DiagRow("Java Version", "Required: OpenJDK ${snapshot.requiredJavaMajor} for MC ${snapshot.mcVersion}", snapshot.javaVersionStatus)
                    DiagRow("PojavExec / Amethyst", "libpojavexec.so (LGPL-3.0)", snapshot.pojavExecStatus)
                    DiagRow("JNI Native Loader", "${snapshot.jniLoads.count { it.loaded }}/${snapshot.jniLoads.size} loaded via System.loadLibrary", snapshot.jniStatus)
                    DiagRow("HolyGL4ES Renderer", "libng_gl4es.so (${snapshot.envConfig.rendererLibName})", snapshot.gl4esStatus)
                    DiagRow("LWJGL Natives", "Required: LWJGL ${snapshot.requiredLwjglVersion}", snapshot.lwjglStatus)
                    DiagRow("Native Libraries", snapshot.runtimeAudit.nativeLibraryDir.ifBlank { "empty" }, snapshot.nativeLibsStatus)
                    DiagRow("GPU Compatibility", "${snapshot.device.gpuVendor} / ${snapshot.device.gpuRenderer} (${snapshot.device.glEsMajorMinor})", snapshot.gpuStatus)
                    DiagRow("Game Launch Bridge", "GameSurfaceActivity + VMLauncher.launchJVM", snapshot.launchBridgeStatus)
                }
            }

            // Environment Variables Preview
            item {
                LushGlassCard(padding = 12.dp) {
                    Text("CONFIGURED LAUNCH ENVIRONMENT", style = MaterialTheme.typography.labelLarge, color = preset.primary)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color(0xFF020612),
                        border = BorderStroke(0.6.dp, preset.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            snapshot.envConfig.envVars.forEach { (k, v) ->
                                Text(
                                    "$k=$v",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.5.sp),
                                    color = Color.White.copy(alpha = 0.80f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        val logText = remember(showLogDialog, snapshot) { LaunchPipelineCoordinator.readLog(context) }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            containerColor = Color(0xFF071024),
            title = { Text("Diagnostic & Crash Log", color = Color.White) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = logText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                        color = preset.tertiary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Lush Diagnostics Log", logText))
                    onNotify("Diagnostic log copied.")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun DiagRow(title: String, detail: String, status: DiagnosticStatus) {
    val color = when (status) {
        DiagnosticStatus.READY -> LushEmerald
        DiagnosticStatus.INSTALLED -> Color(0xFF38BDF8)
        DiagnosticStatus.MISSING -> LushAmber
        DiagnosticStatus.INCOMPATIBLE,
        DiagnosticStatus.ERROR -> LushCrimson
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            Text(detail, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.62f))
        }
        LushStatusPill(status.name, color)
    }
}
