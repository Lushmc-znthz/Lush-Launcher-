package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ServerEntity
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald

@Composable
fun ServersScreen(
    servers: List<ServerEntity>,
    pingingIds: Set<String>,
    onAddOrUpdate: (id: String?, name: String, address: String, port: Int, favorite: Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onPing: (ServerEntity) -> Unit,
    onPingAll: () -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    var showAdd by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var hostInput by remember { mutableStateOf("") }
    var portInput by remember { mutableStateOf("25565") }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    nameInput = ""
                    hostInput = ""
                    portInput = "25565"
                    showAdd = true
                },
                containerColor = preset.primary,
                contentColor = Color(0xFF030B1F)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Server")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LushScreenHeader(
                title = "Lush Server Manager",
                subtitle = "Real TCP Server List Ping • Powered by LoomingLush",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onPingAll) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Ping all servers", tint = preset.primary)
                    }
                }
            )

            if (servers.isEmpty()) {
                LushEmptyState(
                    icon = Icons.Rounded.Dns,
                    title = "No Servers Added",
                    message = "Tap + to add a Minecraft Java server and ping its live status."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(servers, key = { it.id }) { srv ->
                        val isPinging = pingingIds.contains(srv.id)
                        LushGlassCard(padding = 14.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(srv.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                        when {
                                            isPinging -> LushStatusPill("PINGING…", preset.primary)
                                            srv.lastOnline == true -> LushStatusPill("${srv.lastPingMs ?: "?"}ms", LushEmerald)
                                            srv.lastOnline == false -> LushStatusPill("OFFLINE", LushCrimson)
                                            else -> LushStatusPill("UNCHECKED", LushAmber)
                                        }
                                    }
                                    Text("${srv.address}:${srv.port}", style = MaterialTheme.typography.labelSmall, color = preset.primary)
                                    if (!srv.lastPlayersText.isNullOrBlank() || !srv.lastVersionText.isNullOrBlank()) {
                                        Text(
                                            "Players: ${srv.lastPlayersText ?: "-"} • ${srv.lastVersionText ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = preset.onSurfaceMuted
                                        )
                                    }
                                    if (!srv.lastMotd.isNullOrBlank()) {
                                        Text(srv.lastMotd, style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted, maxLines = 2)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { onPing(srv) }, enabled = !isPinging) {
                                    if (isPinging) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ping")
                                }
                                IconButton(onClick = {
                                    onAddOrUpdate(srv.id, srv.name, srv.address, srv.port, !srv.isFavorite)
                                }) {
                                    Icon(
                                        if (srv.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Favorite",
                                        tint = if (srv.isFavorite) LushAmber else preset.onSurfaceMuted
                                    )
                                }
                                IconButton(onClick = { onDelete(srv.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove server", tint = LushCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Minecraft Server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Server Name") }, singleLine = true)
                    OutlinedTextField(value = hostInput, onValueChange = { hostInput = it }, label = { Text("Host / Address (e.g. mc.hypixel.net)") }, singleLine = true)
                    OutlinedTextField(value = portInput, onValueChange = { portInput = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (hostInput.isNotBlank()) {
                        onAddOrUpdate(null, nameInput, hostInput, portInput.toIntOrNull() ?: 25565, false)
                        showAdd = false
                    }
                }) { Text("Add & Ping") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
