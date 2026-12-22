package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LushSettings
import com.example.ui.components.LushGlassCard
import com.example.ui.components.LushStatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLushVisuals
import com.example.ui.theme.LushEmerald
import java.io.File
import kotlin.math.roundToInt

private data class CursorStyleSpec(val id: String, val label: String)

private val BuiltInCursorStyles = listOf(
    CursorStyleSpec("CLASSIC_WHITE", "Classic"),
    CursorStyleSpec("BLACK", "Black"),
    CursorStyleSpec("CYAN_GAMING", "Cyan Pro"),
    CursorStyleSpec("BLUE_NEON", "Blue Neon"),
    CursorStyleSpec("MINECRAFT_PIXEL", "MC Pixel"),
    CursorStyleSpec("MINIMAL", "Minimal"),
    CursorStyleSpec("SAKURA", "Sakura"),
    CursorStyleSpec("CUSTOM", "Custom PNG")
)

@Composable
fun VirtualMousePanel(
    settings: LushSettings,
    onUpdateSettings: ((LushSettings) -> LushSettings) -> Unit,
    onImportCustomCursor: (Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    val preset = LocalLushVisuals.current.preset
    val density = LocalDensity.current

    var cursorX by remember { mutableFloatStateOf(0.5f) }
    var cursorY by remember { mutableFloatStateOf(0.48f) }
    var lastAction by remember { mutableStateOf("Drag trackpad to move cursor") }

    val customBitmap = remember(settings.customCursorPath) {
        if (settings.customCursorPath.isNotBlank()) {
            runCatching {
                val f = File(settings.customCursorPath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }.getOrNull()
        } else null
    }

    val cursorPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportCustomCursor(uri)
    }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LushGlassCard(padding = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Mouse, contentDescription = null, tint = preset.tertiary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Virtual Mouse Pointer", style = MaterialTheme.typography.titleSmall, color = preset.onBackground, fontWeight = FontWeight.Bold)
                            Text("Movable cursor for menus, inventory & desktop UI", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                        }
                    }
                    Switch(
                        checked = settings.virtualMouseEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(virtualMouseEnabled = enabled) } },
                        modifier = Modifier.testTag("virtual_mouse_switch")
                    )
                }
            }
        }

        item {
            // Interactive Live Virtual Mouse Trackpad Preview
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF04091B).copy(alpha = 0.56f))
                    .pointerInput(settings.cursorSpeed) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val speed = settings.cursorSpeed.coerceIn(0.4f, 2.5f)
                            cursorX = (cursorX + (drag.x * speed) / size.width.coerceAtLeast(1)).coerceIn(0.02f, 0.96f)
                            cursorY = (cursorY + (drag.y * speed) / size.height.coerceAtLeast(1)).coerceIn(0.04f, 0.94f)
                            lastAction = "POS ${(cursorX * 100).toInt()}%, ${(cursorY * 100).toInt()}%"
                        }
                    }
            ) {
                val maxW = with(density) { maxWidth.toPx() }
                val maxH = with(density) { maxHeight.toPx() }

                // Subtle grid lines for precision feel
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 36.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                }

                // Target button hint to practice clicking
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(6.dp),
                    color = preset.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, preset.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        lastAction,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = preset.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                if (settings.virtualMouseEnabled) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((cursorX * maxW).roundToInt(), (cursorY * maxH).roundToInt()) }
                            .alpha(settings.cursorOpacity.coerceIn(0.25f, 1f))
                    ) {
                        VirtualCursorGlyph(
                            style = settings.cursorStyle,
                            sizeDp = settings.cursorSize.coerceIn(14f, 48f),
                            customBitmap = customBitmap
                        )
                    }
                }

                LushStatusPill(
                    text = if (settings.virtualMouseEnabled) "LIVE • ${settings.cursorStyle}" else "DISABLED",
                    color = if (settings.virtualMouseEnabled) LushEmerald else preset.onSurfaceMuted,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                )
            }
        }

        item {
            // Left / Right / Middle Click & Scroll action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { lastAction = "LEFT CLICK"; onNotify("Mouse test: Left Click") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("L-Click", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { lastAction = "RIGHT CLICK"; onNotify("Mouse test: Right Click") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("R-Click", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { lastAction = "MIDDLE CLICK"; onNotify("Mouse test: Middle Click") },
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) { Text("Mid", fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { lastAction = "SCROLL UP"; cursorY = (cursorY - 0.06f).coerceAtLeast(0.04f) },
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Scroll Up", modifier = Modifier.size(16.dp)) }
                OutlinedButton(
                    onClick = { lastAction = "SCROLL DOWN"; cursorY = (cursorY + 0.06f).coerceAtMost(0.94f) },
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Scroll Down", modifier = Modifier.size(16.dp)) }
            }
        }

        item {
            LushGlassCard(padding = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cursor Icons (8 Styles)", style = MaterialTheme.typography.titleSmall, color = preset.onBackground, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { cursorPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom PNG", fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BuiltInCursorStyles) { spec ->
                        val sel = settings.cursorStyle == spec.id
                        Surface(
                            modifier = Modifier
                                .width(78.dp)
                                .clickable {
                                    if (spec.id == "CUSTOM" && customBitmap == null) {
                                        cursorPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    } else {
                                        onUpdateSettings { it.copy(cursorStyle = spec.id) }
                                    }
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) preset.primary.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(if (sel) 1.5.dp else 0.8.dp, if (sel) preset.tertiary else preset.border.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                                    VirtualCursorGlyph(style = spec.id, sizeDp = 22f, customBitmap = customBitmap)
                                }
                                Text(spec.label, style = MaterialTheme.typography.labelSmall, color = if (sel) preset.onBackground else preset.onSurfaceMuted, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            LushGlassCard(padding = 10.dp) {
                Text("Sensitivity, Size & Opacity", style = MaterialTheme.typography.titleSmall, color = preset.onBackground, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Speed / Sensitivity: ${String.format("%.2f", settings.cursorSpeed)}x", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(
                    value = settings.cursorSpeed,
                    onValueChange = { v -> onUpdateSettings { it.copy(cursorSpeed = v) } },
                    valueRange = 0.4f..2.5f
                )
                Text("Cursor Size: ${settings.cursorSize.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(
                    value = settings.cursorSize,
                    onValueChange = { v -> onUpdateSettings { it.copy(cursorSize = v) } },
                    valueRange = 14f..48f
                )
                Text("Cursor Opacity: ${(settings.cursorOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = preset.onSurfaceMuted)
                Slider(
                    value = settings.cursorOpacity,
                    onValueChange = { v -> onUpdateSettings { it.copy(cursorOpacity = v) } },
                    valueRange = 0.25f..1f
                )
            }
        }
    }
}

@Composable
fun VirtualCursorGlyph(
    style: String,
    sizeDp: Float,
    customBitmap: android.graphics.Bitmap? = null
) {
    if (style == "CUSTOM" && customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = "Custom Cursor",
            modifier = Modifier.size(sizeDp.dp)
        )
        return
    }

    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        val arrowPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.28f, h * 0.90f)
            lineTo(w * 0.46f, h * 0.56f)
            lineTo(w * 0.85f, h * 0.50f)
            close()
        }

        when (style) {
            "BLACK" -> {
                drawPath(arrowPath, Color(0xFF0A0F18))
                drawPath(arrowPath, Color.White, style = Stroke(width = 1.8f))
            }
            "CYAN_GAMING" -> {
                drawPath(arrowPath, Color(0xFF00E5FF))
                drawPath(arrowPath, Color(0xFF021024), style = Stroke(width = 1.8f))
                drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.18f, h * 0.18f))
            }
            "BLUE_NEON" -> {
                drawCircle(Color(0xFF38B6FF).copy(alpha = 0.28f), radius = w * 0.42f, center = Offset(w * 0.24f, h * 0.24f))
                drawPath(arrowPath, Color(0xFF70D6FF))
                drawPath(arrowPath, Color(0xFF00E5FF), style = Stroke(width = 2.0f))
            }
            "MINECRAFT_PIXEL" -> {
                // Crisp voxel crosshair/pointer inspired by Minecraft GUI
                val px = (w / 5f).coerceAtLeast(2f)
                drawRect(Color.Black, Offset(px * 1.5f, 0f), Size(px * 2f, h))
                drawRect(Color.Black, Offset(0f, px * 1.5f), Size(w, px * 2f))
                drawRect(Color.White, Offset(px * 1.9f, px * 0.3f), Size(px * 1.2f, h - px * 0.6f))
                drawRect(Color.White, Offset(px * 0.3f, px * 1.9f), Size(w - px * 0.6f, px * 1.2f))
            }
            "MINIMAL" -> {
                drawCircle(Color.White.copy(alpha = 0.20f), radius = w * 0.36f, center = Offset(w * 0.42f, h * 0.42f))
                drawCircle(Color.White, radius = w * 0.36f, center = Offset(w * 0.42f, h * 0.42f), style = Stroke(width = 1.8f))
                drawCircle(Color(0xFF00E5FF), radius = w * 0.09f, center = Offset(w * 0.42f, h * 0.42f))
            }
            "SAKURA" -> {
                drawPath(arrowPath, Color(0xFFFF88C2))
                drawPath(arrowPath, Color.White, style = Stroke(width = 1.8f))
                drawCircle(Color(0xFFFFE5F2), radius = w * 0.10f, center = Offset(w * 0.28f, h * 0.30f))
            }
            else -> { // CLASSIC_WHITE
                drawPath(arrowPath, Color.White)
                drawPath(arrowPath, Color(0xFF0B111E), style = Stroke(width = 1.8f))
            }
        }
    }
}
