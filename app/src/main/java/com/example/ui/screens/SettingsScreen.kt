package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LushSettings
import com.example.overlay.LushFloatingOverlayService
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald

@Composable
fun SettingsScreen(
    settings: LushSettings,
    logs: List<String>,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onResetSettings: () -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val overlayRunning by LushFloatingOverlayService.isRunning.collectAsStateWithLifecycle()
    val overlayPrefs = remember { context.getSharedPreferences(LushFloatingOverlayService.PREFS_NAME, Context.MODE_PRIVATE) }

    var overlaySizeDp by remember { mutableIntStateOf(overlayPrefs.getInt(LushFloatingOverlayService.KEY_SIZE_DP, 44)) }
    var overlayOpacity by remember { mutableFloatStateOf(overlayPrefs.getFloat(LushFloatingOverlayService.KEY_OPACITY, 0.90f)) }
    var showOverlayPermDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Settings & Runtime",
            subtitle = "Floating Overlay • Native Runtime • Security • Logs",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LushGlassCard(borderColor = preset.secondary.copy(alpha = 0.45f), padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(R.drawable.lush_logo),
                            contentDescription = "LUSH LAUNCHER",
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Column {
                            Text("LUSH LAUNCHER • v1.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = preset.onBackground)
                            Text("MADE BY LOOMINGLUSH  •  PROUDLY BUILT IN BANGLADESH", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = preset.secondary)
                            Text("YOUR GAME. YOUR STYLE. YOUR PERFORMANCE.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = preset.onSurfaceMuted)
                        }
                    }
                }
            }

            // Real Floating LUSH In-Game Overlay Manager
            item {
                val hasOverlayPerm = Settings.canDrawOverlays(context)
                LushGlassCard(borderColor = if (overlayRunning) LushEmerald.copy(alpha = 0.5f) else preset.tertiary.copy(alpha = 0.35f), padding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = preset.tertiary, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Floating LUSH Overlay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                Text("Draggable corner icon + 12-item in-game menu", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            }
                        }
                        LushStatusPill(
                            text = if (overlayRunning) "ACTIVE" else if (hasOverlayPerm) "READY" else "NEEDS PERM",
                            color = if (overlayRunning) LushEmerald else if (hasOverlayPerm) preset.tertiary else LushAmber
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Icon Size: ${overlaySizeDp} dp", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                    Slider(
                        value = overlaySizeDp.toFloat(),
                        onValueChange = { v ->
                            overlaySizeDp = v.toInt()
                            overlayPrefs.edit().putInt(LushFloatingOverlayService.KEY_SIZE_DP, overlaySizeDp).apply()
                            LushFloatingOverlayService.refresh(context)
                        },
                        valueRange = 34f..68f
                    )
                    Text("Icon Opacity: ${(overlayOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                    Slider(
                        value = overlayOpacity,
                        onValueChange = { v ->
                            overlayOpacity = v
                            overlayPrefs.edit().putFloat(LushFloatingOverlayService.KEY_OPACITY, v).apply()
                            LushFloatingOverlayService.refresh(context)
                        },
                        valueRange = 0.35f..1f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (!Settings.canDrawOverlays(context)) {
                                    showOverlayPermDialog = true
                                } else if (overlayRunning) {
                                    LushFloatingOverlayService.stop(context)
                                } else {
                                    LushFloatingOverlayService.start(context)
                                }
                            },
                            modifier = Modifier.testTag("toggle_floating_overlay_button")
                        ) {
                            Icon(
                                if (overlayRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (overlayRunning) "Stop Overlay" else if (hasOverlayPerm) "Start Overlay" else "Grant Permission")
                        }
                        if (!hasOverlayPerm) {
                            OutlinedButton(onClick = { showOverlayPermDialog = true }) {
                                Text("Why?", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Honest Open-Source Native Runtime Integration Status (Live ELF Audit)
            item {
                val runtimeAudit = androidx.compose.runtime.remember {
                    com.example.domain.RuntimeEngineManager.inspectRuntime(context, 21)
                }
                LushGlassCard(
                    borderColor = (if (runtimeAudit.canLaunchInProcess) LushEmerald else LushAmber).copy(alpha = 0.45f),
                    padding = 12.dp
                ) {
                    Text(
                        "NATIVE JAVA RUNTIME AUDIT • ${runtimeAudit.devicePrimaryAbi}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (runtimeAudit.canLaunchInProcess) LushEmerald else LushAmber
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Reference upstream: AngelAuraMC/Amethyst-Android (LGPL-3.0, active successor to archived PojavLauncher Sept 2025). Live ELF scan of nativeLibraryDir:",
                        style = MaterialTheme.typography.bodySmall,
                        color = preset.onSurfaceMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    runtimeAudit.components.forEach { comp ->
                        val pillColor = when (comp.status) {
                            com.example.domain.RuntimeComponentStatus.VERIFIED -> LushEmerald
                            com.example.domain.RuntimeComponentStatus.CORRUPT,
                            com.example.domain.RuntimeComponentStatus.INCOMPATIBLE_ABI -> LushCrimson
                            com.example.domain.RuntimeComponentStatus.MISSING -> LushAmber
                        }
                        RuntimeComponentRow(
                            name = "${comp.name} (${comp.expectedVersion})",
                            lib = comp.libraryFile,
                            license = "${comp.license} • ${comp.upstreamSource}",
                            status = comp.status.name,
                            statusColor = pillColor
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "See docs/NATIVE_RUNTIME_INTEGRATION.md for full NDK/CMake build steps, ABI layout, and Google Play DCL compliance notes.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = preset.onSurfaceMuted.copy(alpha = 0.85f)
                    )
                }
            }

            item {
                LushGlassCard(padding = 12.dp) {
                    Text("GENERAL", style = MaterialTheme.typography.labelLarge, color = preset.primary)
                    Spacer(Modifier.height(4.dp))
                    SettingsToggleRow("Notifications", settings.notificationsEnabled) { v -> onUpdateSettings { it.copy(notificationsEnabled = v) } }
                    SettingsToggleRow("Startup Sound", settings.startupSoundEnabled) { v -> onUpdateSettings { it.copy(startupSoundEnabled = v) } }
                    SettingsToggleRow("Reduced Motion", settings.reducedMotion) { v -> onUpdateSettings { it.copy(reducedMotion = v) } }
                    SettingsToggleRow("Show Minecraft Snapshots", settings.showSnapshots) { v -> onUpdateSettings { it.copy(showSnapshots = v) } }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onClearCache) { Text("Clear Launcher Cache") }
                }
            }

            item {
                LushGlassCard(padding = 12.dp) {
                    Text("SECURITY & PRIVACY", style = MaterialTheme.typography.labelLarge, color = preset.tertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Microsoft OAuth tokens and optional CurseForge API keys are encrypted with AES-256-GCM inside Android Keystore. Imported .lushcontrol layouts are strictly schema-validated JSON and never execute code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = preset.onSurfaceMuted
                    )
                }
            }

            item {
                LushGlassCard(padding = 12.dp) {
                    Text("DIAGNOSTIC LOGS", style = MaterialTheme.typography.labelLarge, color = preset.primary)
                    Spacer(Modifier.height(4.dp))
                    SettingsToggleRow("Verbose Logging", settings.keepAppLogVerbose) { v -> onUpdateSettings { it.copy(keepAppLogVerbose = v) } }
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF020612),
                        border = BorderStroke(0.6.dp, preset.border)
                    ) {
                        Text(
                            text = logs.take(16).joinToString("\n"),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp),
                            color = preset.tertiary,
                            modifier = Modifier.fillMaxWidth().padding(8.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { showResetConfirm = true }) {
                        Text("Reset All Settings", color = LushCrimson)
                    }
                }
            }
        }
    }

    if (showOverlayPermDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermDialog = false },
            containerColor = Color(0xFF071024),
            title = { Text("Enable Floating LUSH Menu", color = Color.White) },
            text = {
                Text(
                    "Android requires 'Display over other apps' permission so the small draggable LUSH icon and 12-item quick menu can appear above running games. You can turn it off anytime from Settings or the overlay itself.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f)
                )
            },
            confirmButton = {
                Button(onClick = {
                    showOverlayPermDialog = false
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }) { Text("Open Permission") }
            },
            dismissButton = { TextButton(onClick = { showOverlayPermDialog = false }) { Text("Cancel") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?") },
            text = { Text("Restores Sakura Blue defaults. Installed Minecraft files and accounts will be preserved.") },
            confirmButton = {
                Button(onClick = { showResetConfirm = false; onResetSettings() }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun RuntimeComponentRow(name: String, lib: String, license: String, status: String, statusColor: Color = LushAmber) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("$name ($lib)", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(license, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.55f))
        }
        LushStatusPill(status, statusColor)
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val preset = LocalLushVisuals.current.preset
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = preset.onBackground)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
