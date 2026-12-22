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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InstalledVersionEntity
import com.example.data.local.LushSettings
import com.example.domain.DeviceMonitor
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import com.example.ui.viewmodel.ManifestUiState

@Composable
fun VersionsScreen(
    manifestState: ManifestUiState,
    installedVersions: List<InstalledVersionEntity>,
    settings: LushSettings,
    onSelectVersion: (String) -> Unit,
    onSelectLoader: (String) -> Unit,
    onInstallOrPlay: (String) -> Unit,
    onRepair: (String) -> Unit,
    onDeleteInstalled: (InstalledVersionEntity) -> Unit,
    onToggleSnapshots: (Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("RELEASE") } // RELEASE, SNAPSHOT, INSTALLED
    var pendingDelete by remember { mutableStateOf<InstalledVersionEntity?>(null) }

    val installedMap = remember(installedVersions) { installedVersions.associateBy { it.versionId } }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Versions & Loaders",
            subtitle = "Official Mojang Manifest • Managed by Lush Launcher",
            trailing = {
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_versions_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh versions", tint = preset.primary)
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search version (e.g. 1.21.4, 1.20.1, 1.8.9)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("version_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("RELEASE" to "Releases", "SNAPSHOT" to "Snapshots", "INSTALLED" to "Installed (${installedVersions.size})")) { (key, label) ->
                    FilterChip(
                        selected = filterTab == key,
                        onClick = {
                            filterTab = key
                            if (key == "SNAPSHOT") onToggleSnapshots(true)
                        },
                        label = { Text(label) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("VANILLA", "FABRIC", "FORGE", "NEOFORGE", "QUILT")) { loader ->
                    FilterChip(
                        selected = settings.selectedLoader == loader,
                        onClick = { onSelectLoader(loader) },
                        label = { Text(loader) }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when {
            filterTab == "INSTALLED" -> {
                if (installedVersions.isEmpty()) {
                    LushEmptyState(
                        icon = Icons.Rounded.Layers,
                        title = "No Versions Installed",
                        message = "Switch to Releases and tap Select or Install to download official Minecraft Java files."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(installedVersions, key = { it.versionId }) { v ->
                            LushGlassCard(
                                borderColor = if (v.versionId == settings.selectedVersionId) preset.primary else null
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Minecraft ${v.versionId}", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                                        Text(
                                            "${v.loaderType} • OpenJDK ${v.javaMajorVersion} • ${DeviceMonitor.formatBytes(v.diskSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = preset.onSurfaceMuted
                                        )
                                    }
                                    LushStatusPill(v.status, if (v.status == "INSTALLED") LushEmerald else LushAmber)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        onSelectVersion(v.versionId)
                                        onInstallOrPlay(v.versionId)
                                    }) {
                                        Text(if (v.versionId == settings.selectedVersionId) "Launch" else "Select")
                                    }
                                    OutlinedButton(onClick = { onRepair(v.versionId) }) {
                                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Repair")
                                    }
                                    IconButton(onClick = { pendingDelete = v }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove version", tint = LushCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            manifestState is ManifestUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = preset.primary)
                    Spacer(Modifier.height(12.dp))
                    Text("Loading official Mojang versions…", color = preset.onSurfaceMuted)
                }
            }

            manifestState is ManifestUiState.Error -> {
                LushEmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Cannot Reach Mojang",
                    message = manifestState.message,
                    action = { Button(onClick = onRefresh) { Text("Retry") } }
                )
            }

            manifestState is ManifestUiState.Success -> {
                val filtered = remember(manifestState.versions, filterTab, search) {
                    manifestState.versions.filter { v ->
                        val typeMatch = when (filterTab) {
                            "SNAPSHOT" -> v.type == "snapshot"
                            else -> v.type == "release"
                        }
                        val queryMatch = search.isBlank() || v.id.contains(search.trim(), ignoreCase = true)
                        typeMatch && queryMatch
                    }.take(80)
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { v ->
                        val installed = installedMap[v.id]
                        val isSelected = settings.selectedVersionId == v.id
                        LushGlassCard(
                            borderColor = if (isSelected) preset.tertiary else null,
                            onClick = { onSelectVersion(v.id) },
                            padding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = v.id,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = preset.onBackground
                                        )
                                        if (v.id == manifestState.latestRelease) {
                                            LushStatusPill("LATEST", preset.tertiary)
                                        }
                                        if (installed != null) {
                                            LushStatusPill("INSTALLED", LushEmerald)
                                        }
                                    }
                                    Text(
                                        text = "${v.type.uppercase()} • Released ${v.releaseTime.take(10)} • ${settings.selectedLoader}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = preset.tertiary)
                                } else {
                                    IconButton(onClick = {
                                        onSelectVersion(v.id)
                                        onInstallOrPlay(v.id)
                                    }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Select and install", tint = preset.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { v ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Minecraft ${v.versionId}?") },
            text = { Text("This removes downloaded files (${DeviceMonitor.formatBytes(v.diskSizeBytes)}) for this version profile. This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteInstalled(v)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}
