package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.TouchControlButton
import com.example.domain.defaultTouchButtons
import com.example.domain.pvpTouchButtons

data class BuiltInControlIcon(val id: String, val label: String, val icon: ImageVector)

val ControlIconLibrary = listOf(
    BuiltInControlIcon("sword", "Attack", Icons.Rounded.FlashOn),
    BuiltInControlIcon("shield", "Block", Icons.Rounded.Shield),
    BuiltInControlIcon("jump", "Jump", Icons.Rounded.ArrowUpward),
    BuiltInControlIcon("sprint", "Sprint", Icons.Rounded.DirectionsRun),
    BuiltInControlIcon("inv", "Pack", Icons.Rounded.Backpack),
    BuiltInControlIcon("chat", "Chat", Icons.Rounded.ChatBubbleOutline),
    BuiltInControlIcon("eye", "View", Icons.Rounded.Visibility),
    BuiltInControlIcon("drop", "Drop", Icons.Rounded.Download),
    BuiltInControlIcon("aim", "Aim", Icons.Rounded.CenterFocusStrong),
    BuiltInControlIcon("mouse", "Mouse", Icons.Rounded.Mouse),
    BuiltInControlIcon("pad", "Pad", Icons.Rounded.Gamepad),
    BuiltInControlIcon("star", "Star", Icons.Rounded.Star)
)

fun resolveControlIcon(name: String): ImageVector? =
    ControlIconLibrary.firstOrNull { it.id == name }?.icon

fun buildTouchPreset(name: String): List<TouchControlButton> = when (name) {
    "PvP" -> pvpTouchButtons()
    "Survival" -> listOf(
        TouchControlButton("joystick", "MOVE", "WASD", 0.14f, 0.72f, 110f, 0.76f, "#3CE69A", isJoystick = true),
        TouchControlButton("attack", "HIT", "MOUSE_LEFT", 0.82f, 0.62f, 62f, 0.86f, "#FF5E7E", iconName = "sword"),
        TouchControlButton("place", "USE", "MOUSE_RIGHT", 0.91f, 0.44f, 56f, 0.84f, "#70D6FF", iconName = "shield"),
        TouchControlButton("jump", "JMP", "SPACE", 0.90f, 0.78f, 60f, 0.86f, "#38B6FF", iconName = "jump"),
        TouchControlButton("sneak", "SNK", "SHIFT", 0.73f, 0.82f, 52f, 0.80f, "#FFC857", isToggle = true),
        TouchControlButton("inv", "INV", "KEY_E", 0.50f, 0.88f, 48f, 0.80f, "#F6FAFF", iconName = "inv"),
        TouchControlButton("drop", "DRP", "KEY_Q", 0.36f, 0.88f, 44f, 0.76f, "#FF88C2", iconName = "drop"),
        TouchControlButton("chat", "CHAT", "KEY_T", 0.76f, 0.14f, 44f, 0.72f, "#70D6FF", iconName = "chat"),
        TouchControlButton("persp", "F5", "KEY_F5", 0.88f, 0.14f, 44f, 0.72f, "#FF88C2", iconName = "eye")
    )
    "Building" -> listOf(
        TouchControlButton("joystick", "MOVE", "WASD", 0.14f, 0.74f, 108f, 0.74f, "#70D6FF", isJoystick = true),
        TouchControlButton("place", "PLACE", "MOUSE_RIGHT", 0.84f, 0.56f, 66f, 0.88f, "#3CE69A", iconName = "shield"),
        TouchControlButton("attack", "BRK", "MOUSE_LEFT", 0.74f, 0.66f, 56f, 0.82f, "#FF88C2", iconName = "sword"),
        TouchControlButton("jump", "FLY", "SPACE", 0.90f, 0.78f, 58f, 0.84f, "#38B6FF", iconName = "jump"),
        TouchControlButton("sneak", "DN", "SHIFT", 0.76f, 0.84f, 50f, 0.80f, "#FFC857", isToggle = true),
        TouchControlButton("pick", "PICK", "MOUSE_MIDDLE", 0.90f, 0.34f, 48f, 0.82f, "#00E5FF", iconName = "mouse"),
        TouchControlButton("inv", "BLK", "KEY_E", 0.50f, 0.88f, 50f, 0.84f, "#F6FAFF", iconName = "inv")
    )
    "Minimal" -> listOf(
        TouchControlButton("joystick", "MOVE", "WASD", 0.14f, 0.76f, 96f, 0.58f, "#38B6FF", isJoystick = true),
        TouchControlButton("attack", "ATK", "MOUSE_LEFT", 0.84f, 0.64f, 54f, 0.62f, "#FF88C2"),
        TouchControlButton("place", "USE", "MOUSE_RIGHT", 0.92f, 0.48f, 48f, 0.60f, "#70D6FF"),
        TouchControlButton("jump", "JMP", "SPACE", 0.90f, 0.80f, 52f, 0.62f, "#3CE69A"),
        TouchControlButton("inv", "INV", "KEY_E", 0.50f, 0.90f, 44f, 0.58f, "#F6FAFF")
    )
    "Creator" -> listOf(
        TouchControlButton("joystick", "MOVE", "WASD", 0.14f, 0.72f, 102f, 0.68f, "#70D6FF", isJoystick = true),
        TouchControlButton("persp", "F5", "KEY_F5", 0.86f, 0.18f, 48f, 0.82f, "#FF88C2", iconName = "eye"),
        TouchControlButton("hidehud", "F1", "KEY_F1", 0.74f, 0.18f, 48f, 0.82f, "#00E5FF", iconName = "star"),
        TouchControlButton("zoom", "ZOOM", "KEY_C", 0.86f, 0.40f, 48f, 0.82f, "#3CE69A", isToggle = true, iconName = "aim"),
        TouchControlButton("jump", "UP", "SPACE", 0.89f, 0.72f, 54f, 0.78f, "#38B6FF", iconName = "jump"),
        TouchControlButton("sneak", "DN", "SHIFT", 0.76f, 0.80f, 50f, 0.78f, "#FFC857", isToggle = true),
        TouchControlButton("inv", "INV", "KEY_E", 0.50f, 0.88f, 46f, 0.75f, "#F6FAFF", iconName = "inv")
    )
    else -> defaultTouchButtons()
}
