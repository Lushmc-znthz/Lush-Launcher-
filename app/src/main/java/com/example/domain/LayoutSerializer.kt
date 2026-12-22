package com.example.domain

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@JsonClass(generateAdapter = true)
data class TouchControlButton(
    val id: String,
    val label: String,
    val keyCode: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 56f,
    val opacity: Float = 0.85f,
    val colorHex: String = "#38B6FF",
    val isJoystick: Boolean = false,
    val isToggle: Boolean = false,
    val mouseBinding: String = "",
    val enabled: Boolean = true,
    val iconName: String = ""
)

@JsonClass(generateAdapter = true)
data class TouchLayoutPayload(
    val schemaVersion: Int = 1,
    val layoutName: String = "Default Touch",
    val gestureSwipeLook: Boolean = true,
    val buttons: List<TouchControlButton> = defaultTouchButtons()
)

@JsonClass(generateAdapter = true)
data class HudModuleConfig(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1f,
    val opacity: Float = 0.9f,
    val colorHex: String = "#70D6FF"
)

@JsonClass(generateAdapter = true)
data class HudLayoutPayload(
    val schemaVersion: Int = 1,
    val layoutName: String = "Lush Default HUD",
    val crosshairStyle: String = "PLUS", // PLUS, DOT, CIRCLE, CROSS
    val crosshairSize: Float = 10f,
    val toggleSprint: Boolean = true,
    val zoomEnabled: Boolean = true,
    val screenshotShortcut: Boolean = true,
    val modules: List<HudModuleConfig> = defaultHudModules()
)

fun defaultTouchButtons(): List<TouchControlButton> = listOf(
    TouchControlButton("joystick", "MOVE", "WASD", 0.14f, 0.72f, 112f, 0.78f, "#38B6FF", true),
    TouchControlButton("attack", "ATK", "MOUSE_LEFT", 0.82f, 0.62f, 64f, 0.88f, "#FF88C2"),
    TouchControlButton("place", "USE", "MOUSE_RIGHT", 0.91f, 0.44f, 56f, 0.82f, "#70D6FF"),
    TouchControlButton("jump", "JUMP", "SPACE", 0.89f, 0.78f, 60f, 0.85f, "#38B6FF"),
    TouchControlButton("sneak", "SNK", "SHIFT", 0.74f, 0.82f, 52f, 0.78f, "#70D6FF"),
    TouchControlButton("sprint", "RUN", "CTRL", 0.28f, 0.56f, 48f, 0.76f, "#3CE69A"),
    TouchControlButton("inv", "INV", "KEY_E", 0.50f, 0.88f, 50f, 0.82f, "#F6FAFF"),
    TouchControlButton("chat", "CHAT", "KEY_T", 0.74f, 0.14f, 46f, 0.75f, "#70D6FF"),
    TouchControlButton("persp", "F5", "KEY_F5", 0.88f, 0.14f, 46f, 0.75f, "#FF88C2")
)

fun pvpTouchButtons(): List<TouchControlButton> = listOf(
    TouchControlButton("joystick", "MOVE", "WASD", 0.13f, 0.70f, 108f, 0.80f, "#00E5FF", true),
    TouchControlButton("attack", "HIT", "MOUSE_LEFT", 0.80f, 0.58f, 74f, 0.92f, "#FF5E7E"),
    TouchControlButton("place", "BLK", "MOUSE_RIGHT", 0.92f, 0.50f, 58f, 0.88f, "#38B6FF"),
    TouchControlButton("jump", "JMP", "SPACE", 0.90f, 0.78f, 64f, 0.90f, "#3CE69A"),
    TouchControlButton("sneak", "CCH", "SHIFT", 0.71f, 0.78f, 54f, 0.84f, "#FFC857"),
    TouchControlButton("sprint", "SPR", "CTRL", 0.13f, 0.36f, 50f, 0.80f, "#00E5FF"),
    TouchControlButton("inv", "INV", "KEY_E", 0.50f, 0.88f, 48f, 0.78f, "#F6FAFF"),
    TouchControlButton("zoom", "ZOOM", "KEY_C", 0.25f, 0.36f, 48f, 0.80f, "#FF88C2")
)

fun defaultHudModules(): List<HudModuleConfig> = listOf(
    HudModuleConfig("fps", "FPS Display", true, 0.04f, 0.05f, 1f, 0.9f, "#00E5FF"),
    HudModuleConfig("cps", "CPS Counter", true, 0.04f, 0.18f, 1f, 0.9f, "#FF88C2"),
    HudModuleConfig("ping", "Ping", true, 0.32f, 0.05f, 0.95f, 0.88f, "#3CE69A"),
    HudModuleConfig("coords", "Coordinates", true, 0.04f, 0.32f, 0.95f, 0.85f, "#F6FAFF"),
    HudModuleConfig("keystrokes", "Keystrokes", true, 0.04f, 0.52f, 0.95f, 0.82f, "#70D6FF"),
    HudModuleConfig("armor", "Armor HUD", true, 0.74f, 0.54f, 0.95f, 0.9f, "#FFC857"),
    HudModuleConfig("potion", "Potion HUD", false, 0.70f, 0.20f, 0.9f, 0.85f, "#FF88C2"),
    HudModuleConfig("perf", "Performance HUD", true, 0.58f, 0.05f, 0.9f, 0.85f, "#38B6FF")
)

/**
 * Safe, strict JSON serializer/validator for touch & HUD layouts.
 * Rejects malformed schemas and never executes imported content.
 */
class LayoutSerializer(private val moshi: Moshi) {
    private val touchAdapter = moshi.adapter(TouchLayoutPayload::class.java)
    private val hudAdapter = moshi.adapter(HudLayoutPayload::class.java)

    fun encodeTouch(payload: TouchLayoutPayload): String = touchAdapter.toJson(payload)

    fun decodeTouch(json: String): Result<TouchLayoutPayload> = runCatching {
        if (json.length > 64_000) error("Layout JSON exceeds safe size limit.")
        val parsed = touchAdapter.fromJson(json) ?: error("Invalid touch layout JSON.")
        if (parsed.schemaVersion !in 1..2) error("Unsupported schema version: ${parsed.schemaVersion}")
        if (parsed.buttons.size > 64) error("Too many buttons in layout (max 64).")
        parsed.copy(
            layoutName = parsed.layoutName.take(40).ifBlank { "Imported Layout" },
            buttons = parsed.buttons.map { b ->
                b.copy(
                    id = b.id.filter { it.isLetterOrDigit() || it == '_' }.take(24).ifBlank { "btn" },
                    label = b.label.take(12).ifBlank { "BTN" },
                    mouseBinding = b.mouseBinding.take(16),
                    xFraction = b.xFraction.coerceIn(0.02f, 0.96f),
                    yFraction = b.yFraction.coerceIn(0.05f, 0.95f),
                    sizeDp = b.sizeDp.coerceIn(32f, 150f),
                    opacity = b.opacity.coerceIn(0.20f, 1f),
                    colorHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(b.colorHex)) b.colorHex else "#38B6FF"
                )
            }
        )
    }

    fun encodeHud(payload: HudLayoutPayload): String = hudAdapter.toJson(payload)

    fun decodeHud(json: String): Result<HudLayoutPayload> = runCatching {
        if (json.length > 64_000) error("HUD JSON exceeds safe size limit.")
        val parsed = hudAdapter.fromJson(json) ?: error("Invalid HUD layout JSON.")
        if (parsed.schemaVersion !in 1..2) error("Unsupported HUD schema version.")
        parsed.copy(
            layoutName = parsed.layoutName.take(40).ifBlank { "Imported HUD" },
            crosshairSize = parsed.crosshairSize.coerceIn(4f, 24f),
            modules = parsed.modules.map { m ->
                m.copy(
                    xFraction = m.xFraction.coerceIn(0.01f, 0.88f),
                    yFraction = m.yFraction.coerceIn(0.01f, 0.88f),
                    scale = m.scale.coerceIn(0.6f, 1.6f),
                    opacity = m.opacity.coerceIn(0.25f, 1f)
                )
            }
        )
    }
}
