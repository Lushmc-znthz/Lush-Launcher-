package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LushSettings
import com.example.domain.DeviceCompatibilityManager
import com.example.domain.DeviceTelemetry
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushMetricTile
import com.example.ui.components.LushProgressBar
import com.example.ui.components.LushScreenHeader
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceScreen(
    settings: LushSettings,
    telemetry: DeviceTelemetry,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val compat = remember(telemetry.availableRamMb, telemetry.freeStorageGb) {
        DeviceCompatibilityManager.inspect(context)
    }
    val safeMaxRam = (telemetry.totalRamMb.toInt() - 1024).coerceIn(1024, 8192)

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Performance",
            subtitle = "Real device compatibility, GPU & JVM tuning • LoomingLush",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onRefreshTelemetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry", tint = preset.primary)
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Device Monitor & Hardware Compatibility
            item {
                LushGlassCard {
                    Text("Device Compatibility & Monitor", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                    Text(
                        "${compat.deviceModel} • Android ${compat.androidRelease} (API ${compat.apiLevel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.onSurfaceMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "GPU: ${compat.gpuVendor} / ${compat.gpuRenderer}",
                        style = MaterialTheme.typography.bodySmall,
                        color = preset.tertiary
                    )
                    Text(
                        "${compat.glEsVersionString} • ${compat.resolutionPx} @ ${compat.refreshRateHz}Hz • ABIs: ${compat.supportedAbis.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = preset.onSurfaceMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("System RAM: ${telemetry.usedRamMb} MB / ${telemetry.totalRamMb} MB (${telemetry.availableRamMb} MB free)", style = MaterialTheme.typography.bodyMedium, color = preset.onBackground)
                    Spacer(Modifier.height(6.dp))
                    LushProgressBar(progress = telemetry.ramUsageFraction, color = preset.tertiary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LushMetricTile(
                            Icons.Rounded.Storage,
                            "FREE DISK",
                            String.format("%.1f GB", telemetry.freeStorageGb),
                            LushEmerald,
                            Modifier.weight(1f)
                        )
                        LushMetricTile(
                            Icons.Rounded.BatteryChargingFull,
                            "BATTERY",
                            "${telemetry.batteryPct}% • ${String.format("%.1f°C", telemetry.batteryTempC)}",
                            LushAmber,
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LushMetricTile(Icons.Rounded.Memory, "CPU CORES", "${telemetry.cpuCores} cores", preset.primary, Modifier.weight(1f))
                        LushMetricTile(Icons.Rounded.Speed, "RECOMMENDED", "${compat.recommendedProfile} • ${compat.recommendedHeapMb}M", preset.secondary, Modifier.weight(1f))
                    }
                    if (compat.compatibilityNotes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        compat.compatibilityNotes.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = preset.onSurfaceMuted)
                        }
                    }
                }
            }

            // Renderer Backend Selection
            item {
                LushGlassCard {
                    Text("Renderer Backend", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Text(
                        "Recommended for this GPU: ${compat.recommendedRenderer} (applied when native runtime is bundled)",
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.onSurfaceMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AUTO" to "Auto (${compat.recommendedRenderer})", "GL4ES" to "GL4ES", "ANGLE" to "ANGLE", "ZINK" to "Zink (Vulkan)").forEach { (key, label) ->
                            FilterChip(
                                selected = settings.selectedRenderer == key,
                                onClick = { onUpdateSettings { it.copy(selectedRenderer = key) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Performance Presets (Low / Balanced / High / Custom)
            item {
                LushGlassCard {
                    Text("Performance Profile", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "LOW_END" to "Low-End",
                            "BALANCED" to "Balanced",
                            "HIGH_PERF" to "High Perf",
                            "CUSTOM" to "Custom"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = settings.performanceProfile == key,
                                onClick = {
                                    onUpdateSettings { s ->
                                        when (key) {
                                            "LOW_END" -> s.copy(
                                                performanceProfile = key,
                                                ramAllocationMb = 1536.coerceAtMost(safeMaxRam),
                                                renderDistance = 6,
                                                simulationDistance = 5,
                                                fpsLimit = 60,
                                                resolutionScale = 0.7f,
                                                particleMode = "Minimal",
                                                mipmapLevel = 0,
                                                lowEndMode = true
                                            )
                                            "HIGH_PERF" -> s.copy(
                                                performanceProfile = key,
                                                ramAllocationMb = 4096.coerceAtMost(safeMaxRam),
                                                renderDistance = 14,
                                                simulationDistance = 10,
                                                fpsLimit = 120,
                                                resolutionScale = 1.0f,
                                                particleMode = "All",
                                                mipmapLevel = 4,
                                                lowEndMode = false
                                            )
                                            "CUSTOM" -> s.copy(performanceProfile = "CUSTOM")
                                            else -> s.copy(
                                                performanceProfile = key,
                                                ramAllocationMb = compat.recommendedHeapMb.coerceAtMost(safeMaxRam),
                                                renderDistance = 10,
                                                simulationDistance = 8,
                                                fpsLimit = 90,
                                                resolutionScale = 0.85f,
                                                particleMode = "Decreased",
                                                mipmapLevel = 2,
                                                lowEndMode = false
                                            )
                                        }
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Honest allocation: JVM heap only uses physically available RAM. Lush Launcher never promises zero lag or uses fake RAM-cleaning boosters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = preset.onSurfaceMuted
                    )
                }
            }

            // Granular Sliders (switches profile to CUSTOM when tweaked)
            item {
                LushGlassCard {
                    Text("RAM Allocation: ${settings.ramAllocationMb} MB", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Slider(
                        value = settings.ramAllocationMb.toFloat().coerceIn(512f, safeMaxRam.toFloat()),
                        onValueChange = { v -> onUpdateSettings { it.copy(performanceProfile = "CUSTOM", ramAllocationMb = (v.toInt() / 128) * 128) } },
                        valueRange = 512f..safeMaxRam.toFloat()
                    )

                    Text("Render Distance: ${settings.renderDistance} chunks", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Slider(
                        value = settings.renderDistance.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(performanceProfile = "CUSTOM", renderDistance = v.toInt()) } },
                        valueRange = 2f..24f
                    )

                    Text("Simulation Distance: ${settings.simulationDistance} chunks", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Slider(
                        value = settings.simulationDistance.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(performanceProfile = "CUSTOM", simulationDistance = v.toInt()) } },
                        valueRange = 2f..16f
                    )

                    Text("FPS Limit: ${settings.fpsLimit}", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Slider(
                        value = settings.fpsLimit.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(performanceProfile = "CUSTOM", fpsLimit = (v.toInt() / 10) * 10) } },
                        valueRange = 30f..240f
                    )

                    Text("Resolution Scale: ${(settings.resolutionScale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    Slider(
                        value = settings.resolutionScale,
                        onValueChange = { v -> onUpdateSettings { it.copy(performanceProfile = "CUSTOM", resolutionScale = v) } },
                        valueRange = 0.5f..1.0f
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VSync", color = preset.onBackground)
                        Switch(checked = settings.vsyncEnabled, onCheckedChange = { v -> onUpdateSettings { it.copy(vsyncEnabled = v) } })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Low-End Launcher Mode", color = preset.onBackground)
                        Switch(checked = settings.lowEndMode, onCheckedChange = { v -> onUpdateSettings { it.copy(lowEndMode = v, reducedMotion = v) } })
                    }
                }
            }
        }
    }
}
