package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CapeHistoryEntity
import com.example.data.local.LushSettings
import com.example.data.local.SkinHistoryEntity
import com.example.domain.BuiltInCapes
import com.example.domain.BuiltInSkins
import com.example.domain.BuiltInSkinsAndCapes
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.components.MinecraftCharacter3D
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushAmber
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import java.io.File

@Composable
fun SkinAndCapeManagerScreen(
    initialMode: String = "SKINS", // SKINS or CAPES
    settings: LushSettings,
    username: String,
    customSkins: List<SkinHistoryEntity>,
    customCapes: List<CapeHistoryEntity>,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onImportSkin: (Uri, String) -> Unit,
    onToggleSkinFav: (SkinHistoryEntity) -> Unit,
    onDeleteSkin: (SkinHistoryEntity) -> Unit,
    onImportCape: (Uri, String) -> Unit,
    onToggleCapeFav: (CapeHistoryEntity) -> Unit,
    onDeleteCape: (CapeHistoryEntity) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    var mode by remember { mutableStateOf(initialMode) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var yawPreset by remember { mutableFloatStateOf(if (initialMode == "CAPES") 2.85f else -0.35f) }

    val skinPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportSkin(uri, "Custom Skin ${customSkins.size + 1}")
    }
    val capePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportCape(uri, "Custom Cape ${customCapes.size + 1}")
    }

    val activeSkinBitmap = remember(settings.selectedSkinId, customSkins) {
        resolveActiveSkinBitmap(settings.selectedSkinId, customSkins)
    }
    val activeCapeBitmap = remember(settings.selectedCapeId, settings.customCapePath, customCapes) {
        resolveActiveCapeBitmap(settings.selectedCapeId, customCapes)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = if (mode == "SKINS") "Skin Manager" else "Cape Manager",
            subtitle = "Live 3D preview • Classic & Slim • PNG upload",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == "SKINS", onClick = { mode = "SKINS"; yawPreset = -0.35f }, label = { Text("Skins") })
                    FilterChip(selected = mode == "CAPES", onClick = { mode = "CAPES"; yawPreset = 2.85f }, label = { Text("Capes") })
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT: Live 3D Character Preview Panel
            LushGlassCard(
                modifier = Modifier
                    .width(210.dp)
                    .fillMaxHeight()
                    .padding(bottom = 8.dp),
                padding = 8.dp
            ) {
                Text(
                    "LIVE 3D MODEL (Drag)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = preset.tertiary,
                    fontWeight = FontWeight.Bold
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    MinecraftCharacter3D(
                        skinBitmap = activeSkinBitmap,
                        capeBitmap = activeCapeBitmap,
                        username = username,
                        isSlim = settings.selectedSkinModel == "SLIM",
                        yawOverride = yawPreset,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ViewBtn("Front", Modifier.weight(1f)) { yawPreset = 0f }
                    ViewBtn("Side", Modifier.weight(1f)) { yawPreset = -1.45f }
                    ViewBtn("Back", Modifier.weight(1f)) { yawPreset = 3.14f }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = settings.selectedSkinModel == "CLASSIC",
                        onClick = { onUpdateSettings { it.copy(selectedSkinModel = "CLASSIC") } },
                        label = { Text("Classic", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = settings.selectedSkinModel == "SLIM",
                        onClick = { onUpdateSettings { it.copy(selectedSkinModel = "SLIM") } },
                        label = { Text("Slim", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // RIGHT: Skin or Cape Gallery
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (mode == "SKINS") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search skins…", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { skinPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PNG")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        items(listOf("All", "Anime", "PvP", "Cute", "Classic", "Gaming", "Casual", "Custom")) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 11.sp) })
                        }
                    }
                    val filteredBuiltIn = BuiltInSkins.filter {
                        (category == "All" || it.category == category) && (search.isBlank() || it.name.contains(search, true))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                        if (category == "All" || category == "Custom") {
                            items(customSkins.filter { search.isBlank() || it.name.contains(search, true) }, key = { it.id }) { sk ->
                                val active = settings.selectedSkinId == sk.id
                                val bmp = remember(sk.localPath) { runCatching { BitmapFactory.decodeFile(sk.localPath) }.getOrNull() }
                                LushGlassCard(
                                    borderColor = if (active) preset.tertiary else null,
                                    onClick = { onUpdateSettings { it.copy(selectedSkinId = sk.id, selectedSkinModel = if (sk.isSlim) "SLIM" else "CLASSIC") } },
                                    padding = 8.dp
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SkinHeadPreview(bmp, Modifier.size(34.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sk.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = preset.onBackground, maxLines = 1)
                                            Text("Custom Upload PNG", style = MaterialTheme.typography.labelSmall, color = preset.secondary)
                                        }
                                        IconButton(onClick = { onToggleSkinFav(sk) }) {
                                            Icon(if (sk.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Favorite", tint = preset.secondary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteSkin(sk) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                        items(filteredBuiltIn, key = { it.id }) { sk ->
                            val active = settings.selectedSkinId == sk.id
                            val bmp = remember(sk.id) { BuiltInSkinsAndCapes.generateSkinBitmap(sk) }
                            LushGlassCard(
                                borderColor = if (active) preset.tertiary else null,
                                onClick = {
                                    onUpdateSettings { it.copy(selectedSkinId = sk.id, selectedSkinModel = if (sk.isSlim) "SLIM" else "CLASSIC") }
                                },
                                padding = 8.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SkinHeadPreview(bmp, Modifier.size(36.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sk.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                        Text("${sk.category} • ${if (sk.isSlim) "Slim" else "Classic"}", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                    }
                                    if (active) LushStatusPill("EQUIPPED", LushEmerald)
                                }
                            }
                        }
                    }
                } else {
                    // CAPE MANAGER
                    LushGlassCard(borderColor = LushAmber.copy(alpha = 0.45f), padding = 8.dp) {
                        Text(
                            "Local client capes render on your 3D model here. Only official Mojang/Minecraft account capes appear to other players on public multiplayer servers.",
                            style = MaterialTheme.typography.labelSmall,
                            color = LushAmber
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { capePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Upload Cape PNG")
                        }
                        OutlinedButton(onClick = { onUpdateSettings { it.copy(selectedCapeId = "none") } }) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("No Cape")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                        items(customCapes, key = { it.id }) { cp ->
                            val active = settings.selectedCapeId == cp.id
                            LushGlassCard(
                                borderColor = if (active) preset.tertiary else null,
                                onClick = { onUpdateSettings { it.copy(selectedCapeId = cp.id) } },
                                padding = 8.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cp.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                        Text("Custom PNG Cape (local)", style = MaterialTheme.typography.labelSmall, color = preset.secondary)
                                    }
                                    IconButton(onClick = { onToggleCapeFav(cp) }) {
                                        Icon(if (cp.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Fav", tint = preset.secondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteCape(cp) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        items(BuiltInCapes, key = { it.id }) { cp ->
                            val active = settings.selectedCapeId == cp.id
                            val bmp = remember(cp.id) { BuiltInSkinsAndCapes.generateCapeBitmap(cp) }
                            LushGlassCard(
                                borderColor = if (active) preset.tertiary else null,
                                onClick = { onUpdateSettings { it.copy(selectedCapeId = cp.id) } },
                                padding = 8.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(shape = RoundedCornerShape(4.dp), border = BorderStroke(1.dp, preset.border), modifier = Modifier.size(width = 24.dp, height = 36.dp)) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawImage(
                                                image = bmp.asImageBitmap(),
                                                srcOffset = IntOffset(1, 1),
                                                srcSize = IntSize(10, 16),
                                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                                filterQuality = FilterQuality.None
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cp.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = preset.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Lush Built-In • ${cp.style}", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                    }
                                    if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = "Equipped", tint = LushEmerald, modifier = Modifier.size(20.dp))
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
private fun ViewBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(5.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Color.White)
        }
    }
}

@Composable
private fun SkinHeadPreview(bmp: Bitmap?, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(5.dp), color = Color(0xFF0A1228)) {
        if (bmp != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val u = (bmp.width / 8).coerceAtLeast(1)
                drawImage(
                    image = bmp.asImageBitmap(),
                    srcOffset = IntOffset(u, u),
                    srcSize = IntSize(u, u),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.None
                )
            }
        }
    }
}

fun resolveActiveSkinBitmap(selectedSkinId: String, customSkins: List<SkinHistoryEntity>): Bitmap {
    val custom = customSkins.firstOrNull { it.id == selectedSkinId }
    if (custom != null && File(custom.localPath).exists()) {
        BitmapFactory.decodeFile(custom.localPath)?.let { return it }
    }
    val builtIn = BuiltInSkins.firstOrNull { it.id == selectedSkinId } ?: BuiltInSkins.first()
    return BuiltInSkinsAndCapes.generateSkinBitmap(builtIn)
}

fun resolveActiveCapeBitmap(selectedCapeId: String, customCapes: List<CapeHistoryEntity>): Bitmap? {
    if (selectedCapeId == "none") return null
    val custom = customCapes.firstOrNull { it.id == selectedCapeId }
    if (custom != null && File(custom.localPath).exists()) {
        BitmapFactory.decodeFile(custom.localPath)?.let { return it }
    }
    val builtIn = BuiltInCapes.firstOrNull { it.id == selectedCapeId } ?: BuiltInCapes.first()
    return BuiltInSkinsAndCapes.generateCapeBitmap(builtIn)
}
