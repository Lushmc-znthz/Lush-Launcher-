package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LushSettings
import com.example.ui.components.BuiltInMinecraftScenes
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.MinecraftSceneBackground
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushEmerald

@Composable
fun BackgroundsScreen(
    settings: LushSettings,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onUpdateSettings { it.copy(customWallpaperUri = uri.toString()) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Minecraft Backgrounds",
            subtitle = "10 built-in landscapes + custom image upload",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (settings.customWallpaperUri.isNotBlank()) {
                        OutlinedButton(onClick = { onUpdateSettings { it.copy(customWallpaperUri = "") } }) {
                            Text("Use Scene", fontSize = 11.sp)
                        }
                    }
                    Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload", fontSize = 11.sp)
                    }
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Control Sliders panel (compact left column)
            LushGlassCard(modifier = Modifier.width(210.dp).padding(bottom = 10.dp), padding = 10.dp) {
                Text("ADJUSTMENTS", style = MaterialTheme.typography.labelSmall, color = preset.tertiary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Brightness: ${(settings.backgroundBrightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(value = settings.backgroundBrightness, onValueChange = { v -> onUpdateSettings { it.copy(backgroundBrightness = v) } }, valueRange = 0.4f..1.1f)

                Text("Blur: ${(settings.backgroundBlur * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(value = settings.backgroundBlur, onValueChange = { v -> onUpdateSettings { it.copy(backgroundBlur = v) } }, valueRange = 0f..1f)

                Text("Opacity: ${(settings.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(value = settings.backgroundOpacity, onValueChange = { v -> onUpdateSettings { it.copy(backgroundOpacity = v) } }, valueRange = 0.35f..1f)

                Text("Glass Panel Opacity: ${(settings.cardOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(value = settings.cardOpacity, onValueChange = { v -> onUpdateSettings { it.copy(cardOpacity = v) } }, valueRange = 0.25f..0.90f)

                Text("Position", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("TOP", "CENTER", "BOTTOM").forEach { pos ->
                        FilterChip(
                            selected = settings.backgroundPosition == pos,
                            onClick = { onUpdateSettings { it.copy(backgroundPosition = pos) } },
                            label = { Text(pos.take(3), fontSize = 9.sp) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Animate Scene", style = MaterialTheme.typography.labelMedium, color = preset.onBackground)
                    Switch(checked = settings.backgroundAnimEnabled, onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundAnimEnabled = v) } })
                }
            }

            // 10 Built-in Minecraft Landscape Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(BuiltInMinecraftScenes, key = { it.id }) { scene ->
                    val selected = settings.customWallpaperUri.isBlank() && settings.backgroundSceneId == scene.id
                    Surface(
                        modifier = Modifier
                            .height(92.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateSettings { it.copy(backgroundSceneId = scene.id, customWallpaperUri = "") }
                            },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(if (selected) 2.dp else 0.8.dp, if (selected) preset.tertiary else Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MinecraftSceneBackground(sceneIdOverride = scene.id, isThumbnail = true)
                            Surface(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                                color = Color(0xFF040814).copy(alpha = 0.68f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        scene.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = LushEmerald, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
