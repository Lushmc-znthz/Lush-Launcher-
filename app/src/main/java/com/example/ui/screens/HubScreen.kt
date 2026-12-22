package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald

private data class HubEntry(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun HubScreen(onNavigate: (String) -> Unit) {
    val preset = LocalLushVisuals.current.preset
    val items = listOf(
        HubEntry("accounts", "Accounts & Skins", "Offline profiles, Microsoft OAuth, Skin & Cape Manager", Icons.Rounded.AccountCircle, preset.primary),
        HubEntry("hud", "Lush Client HUD", "Drag FPS, CPS, Keystrokes, Coords, Armor & Crosshair", Icons.Rounded.Tune, preset.tertiary),
        HubEntry("touch", "Touch Controls & Library", "Custom joystick, key mapping & safe JSON sharing", Icons.Rounded.Gamepad, preset.secondary),
        HubEntry("recorder", "Screen Recorder", "Native MediaProjection MP4 recording & gallery", Icons.Rounded.Videocam, LushCrimson),
        HubEntry("performance", "Performance Center", "Live RAM, storage, battery, JVM & graphics presets", Icons.Rounded.Speed, LushEmerald),
        HubEntry("servers", "Server Manager", "Real TCP Minecraft Server List Ping & favorites", Icons.Rounded.Dns, preset.primary),
        HubEntry("downloads", "Download Manager", "Active download queue & verified history", Icons.Rounded.Download, preset.tertiary),
        HubEntry("files", "File & Storage Manager", "Browse versions, mods, recordings & cache safely", Icons.Rounded.Folder, LushAmber),
        HubEntry("settings", "Settings & Diagnostics", "Security, logs, runtime info & reset options", Icons.Rounded.Settings, preset.onSurfaceMuted)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Command Hub",
            subtitle = "LUSH LAUNCHER • Made by LoomingLush"
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.route }) { entry ->
                LushGlassCard(onClick = { onNavigate(entry.route) }, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(entry.accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(entry.icon, contentDescription = entry.title, tint = entry.accent, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                            Text(entry.subtitle, style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = preset.onSurfaceMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
