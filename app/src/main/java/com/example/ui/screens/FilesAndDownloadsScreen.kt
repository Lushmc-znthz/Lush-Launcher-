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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadHistoryEntity
import com.example.domain.ActiveDownloadTask
import com.example.domain.DeviceMonitor
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushProgressBar
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import java.io.File

@Composable
fun FilesAndDownloadsScreen(
    initialTab: String = "DOWNLOADS",
    activeDownloads: List<ActiveDownloadTask>,
    history: List<DownloadHistoryEntity>,
    onCancelTask: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
    var currentDir by remember { mutableStateOf(context.filesDir) }
    var pendingDelete by remember { mutableStateOf<File?>(null) }

    val entries = remember(currentDir, tab) {
        currentDir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })).orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = if (tab == "DOWNLOADS") "Lush Downloads" else "Lush Files & Storage",
            subtitle = if (tab == "DOWNLOADS") "Active queue & verified history • LoomingLush" else "App-managed storage • Safe deletions • LoomingLush",
            onBack = onBack,
            trailing = {
                if (tab == "DOWNLOADS" && history.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = preset.secondary)
                    }
                }
            }
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = tab == "DOWNLOADS", onClick = { tab = "DOWNLOADS" }, label = { Text("Downloads") })
            FilterChip(selected = tab == "FILES", onClick = { tab = "FILES" }, label = { Text("Files & Storage") })
        }

        if (tab == "DOWNLOADS") {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeDownloads.isNotEmpty()) {
                    item { Text("Active Queue", style = MaterialTheme.typography.titleMedium, color = preset.onBackground) }
                    items(activeDownloads, key = { it.id }) { t ->
                        LushGlassCard(padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                    Text(
                                        "${t.category} • ${DeviceMonitor.formatBytes(t.downloadedBytes)} / ${DeviceMonitor.formatBytes(t.totalBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                if (t.status == "DOWNLOADING") {
                                    IconButton(onClick = { onCancelTask(t.id) }) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", tint = LushCrimson)
                                    }
                                } else {
                                    LushStatusPill(
                                        t.status,
                                        when (t.status) {
                                            "COMPLETED" -> LushEmerald
                                            "FAILED" -> LushCrimson
                                            else -> LushAmber
                                        }
                                    )
                                }
                            }
                            if (t.status == "DOWNLOADING" || t.status == "VERIFYING") {
                                Spacer(Modifier.height(6.dp))
                                LushProgressBar(t.progress)
                            }
                            t.error?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(it, style = MaterialTheme.typography.labelSmall, color = LushCrimson)
                            }
                        }
                    }
                }

                item { Text("Download History (${history.size})", style = MaterialTheme.typography.titleMedium, color = preset.onBackground) }
                if (history.isEmpty()) {
                    item {
                        LushEmptyState(
                            icon = Icons.Rounded.Download,
                            title = "No Downloads Yet",
                            message = "Game installations, mods, shaders, and resource packs will appear here."
                        )
                    }
                } else {
                    items(history, key = { it.id }) { h ->
                        LushGlassCard(padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.title, style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                    Text(
                                        "${h.category} • ${h.fileName} • ${DeviceMonitor.formatBytes(h.downloadedBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                LushStatusPill(h.status, if (h.status == "COMPLETED") LushEmerald else LushCrimson)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    LushGlassCard(padding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Path: ${currentDir.name}", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                Text(
                                    "Total: ${DeviceMonitor.formatBytes(DeviceMonitor.folderSize(currentDir))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = preset.primary
                                )
                            }
                            if (currentDir != context.filesDir) {
                                TextButton(onClick = { currentDir = currentDir.parentFile ?: context.filesDir }) { Text("Up") }
                            }
                            TextButton(onClick = onClearCache) { Text("Clear Cache") }
                        }
                    }
                }
                if (entries.isEmpty()) {
                    item {
                        LushEmptyState(
                            icon = Icons.Rounded.Folder,
                            title = "Folder Empty",
                            message = "Installed versions, mods, skins, and recordings are organized here."
                        )
                    }
                } else {
                    items(entries, key = { it.absolutePath }) { f ->
                        LushGlassCard(
                            onClick = { if (f.isDirectory) currentDir = f },
                            padding = 12.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (f.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (f.isDirectory) preset.primary else preset.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.bodyLarge, color = preset.onBackground)
                                    Text(
                                        if (f.isDirectory) "${f.listFiles()?.size ?: 0} items • ${DeviceMonitor.formatBytes(DeviceMonitor.folderSize(f))}"
                                        else DeviceMonitor.formatBytes(f.length()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                IconButton(onClick = { pendingDelete = f }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete '${f.name}'?") },
            text = { Text("This permanently deletes this file or folder from Lush Launcher's storage.") },
            confirmButton = {
                Button(onClick = {
                    val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
                    onNotify(if (ok) "Deleted ${f.name}" else "Could not delete ${f.name}")
                    pendingDelete = null
                    currentDir = File(currentDir.absolutePath) // trigger refresh
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}
