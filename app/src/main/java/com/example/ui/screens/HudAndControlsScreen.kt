package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ControlLayoutEntity
import com.example.data.local.LushSettings
import com.example.domain.HudLayoutPayload
import com.example.domain.TouchControlButton
import com.example.domain.TouchLayoutPayload
import com.example.domain.defaultHudModules
import com.example.domain.defaultTouchButtons
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushScreenHeader
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushCrimson
import com.example.ui.theme.LushEmerald
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun HudAndControlsScreen(
    layouts: List<ControlLayoutEntity>,
    settings: LushSettings,
    initialTab: String = "HUD",
    decodeTouch: (String) -> TouchLayoutPayload?,
    decodeHud: (String) -> HudLayoutPayload?,
    encodeTouch: (TouchLayoutPayload) -> String,
    encodeHud: (HudLayoutPayload) -> String,
    onSaveTouch: (name: String, category: String, payload: TouchLayoutPayload) -> Unit,
    onSaveHud: (name: String, payload: HudLayoutPayload) -> Unit,
    onActivateLayout: (ControlLayoutEntity) -> Unit,
    onToggleFavLayout: (ControlLayoutEntity) -> Unit,
    onDeleteLayout: (String) -> Unit,
    onImportJson: (String) -> Boolean,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onImportCustomCursor: (Uri) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) } // HUD, TOUCH, MOUSE, COMMUNITY
    var showImportDialog by remember { mutableStateOf(false) }
    var showAddButtonDialog by remember { mutableStateOf(false) }
    var showCogMenu by remember { mutableStateOf(false) }
    var previewOnly by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var saveName by remember { mutableStateOf("My Lush Layout") }

    // New button dialog state
    var newBtnName by remember { mutableStateOf("") }
    var newBtnKey by remember { mutableStateOf("KEY_F") }
    var newBtnMouse by remember { mutableStateOf("") }
    var newBtnToggle by remember { mutableStateOf(false) }
    var newBtnColor by remember { mutableStateOf("#38B6FF") }

    // Live interactive HUD state
    var hudPayload by remember {
        val active = layouts.firstOrNull { it.layoutType == "HUD" && it.isActive }
        mutableStateOf(active?.let { decodeHud(it.jsonPayload) } ?: HudLayoutPayload())
    }
    var selectedHudId by remember { mutableStateOf("fps") }
    val tapTimestamps = remember { mutableStateListOf<Long>() }

    // Live interactive Touch Control state
    var touchPayload by remember {
        val active = layouts.firstOrNull { it.layoutType == "TOUCH" && it.isActive }
        mutableStateOf(active?.let { decodeTouch(it.jsonPayload) } ?: TouchLayoutPayload())
    }
    var selectedTouchId by remember { mutableStateOf("attack") }

    Column(modifier = Modifier.fillMaxSize()) {
        LushScreenHeader(
            title = "Controls, HUD & Mouse",
            subtitle = "Custom buttons • Virtual Mouse • .lushcontrol JSON",
            onBack = onBack
        )

        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = tab == "HUD", onClick = { tab = "HUD" }, label = { Text("HUD", fontSize = 11.sp) })
            FilterChip(selected = tab == "TOUCH", onClick = { tab = "TOUCH" }, label = { Text("Touch", fontSize = 11.sp) })
            FilterChip(selected = tab == "MOUSE", onClick = { tab = "MOUSE" }, label = { Text("Mouse", fontSize = 11.sp) })
            FilterChip(selected = tab == "COMMUNITY", onClick = { tab = "COMMUNITY" }, label = { Text("Library", fontSize = 11.sp) })
        }

        when (tab) {
            "MOUSE" -> VirtualMousePanel(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onImportCustomCursor = onImportCustomCursor,
                onNotify = onNotify
            )
            "HUD" -> {
                val now = System.currentTimeMillis()
                val liveCps = tapTimestamps.count { now - it < 1000L }
                val selectedMod = hudPayload.modules.firstOrNull { it.id == selectedHudId }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        // Interactive Drag-and-Drop HUD Canvas
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0A1A33), Color(0xFF143554), Color(0xFF0D2130))
                                    )
                                )
                                .clickable {
                                    val t = System.currentTimeMillis()
                                    tapTimestamps.add(t)
                                    tapTimestamps.removeAll { t - it > 1500L }
                                }
                        ) {
                            val maxW = with(LocalDensity.current) { maxWidth.toPx() }
                            val maxH = with(LocalDensity.current) { maxHeight.toPx() }

                            // Crosshair preview at exact center
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = hudPayload.crosshairSize
                                when (hudPayload.crosshairStyle) {
                                    "DOT" -> drawCircle(Color.White, r * 0.4f, c)
                                    "CIRCLE" -> drawCircle(Color.White, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                                    "CROSS" -> {
                                        drawLine(Color.White, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r), 2.5f)
                                        drawLine(Color.White, Offset(c.x + r, c.y - r), Offset(c.x - r, c.y + r), 2.5f)
                                    }
                                    else -> {
                                        drawLine(Color.White, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 2.5f)
                                        drawLine(Color.White, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 2.5f)
                                    }
                                }
                            }

                            hudPayload.modules.filter { it.enabled }.forEach { mod ->
                                val isSel = mod.id == selectedHudId
                                val previewText = when (mod.id) {
                                    "fps" -> "FPS: 120"
                                    "cps" -> "CPS: $liveCps (tap)"
                                    "ping" -> "PING: 24ms"
                                    "coords" -> "X:128 Y:64 Z:-42"
                                    "keystrokes" -> "[W] A S D"
                                    "armor" -> "🛡 98%"
                                    "potion" -> "SPD II 1:42"
                                    else -> "MEM 2.0G"
                                }
                                Surface(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset((mod.xFraction * maxW).roundToInt(), (mod.yFraction * maxH).roundToInt())
                                        }
                                        .alpha(mod.opacity)
                                        .pointerInput(mod.id) {
                                            detectDragGestures(
                                                onDragStart = { selectedHudId = mod.id },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    hudPayload = hudPayload.copy(
                                                        modules = hudPayload.modules.map { m ->
                                                            if (m.id == mod.id) m.copy(
                                                                xFraction = (m.xFraction + drag.x / maxW).coerceIn(0.01f, 0.80f),
                                                                yFraction = (m.yFraction + drag.y / maxH).coerceIn(0.02f, 0.86f)
                                                            ) else m
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                        .clickable { selectedHudId = mod.id },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF04091B).copy(alpha = 0.78f),
                                    border = BorderStroke(
                                        if (isSel) 2.dp else 1.dp,
                                        if (isSel) preset.tertiary else parseSafeColor(mod.colorHex).copy(alpha = 0.55f)
                                    )
                                ) {
                                    Text(
                                        text = previewText,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = (11f * mod.scale).sp,
                                        color = parseSafeColor(mod.colorHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                "Drag modules • Tap canvas to test CPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp)
                            )
                        }
                    }

                    // Selected HUD Module Controls
                    if (selectedMod != null) {
                        item {
                            LushGlassCard(padding = 14.dp) {
                                Text("Editing: ${selectedMod.name}", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                                Spacer(Modifier.height(6.dp))
                                Text("Scale: ${String.format("%.2f", selectedMod.scale)}x", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                Slider(
                                    value = selectedMod.scale,
                                    onValueChange = { v ->
                                        hudPayload = hudPayload.copy(
                                            modules = hudPayload.modules.map { if (it.id == selectedMod.id) it.copy(scale = v) else it }
                                        )
                                    },
                                    valueRange = 0.7f..1.5f
                                )
                                Text("Opacity: ${(selectedMod.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                Slider(
                                    value = selectedMod.opacity,
                                    onValueChange = { v ->
                                        hudPayload = hudPayload.copy(
                                            modules = hudPayload.modules.map { if (it.id == selectedMod.id) it.copy(opacity = v) else it }
                                        )
                                    },
                                    valueRange = 0.3f..1f
                                )
                                Text("Crosshair Style", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("PLUS", "DOT", "CIRCLE", "CROSS").forEach { style ->
                                        FilterChip(
                                            selected = hudPayload.crosshairStyle == style,
                                            onClick = { hudPayload = hudPayload.copy(crosshairStyle = style) },
                                            label = { Text(style) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Module Toggles
                    item {
                        LushGlassCard(padding = 14.dp) {
                            Text("Lush Client Modules", style = MaterialTheme.typography.titleMedium, color = preset.onBackground)
                            Spacer(Modifier.height(6.dp))
                            hudPayload.modules.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(m.name, color = preset.onBackground)
                                    Switch(
                                        checked = m.enabled,
                                        onCheckedChange = { checked ->
                                            hudPayload = hudPayload.copy(
                                                modules = hudPayload.modules.map { if (it.id == m.id) it.copy(enabled = checked) else it }
                                            )
                                        }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Toggle Sprint", color = preset.onBackground)
                                Switch(checked = hudPayload.toggleSprint, onCheckedChange = { hudPayload = hudPayload.copy(toggleSprint = it) })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Zoom Key (C)", color = preset.onBackground)
                                Switch(checked = hudPayload.zoomEnabled, onCheckedChange = { hudPayload = hudPayload.copy(zoomEnabled = it) })
                            }
                        }
                    }

                    // Save / Reset / Export
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onSaveHud(hudPayload.layoutName, hudPayload) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save HUD")
                            }
                            OutlinedButton(onClick = { hudPayload = HudLayoutPayload(modules = defaultHudModules()) }) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset")
                            }
                            OutlinedButton(onClick = {
                                val json = encodeHud(hudPayload)
                                shareJson(context, "Lush HUD Layout", json)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share JSON")
                            }
                        }
                    }
                }
            }

            "TOUCH" -> {
                val selectedBtn = touchPayload.buttons.firstOrNull { it.id == selectedTouchId }
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${touchPayload.buttons.size} Buttons • ${if (previewOnly) "Gameplay Preview" else "Edit Mode"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = preset.onSurfaceMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { previewOnly = !previewOnly }) {
                                    Icon(
                                        if (previewOnly) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle Edit Borders",
                                        tint = if (previewOnly) preset.tertiary else preset.onSurfaceMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        newBtnName = "BTN${touchPayload.buttons.size + 1}"
                                        newBtnKey = "KEY_F"
                                        newBtnMouse = ""
                                        newBtnToggle = false
                                        newBtnColor = "#38B6FF"
                                        showAddButtonDialog = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("add_custom_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ADD BUTTON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Layout Presets Strip (Classic, PvP, Survival, Building, Minimal, Creator)
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Classic", "PvP", "Survival", "Building", "Minimal", "Creator")) { presetName ->
                                FilterChip(
                                    selected = saveName == presetName,
                                    onClick = {
                                        saveName = presetName
                                        touchPayload = touchPayload.copy(layoutName = presetName, buttons = buildTouchPreset(presetName))
                                        selectedTouchId = touchPayload.buttons.firstOrNull()?.id ?: ""
                                        onNotify("Loaded '$presetName' control preset.")
                                    },
                                    label = { Text(presetName, fontSize = 10.sp) }
                                )
                            }
                        }
                    }

                    item {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF061029).copy(alpha = 0.72f), Color(0xFF10244D).copy(alpha = 0.66f))
                                    )
                                )
                        ) {
                            val maxW = with(LocalDensity.current) { maxWidth.toPx() }
                            val maxH = with(LocalDensity.current) { maxHeight.toPx() }
                            val density = LocalDensity.current

                            touchPayload.buttons.forEach { btn ->
                                val isSel = btn.id == selectedTouchId
                                val color = parseSafeColor(btn.colorHex)
                                val pxOffset = with(density) { (btn.sizeDp.dp / 2).toPx() }
                                Surface(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (btn.xFraction * maxW - pxOffset).roundToInt(),
                                                (btn.yFraction * maxH - pxOffset).roundToInt()
                                            )
                                        }
                                        .size(btn.sizeDp.dp)
                                        .alpha(if (btn.enabled) btn.opacity else 0.25f)
                                        .pointerInput(btn.id) {
                                            detectDragGestures(
                                                onDragStart = { selectedTouchId = btn.id },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    touchPayload = touchPayload.copy(
                                                        buttons = touchPayload.buttons.map { b ->
                                                            if (b.id == btn.id) b.copy(
                                                                xFraction = (b.xFraction + drag.x / maxW).coerceIn(0.06f, 0.94f),
                                                                yFraction = (b.yFraction + drag.y / maxH).coerceIn(0.08f, 0.92f)
                                                            ) else b
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                        .clickable { selectedTouchId = btn.id },
                                    shape = if (btn.isJoystick) CircleShape else RoundedCornerShape(8.dp),
                                    color = color.copy(alpha = 0.24f),
                                    border = if (previewOnly) BorderStroke(0.5.dp, color.copy(alpha = 0.35f))
                                    else BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) Color.White else color)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val iconVec = resolveControlIcon(btn.iconName)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (iconVec != null) {
                                                Icon(iconVec, contentDescription = btn.label, tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = btn.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                fontSize = if (iconVec != null) 8.sp else 10.sp
                                            )
                                            if (btn.isToggle && !previewOnly) {
                                                Text("TGL", fontSize = 7.sp, color = Color(0xFF00E5FF))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedBtn != null) {
                        item {
                            LushGlassCard(padding = 10.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Button: ${selectedBtn.label} (${selectedBtn.mouseBinding.ifBlank { selectedBtn.keyCode }})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = preset.onBackground,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (selectedBtn.isToggle) "Mode: Toggle" else "Mode: Hold",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = preset.tertiary
                                        )
                                    }
                                    Row {
                                        Box {
                                            IconButton(onClick = { showCogMenu = true }) {
                                                Icon(Icons.Rounded.Settings, contentDescription = "Button Options", tint = preset.tertiary, modifier = Modifier.size(18.dp))
                                            }
                                            DropdownMenu(expanded = showCogMenu, onDismissRequest = { showCogMenu = false }) {
                                                DropdownMenuItem(
                                                    text = { Text(if (selectedBtn.isToggle) "Switch to Hold Mode" else "Switch to Toggle Mode") },
                                                    onClick = {
                                                        showCogMenu = false
                                                        touchPayload = touchPayload.copy(buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(isToggle = !it.isToggle) else it })
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Reset Size (56dp)") },
                                                    onClick = {
                                                        showCogMenu = false
                                                        touchPayload = touchPayload.copy(buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(sizeDp = 56f) else it })
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Duplicate Button") },
                                                    onClick = {
                                                        showCogMenu = false
                                                        val dupId = "btn_${UUID.randomUUID().toString().take(8)}"
                                                        val dup = selectedBtn.copy(id = dupId, label = selectedBtn.label.take(9) + "2", xFraction = (selectedBtn.xFraction + 0.08f).coerceAtMost(0.92f))
                                                        touchPayload = touchPayload.copy(buttons = touchPayload.buttons + dup)
                                                        selectedTouchId = dupId
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Remove Button", color = LushCrimson) },
                                                    onClick = {
                                                        showCogMenu = false
                                                        val next = touchPayload.buttons.filterNot { it.id == selectedBtn.id }
                                                        touchPayload = touchPayload.copy(buttons = next)
                                                        selectedTouchId = next.firstOrNull()?.id ?: ""
                                                    }
                                                )
                                            }
                                        }
                                        IconButton(onClick = {
                                            val dupId = "btn_${UUID.randomUUID().toString().take(8)}"
                                            val dup = selectedBtn.copy(
                                                id = dupId,
                                                label = (selectedBtn.label.take(9) + "2"),
                                                xFraction = (selectedBtn.xFraction + 0.08f).coerceAtMost(0.92f),
                                                yFraction = (selectedBtn.yFraction + 0.06f).coerceAtMost(0.90f)
                                            )
                                            touchPayload = touchPayload.copy(buttons = touchPayload.buttons + dup)
                                            selectedTouchId = dupId
                                            onNotify("Duplicated '${selectedBtn.label}'.")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = preset.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            val next = touchPayload.buttons.filterNot { it.id == selectedBtn.id }
                                            touchPayload = touchPayload.copy(buttons = next)
                                            selectedTouchId = next.firstOrNull()?.id ?: ""
                                            onNotify("Deleted '${selectedBtn.label}'.")
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text("Button Icon", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                    item {
                                        FilterChip(
                                            selected = selectedBtn.iconName.isBlank(),
                                            onClick = { touchPayload = touchPayload.copy(buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(iconName = "") else it }) },
                                            label = { Text("Text", fontSize = 9.sp) }
                                        )
                                    }
                                    items(ControlIconLibrary) { item ->
                                        val sel = selectedBtn.iconName == item.id
                                        Surface(
                                            onClick = { touchPayload = touchPayload.copy(buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(iconName = item.id) else it }) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (sel) preset.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                                            border = BorderStroke(0.8.dp, if (sel) preset.tertiary else Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Icon(item.icon, contentDescription = item.label, tint = if (sel) Color.White else preset.onSurfaceMuted, modifier = Modifier.padding(7.dp).size(16.dp))
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Enabled", style = MaterialTheme.typography.labelSmall, color = preset.onBackground)
                                    Switch(
                                        checked = selectedBtn.enabled,
                                        onCheckedChange = { en ->
                                            touchPayload = touchPayload.copy(
                                                buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(enabled = en) else it }
                                            )
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Toggle Mode (off = Hold)", style = MaterialTheme.typography.labelSmall, color = preset.onBackground)
                                    Switch(
                                        checked = selectedBtn.isToggle,
                                        onCheckedChange = { tg ->
                                            touchPayload = touchPayload.copy(
                                                buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(isToggle = tg) else it }
                                            )
                                        }
                                    )
                                }
                                Text("Size: ${selectedBtn.sizeDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                Slider(
                                    value = selectedBtn.sizeDp,
                                    onValueChange = { v ->
                                        touchPayload = touchPayload.copy(
                                            buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(sizeDp = v) else it }
                                        )
                                    },
                                    valueRange = 36f..136f
                                )
                                Text("Opacity: ${(selectedBtn.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                                Slider(
                                    value = selectedBtn.opacity,
                                    onValueChange = { v ->
                                        touchPayload = touchPayload.copy(
                                            buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(opacity = v) else it }
                                        )
                                    },
                                    valueRange = 0.2f..1f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("#38B6FF", "#FF88C2", "#00E5FF", "#3CE69A", "#FFC857", "#FF5E7E").forEach { hex ->
                                        Surface(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clickable {
                                                    touchPayload = touchPayload.copy(
                                                        buttons = touchPayload.buttons.map { if (it.id == selectedBtn.id) it.copy(colorHex = hex) else it }
                                                    )
                                                },
                                            shape = CircleShape,
                                            color = parseSafeColor(hex),
                                            border = BorderStroke(if (selectedBtn.colorHex == hex) 2.5.dp else 0.dp, Color.White)
                                        ) {}
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = saveName,
                            onValueChange = { saveName = it },
                            label = { Text("Layout Preset Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onSaveTouch(saveName, "Custom", touchPayload) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Layout")
                            }
                            OutlinedButton(onClick = { touchPayload = TouchLayoutPayload(buttons = defaultTouchButtons()) }) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset")
                            }
                            OutlinedButton(onClick = {
                                val json = encodeTouch(touchPayload)
                                shareJson(context, "Lush Touch Layout", json)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Export")
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        LushGlassCard(borderColor = preset.secondary.copy(alpha = 0.45f)) {
                            Text("Community Control Library", style = MaterialTheme.typography.titleLarge, color = preset.onBackground)
                            Text(
                                "Safe, zero-code JSON layouts. Import codes from friends, copy to clipboard, or share presets directly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = preset.onSurfaceMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { showImportDialog = true }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import Layout JSON")
                            }
                        }
                    }

                    items(layouts, key = { it.id }) { layout ->
                        LushGlassCard(
                            borderColor = if (layout.isActive) preset.tertiary else null,
                            padding = 14.dp
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(layout.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = preset.onBackground)
                                        if (layout.isActive) LushStatusPill("ACTIVE", LushEmerald)
                                    }
                                    Text(
                                        "${layout.layoutType} • ${layout.category} • by ${layout.creator} • ★ ${layout.rating}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.onSurfaceMuted
                                    )
                                }
                                IconButton(onClick = { onToggleFavLayout(layout) }) {
                                    Icon(
                                        if (layout.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (layout.isFavorite) preset.secondary else preset.onSurfaceMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onActivateLayout(layout)
                                    if (layout.layoutType == "TOUCH") decodeTouch(layout.jsonPayload)?.let { touchPayload = it }
                                    else decodeHud(layout.jsonPayload)?.let { hudPayload = it }
                                }) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Apply")
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(layout.name, layout.jsonPayload))
                                    onNotify("Copied safe JSON for '${layout.name}'.")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JSON", tint = preset.primary)
                                }
                                IconButton(onClick = { shareJson(context, layout.name, layout.jsonPayload) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = preset.tertiary)
                                }
                                if (!layout.isCommunityPack) {
                                    IconButton(onClick = { onDeleteLayout(layout.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = LushCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import .lushcontrol JSON") },
            text = {
                OutlinedTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    label = { Text("Paste safe .lushcontrol JSON") },
                    modifier = Modifier.fillMaxWidth().height(140.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (onImportJson(importJsonText)) {
                        importJsonText = ""
                        showImportDialog = false
                    }
                }) { Text("Validate & Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddButtonDialog) {
        AlertDialog(
            onDismissRequest = { showAddButtonDialog = false },
            title = { Text("Add Custom Control Button") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newBtnName,
                        onValueChange = { newBtnName = it.take(12) },
                        label = { Text("Button Label (e.g. SWAP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBtnKey,
                        onValueChange = { newBtnKey = it.take(16) },
                        label = { Text("Key Binding (e.g. KEY_F, KEY_Q)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBtnMouse,
                        onValueChange = { newBtnMouse = it.take(16) },
                        label = { Text("Mouse Action (optional, e.g. MOUSE_LEFT)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Toggle Mode (off = Hold)", style = MaterialTheme.typography.labelSmall)
                        Switch(checked = newBtnToggle, onCheckedChange = { newBtnToggle = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#38B6FF", "#FF88C2", "#00E5FF", "#3CE69A", "#FFC857", "#FF5E7E").forEach { hex ->
                            Surface(
                                modifier = Modifier.size(30.dp).clickable { newBtnColor = hex },
                                shape = CircleShape,
                                color = parseSafeColor(hex),
                                border = BorderStroke(if (newBtnColor == hex) 2.5.dp else 0.dp, Color.White)
                            ) {}
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val id = "btn_${UUID.randomUUID().toString().take(8)}"
                    val newBtn = TouchControlButton(
                        id = id,
                        label = newBtnName.trim().ifBlank { "BTN" },
                        keyCode = newBtnKey.trim().ifBlank { "KEY_F" },
                        xFraction = 0.50f,
                        yFraction = 0.45f,
                        sizeDp = 52f,
                        opacity = 0.86f,
                        colorHex = newBtnColor,
                        isToggle = newBtnToggle,
                        mouseBinding = newBtnMouse.trim()
                    )
                    touchPayload = touchPayload.copy(buttons = touchPayload.buttons + newBtn)
                    selectedTouchId = id
                    showAddButtonDialog = false
                    onNotify("Added custom button '${newBtn.label}'.")
                }) { Text("Create Button") }
            },
            dismissButton = { TextButton(onClick = { showAddButtonDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun parseSafeColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF38B6FF))

private fun shareJson(context: Context, title: String, json: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, json)
    }
    context.startActivity(Intent.createChooser(intent, "Share $title"))
}
