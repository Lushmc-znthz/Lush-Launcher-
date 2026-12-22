package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.LushSettings
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.BuiltInLushThemes
import com.example.ui.theme.LocalLushVisuals

@Composable
fun ThemeAndMediaStudioScreen(
    settings: LushSettings,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onTestStartupSound: () -> Unit,
    onTestClickSound: () -> Unit,
    onOpenHudEditor: () -> Unit,
    onOpenTouchEditor: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    var tab by remember { mutableStateOf("THEMES") } // THEMES, ANIMATION, SOUND, CLIENT

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateSettings { it.copy(customWallpaperUri = uri.toString()) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Studio",
            subtitle = "Themes • Animations • Audio • Made by LoomingLush"
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = tab == "THEMES", onClick = { tab = "THEMES" }, label = { Text("Themes") })
            FilterChip(selected = tab == "ANIMATION", onClick = { tab = "ANIMATION" }, label = { Text("Motion") })
            FilterChip(selected = tab == "SOUND", onClick = { tab = "SOUND" }, label = { Text("Sound") })
            FilterChip(selected = tab == "CLIENT", onClick = { tab = "CLIENT" }, label = { Text("Client") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                "THEMES" -> {
                    item {
                        LushGlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Custom Wallpaper", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                    Text(
                                        if (settings.customWallpaperUri.isBlank()) "Using built-in Sakura Blue atmosphere" else "Custom image active",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                Button(onClick = {
                                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick")
                                }
                            }
                            if (settings.customWallpaperUri.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { onUpdateSettings { it.copy(customWallpaperUri = "") } }) {
                                    Text("Clear Wallpaper")
                                }
                            }
                        }
                    }

                    item {
                        Text("Built-In Themes", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                    }

                    items(BuiltInLushThemes, key = { it.id }) { theme ->
                        val active = settings.themeId == theme.id
                        LushGlassCard(
                            borderColor = if (active) theme.tertiary else null,
                            onClick = {
                                onTestClickSound()
                                onUpdateSettings { it.copy(themeId = theme.id) }
                            },
                            padding = 12.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .background(
                                            Brush.linearGradient(listOf(theme.backgroundStart, theme.primary, theme.secondary)),
                                            RoundedCornerShape(14.dp)
                                        )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(theme.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                        LushStatusPill(theme.badgeLabel, theme.primary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                                        listOf(theme.primary, theme.secondary, theme.tertiary, theme.backgroundEnd).forEach { c ->
                                            Box(modifier = Modifier.size(14.dp).background(c, CircleShape))
                                        }
                                    }
                                }
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = theme.tertiary)
                                }
                            }
                        }
                    }

                    item {
                        LushGlassCard {
                            Text("Surface & Scale Customization", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                            Spacer(Modifier.height(6.dp))
                            Text("Card Opacity: ${(settings.cardOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Slider(value = settings.cardOpacity, onValueChange = { v -> onUpdateSettings { it.copy(cardOpacity = v) } }, valueRange = 0.5f..1f)

                            Text("Card Corner Radius: ${settings.cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Slider(value = settings.cornerRadiusDp, onValueChange = { v -> onUpdateSettings { it.copy(cornerRadiusDp = v) } }, valueRange = 8f..28f)

                            Text("Interface Scale: ${(settings.uiScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Slider(value = settings.uiScale, onValueChange = { v -> onUpdateSettings { it.copy(uiScale = v) } }, valueRange = 0.88f..1.14f)

                            Text("Wallpaper Brightness: ${(settings.backgroundBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Slider(value = settings.backgroundBrightness, onValueChange = { v -> onUpdateSettings { it.copy(backgroundBrightness = v) } }, valueRange = 0.4f..1.4f)
                        }
                    }
                }

                "ANIMATION" -> {
                    item {
                        LushGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = preset.secondary)
                                Text("Animation Studio", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Startup Intro Style", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("SAKURA_BURST" to "Sakura Burst", "CYAN_WARP" to "Cyan Warp", "MINIMAL_FADE" to "Minimal").forEach { (k, label) ->
                                    FilterChip(
                                        selected = settings.startupIntroStyle == k,
                                        onClick = { onUpdateSettings { it.copy(startupIntroStyle = k) } },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Particle Quality", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Low", 1 to "Balanced", 2 to "High").forEach { (q, label) ->
                                    FilterChip(
                                        selected = settings.animationQuality == q,
                                        onClick = { onUpdateSettings { it.copy(animationQuality = q) } },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            StudioSwitch("Sakura Petals", settings.sakuraPetalsEnabled) { v -> onUpdateSettings { it.copy(sakuraPetalsEnabled = v) } }
                            StudioSwitch("Ambient Blue Particles", settings.particlesEnabled) { v -> onUpdateSettings { it.copy(particlesEnabled = v) } }
                            StudioSwitch("Page Transitions", settings.pageTransitionsEnabled) { v -> onUpdateSettings { it.copy(pageTransitionsEnabled = v) } }
                            StudioSwitch("Reduced Motion Mode", settings.reducedMotion) { v -> onUpdateSettings { it.copy(reducedMotion = v) } }
                        }
                    }
                }

                "SOUND" -> {
                    item {
                        LushGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (settings.masterMute) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = preset.tertiary
                                )
                                Text("Sound Studio (Original Audio)", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                            }
                            Spacer(Modifier.height(8.dp))
                            StudioSwitch("Master Mute (Silent Mode)", settings.masterMute) { v -> onUpdateSettings { it.copy(masterMute = v) } }
                            Text("Master Volume: ${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                            Slider(value = settings.masterVolume, onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } }, valueRange = 0f..1f)

                            StudioSwitch("Startup Chime", settings.startupSoundEnabled) { v -> onUpdateSettings { it.copy(startupSoundEnabled = v) } }
                            StudioSwitch("UI Button Clicks", settings.uiClickSoundEnabled) { v -> onUpdateSettings { it.copy(uiClickSoundEnabled = v) } }
                            StudioSwitch("Navigation Swooshes", settings.navSoundEnabled) { v -> onUpdateSettings { it.copy(navSoundEnabled = v) } }
                            StudioSwitch("Download Complete Chime", settings.downloadCompleteSoundEnabled) { v -> onUpdateSettings { it.copy(downloadCompleteSoundEnabled = v) } }
                            StudioSwitch("Game Launch Chord", settings.launchSoundEnabled) { v -> onUpdateSettings { it.copy(launchSoundEnabled = v) } }

                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onTestStartupSound, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview Intro")
                                }
                                OutlinedButton(onClick = onTestClickSound, modifier = Modifier.weight(1f)) {
                                    Text("Test Click")
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        LushGlassCard(onClick = onOpenHudEditor, borderColor = preset.tertiary.copy(alpha = 0.5f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = preset.tertiary, modifier = Modifier.size(32.dp))
                                Column {
                                    Text("Lush Client HUD Editor", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                                    Text("Drag FPS, CPS, Keystrokes, Coords, Ping, Armor, Crosshair & Modules.", style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted)
                                }
                            }
                        }
                    }
                    item {
                        LushGlassCard(onClick = onOpenTouchEditor, borderColor = preset.secondary.copy(alpha = 0.5f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = preset.secondary, modifier = Modifier.size(32.dp))
                                Column {
                                    Text("Custom Touch Controls & Community Library", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                                    Text("Resize buttons, remap joystick/keys, import & share safe JSON layouts.", style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val preset = LocalLushVisuals.current.preset
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = preset.onBackground)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
