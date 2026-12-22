package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.FavoriteProjectEntity
import com.example.data.local.InstalledContentEntity
import com.example.data.local.InstalledVersionEntity
import com.example.data.remote.ModrinthProjectHit
import com.example.data.remote.ModrinthVersion
import com.example.domain.DeviceMonitor
import com.example.ui.components.LushEmptyState
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import com.example.ui.viewmodel.ModExploreState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModsExploreScreen(
    explore: ModExploreState,
    installedVersions: List<InstalledVersionEntity>,
    selectedVersionId: String,
    selectedLoader: String,
    installedContent: List<InstalledContentEntity>,
    favorites: List<FavoriteProjectEntity>,
    onSourceChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenProject: (ModrinthProjectHit) -> Unit,
    onCloseProject: () -> Unit,
    onInstallVersion: (ModrinthProjectHit, ModrinthVersion, String, String) -> Unit,
    onToggleFavorite: (ModrinthProjectHit, Boolean) -> Unit,
    onToggleInstalled: (InstalledContentEntity) -> Unit,
    onDeleteInstalled: (InstalledContentEntity) -> Unit,
    onSaveCurseForgeKey: (String) -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    var showInstalled by remember { mutableStateOf(false) }
    var cfKeyInput by remember { mutableStateOf("") }
    var pendingInstall by remember { mutableStateOf<Pair<ModrinthProjectHit, ModrinthVersion>?>(null) }
    var chosenInstanceKey by remember { mutableStateOf("") }
    val favIds = remember(favorites) { favorites.map { it.projectId }.toSet() }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Lush Explore Center",
            subtitle = "Live Modrinth API • Mods, Shaders, Packs • LoomingLush",
            trailing = {
                FilterChip(
                    selected = showInstalled,
                    onClick = { showInstalled = !showInstalled },
                    label = { Text("Installed (${installedContent.size})") }
                )
            }
        )

        if (showInstalled) {
            if (installedContent.isEmpty()) {
                LushEmptyState(
                    icon = Icons.Rounded.Extension,
                    title = "No Content Installed",
                    message = "Search Modrinth for mods, shaders, modpacks, or resource packs and download directly."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(installedContent, key = { it.id }) { item ->
                        LushGlassCard(padding = 14.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!item.iconUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.iconUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = preset.primary, modifier = Modifier.size(36.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = preset.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${item.contentType} • ${item.versionNumber} • MC ${item.gameVersion} • ${DeviceMonitor.formatBytes(item.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(checked = item.isEnabled, onCheckedChange = { onToggleInstalled(item) })
                                IconButton(onClick = { onDeleteInstalled(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson)
                                }
                            }
                        }
                    }
                }
            }
            return@Column
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = explore.source == "MODRINTH",
                    onClick = { onSourceChange("MODRINTH") },
                    label = { Text("Modrinth (Live)") }
                )
                FilterChip(
                    selected = explore.source == "CURSEFORGE",
                    onClick = { onSourceChange("CURSEFORGE") },
                    label = { Text("CurseForge") }
                )
            }

            if (explore.source == "CURSEFORGE") {
                LushGlassCard(borderColor = LushAmber.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = LushAmber)
                        Text("CurseForge API Key Required", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Per CurseForge API terms, direct downloads require a personal Studios API key. Your key is stored encrypted inside Android Keystore. For instant no-key browsing, switch to Modrinth.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = preset.onSurfaceMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = cfKeyInput,
                        onValueChange = { cfKeyInput = it },
                        label = { Text("CurseForge x-api-key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSaveCurseForgeKey(cfKeyInput) }) { Text("Save Key") }
                        FilterChip(selected = false, onClick = { onSourceChange("MODRINTH") }, label = { Text("Browse Modrinth") })
                    }
                }
                return@Column
            }

            OutlinedTextField(
                value = explore.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search Sodium, Iris, Complementary, Faithful…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onSearch, modifier = Modifier.testTag("mod_search_submit")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = preset.primary)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("mod_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "mod" to "Mods",
                        "modpack" to "Modpacks",
                        "shader" to "Shaders",
                        "resourcepack" to "Resource Packs"
                    )
                ) { (key, label) ->
                    FilterChip(
                        selected = explore.category == key,
                        onClick = { onCategoryChange(key) },
                        label = { Text(label) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when {
            explore.isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = preset.primary)
                    Spacer(Modifier.height(10.dp))
                    Text("Fetching from Modrinth…", color = preset.onSurfaceMuted)
                }
            }

            explore.error != null -> {
                LushEmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Modrinth Unavailable",
                    message = explore.error,
                    action = { Button(onClick = onSearch) { Text("Retry") } }
                )
            }

            explore.results.isEmpty() -> {
                LushEmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No Results Found",
                    message = "Try another keyword or category."
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(explore.results, key = { it.projectId }) { hit ->
                        val isFav = favIds.contains(hit.projectId)
                        LushGlassCard(onClick = { onOpenProject(hit) }, padding = 12.dp) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                Surface(
                                    modifier = Modifier.size(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = preset.surfaceElevated,
                                    border = BorderStroke(1.dp, preset.border)
                                ) {
                                    if (!hit.iconUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = hit.iconUrl,
                                            contentDescription = hit.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Extension, contentDescription = null, tint = preset.primary, modifier = Modifier.padding(12.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        hit.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = preset.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "by ${hit.author} • ${formatCompactCount(hit.downloads)} downloads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        hit.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = preset.onSurfaceMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onToggleFavorite(hit, isFav) }) {
                                    Icon(
                                        if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFav) preset.secondary else preset.onSurfaceMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Project Detail & Version Picker Sheet
    explore.selectedProject?.let { project ->
        ModalBottomSheet(
            onDismissRequest = onCloseProject,
            containerColor = preset.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(project.title, style = MaterialTheme.typography.headlineMedium, color = preset.onBackground)
                Text(project.description, style = MaterialTheme.typography.bodyMedium, color = preset.onSurfaceMuted)
                if (project.license != null) {
                    LushStatusPill("License: ${project.license}", LushEmerald)
                }
                Text("Available Versions", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                if (explore.versionsLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(explore.projectVersions, key = { it.id }) { ver ->
                            val primary = ver.files.firstOrNull { it.primary } ?: ver.files.firstOrNull()
                            LushGlassCard(padding = 12.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ver.versionNumber, style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                        Text(
                                            "MC ${ver.gameVersions.take(3).joinToString(", ")} • ${ver.loaders.joinToString(", ").uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = preset.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (primary != null) {
                                            Text(
                                                "${primary.filename} (${DeviceMonitor.formatBytes(primary.size)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = preset.onSurfaceMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        chosenInstanceKey = ""
                                        pendingInstall = project to ver
                                    }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Install", tint = preset.tertiary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Instance Selection & Compatibility Verification Dialog
    pendingInstall?.let { (project, version) ->
        val pType = project.projectType.uppercase()
        val folderName = when (pType) {
            "SHADER" -> "shaderpacks"
            "RESOURCEPACK" -> "resourcepacks"
            "MODPACK" -> "modpacks"
            else -> "mods"
        }
        val candidates = remember(installedVersions, selectedVersionId, selectedLoader) {
            val list = installedVersions.map {
                InstanceTargetOption(
                    key = "${it.versionId}_${it.loaderType.lowercase()}",
                    versionId = it.versionId,
                    loader = it.loaderType.uppercase(),
                    status = it.status
                )
            }.toMutableList()
            val activeKey = "${selectedVersionId}_${selectedLoader.lowercase()}"
            if (list.none { it.key == activeKey }) {
                list.add(0, InstanceTargetOption(activeKey, selectedVersionId, selectedLoader.uppercase(), "ACTIVE PROFILE"))
            }
            list
        }

        val evaluated = remember(candidates, version, installedContent) {
            candidates.map { opt ->
                val verMatch = version.gameVersions.isEmpty() || version.gameVersions.any { gv ->
                    gv == opt.versionId || opt.versionId.startsWith(gv) || gv.startsWith(opt.versionId)
                }
                val isMod = pType == "MOD"
                val loaderMatch = !isMod || version.loaders.isEmpty() ||
                    version.loaders.any { ld -> ld.equals(opt.loader, ignoreCase = true) }
                val isDuplicate = installedContent.any {
                    it.projectId == project.projectId &&
                        it.gameVersion == opt.versionId &&
                        it.loader.equals(opt.loader, ignoreCase = true)
                }
                val reason = when {
                    !verMatch -> "Built for MC ${version.gameVersions.take(2).joinToString(", ")}"
                    !loaderMatch -> "Requires ${version.loaders.joinToString("/").uppercase()}, not ${opt.loader}"
                    isDuplicate -> "Already installed (will overwrite)"
                    else -> "Compatible • → instances/${opt.key}/$folderName"
                }
                Triple(opt, verMatch && loaderMatch, reason)
            }
        }

        val selectedTriple = evaluated.firstOrNull { it.first.key == chosenInstanceKey }
            ?: evaluated.firstOrNull { it.second }
            ?: evaluated.firstOrNull()

        AlertDialog(
            onDismissRequest = { pendingInstall = null },
            containerColor = Color(0xFF071024),
            title = {
                Text(
                    "INSTALL ${pType.replace("RESOURCEPACK", "RESOURCE PACK")}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose the Minecraft instance for ${project.title} (${version.versionNumber}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    evaluated.forEach { (opt, compatible, reason) ->
                        val isSel = selectedTriple?.first?.key == opt.key
                        Surface(
                            onClick = { chosenInstanceKey = opt.key },
                            shape = RoundedCornerShape(5.dp),
                            color = when {
                                isSel && compatible -> preset.primary.copy(alpha = 0.22f)
                                isSel -> LushCrimson.copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.05f)
                            },
                            border = BorderStroke(
                                if (isSel) 1.2.dp else 0.6.dp,
                                when {
                                    isSel && compatible -> preset.tertiary
                                    isSel -> LushCrimson
                                    compatible -> Color.White.copy(alpha = 0.15f)
                                    else -> LushAmber.copy(alpha = 0.32f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    if (compatible) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (compatible) LushEmerald else LushAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Minecraft ${opt.versionId} — ${opt.loader}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        reason,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (compatible) Color.White.copy(alpha = 0.68f) else LushAmber,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedTriple?.second == true,
                    onClick = {
                        val target = selectedTriple?.first ?: return@Button
                        onInstallVersion(project, version, target.versionId, target.loader)
                        pendingInstall = null
                        onCloseProject()
                        showInstalled = true
                    }
                ) { Text("Install") }
            },
            dismissButton = {
                TextButton(onClick = { pendingInstall = null }) { Text("Cancel") }
            }
        )
    }
}

private data class InstanceTargetOption(
    val key: String,
    val versionId: String,
    val loader: String,
    val status: String
)

private fun formatCompactCount(n: Long): String = when {
    n >= 1_000_000L -> String.format("%.1fM", n / 1_000_000f)
    n >= 1_000L -> String.format("%.1fK", n / 1_000f)
    else -> n.toString()
}
