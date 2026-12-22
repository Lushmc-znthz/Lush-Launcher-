package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core LUSH LAUNCHER Palette (Sakura Blue Identity)
val LushMidnightNavy = Color(0xFF04091B)
val LushDeepNavy = Color(0xFF08122E)
val LushCardNavy = Color(0xFF0E1B3D)
val LushElevatedNavy = Color(0xFF15254F)
val LushIceBlue = Color(0xFF70D6FF)
val LushSkyBlue = Color(0xFF38B6FF)
val LushCyanGlow = Color(0xFF00E5FF)
val LushSakuraPink = Color(0xFFFF88C2)
val LushSakuraSoft = Color(0xFFFFB7DC)
val LushPureWhite = Color(0xFFF6FAFF)
val LushMutedBlue = Color(0xFF9FB4D6)
val LushSubtleBorder = Color(0xFF21366A)
val LushEmerald = Color(0xFF3CE69A)
val LushAmber = Color(0xFFFFC857)
val LushCrimson = Color(0xFFFF5E7E)

data class LushThemePreset(
    val id: String,
    val name: String,
    val isLight: Boolean,
    val backgroundStart: Color,
    val backgroundEnd: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val border: Color,
    val petalColor: Color,
    val particleColor: Color,
    val badgeLabel: String
)

val BuiltInLushThemes = listOf(
    LushThemePreset(
        id = "sakura_blue",
        name = "Sakura Blue",
        isLight = false,
        backgroundStart = Color(0xFF04091B),
        backgroundEnd = Color(0xFF0B1C42),
        surface = Color(0xFF0E1B3D),
        surfaceElevated = Color(0xFF162857),
        primary = LushSkyBlue,
        secondary = LushSakuraPink,
        tertiary = LushCyanGlow,
        onBackground = LushPureWhite,
        onSurfaceMuted = LushMutedBlue,
        border = Color(0xFF234078),
        petalColor = LushSakuraPink,
        particleColor = LushCyanGlow,
        badgeLabel = "DEFAULT"
    ),
    LushThemePreset(
        id = "ice_cyan",
        name = "Ice Cyan",
        isLight = false,
        backgroundStart = Color(0xFF03131E),
        backgroundEnd = Color(0xFF082A3E),
        surface = Color(0xFF0A2233),
        surfaceElevated = Color(0xFF11354D),
        primary = Color(0xFF2CE6FF),
        secondary = Color(0xFF9AEFFF),
        tertiary = Color(0xFF5C9DFF),
        onBackground = Color(0xFFF2FCFF),
        onSurfaceMuted = Color(0xFF8EC5D9),
        border = Color(0xFF1B5575),
        petalColor = Color(0xFF9AEFFF),
        particleColor = Color(0xFF2CE6FF),
        badgeLabel = "CRYO"
    ),
    LushThemePreset(
        id = "anime_night",
        name = "Anime Night",
        isLight = false,
        backgroundStart = Color(0xFF0A061C),
        backgroundEnd = Color(0xFF1C1040),
        surface = Color(0xFF160E30),
        surfaceElevated = Color(0xFF23184A),
        primary = Color(0xFF66B2FF),
        secondary = Color(0xFFFF6EC7),
        tertiary = Color(0xFF9F7AEA),
        onBackground = Color(0xFFF9F5FF),
        onSurfaceMuted = Color(0xFFB5A8D6),
        border = Color(0xFF39286B),
        petalColor = Color(0xFFFF78CB),
        particleColor = Color(0xFF66B2FF),
        badgeLabel = "NEON"
    ),
    LushThemePreset(
        id = "cherry_blossom",
        name = "Cherry Blossom",
        isLight = false,
        backgroundStart = Color(0xFF1A0B1B),
        backgroundEnd = Color(0xFF33142C),
        surface = Color(0xFF261224),
        surfaceElevated = Color(0xFF3B1D36),
        primary = Color(0xFFFF7EB6),
        secondary = Color(0xFF7AD7F0),
        tertiary = Color(0xFFFFC2DC),
        onBackground = Color(0xFFFFF5F9),
        onSurfaceMuted = Color(0xFFD9AEC4),
        border = Color(0xFF5C2C50),
        petalColor = Color(0xFFFFA6CE),
        particleColor = Color(0xFFFFD6E8),
        badgeLabel = "BLOOM"
    ),
    LushThemePreset(
        id = "midnight_blue",
        name = "Midnight Blue",
        isLight = false,
        backgroundStart = Color(0xFF020612),
        backgroundEnd = Color(0xFF09142B),
        surface = Color(0xFF0B152A),
        surfaceElevated = Color(0xFF142342),
        primary = Color(0xFF4D94FF),
        secondary = Color(0xFF66E0FF),
        tertiary = Color(0xFF7AA2FF),
        onBackground = Color(0xFFF2F6FF),
        onSurfaceMuted = Color(0xFF8EA3C7),
        border = Color(0xFF1E325C),
        petalColor = Color(0xFF66E0FF),
        particleColor = Color(0xFF4D94FF),
        badgeLabel = "STEALTH"
    ),
    LushThemePreset(
        id = "pure_white",
        name = "Pure White",
        isLight = true,
        backgroundStart = Color(0xFFF2F7FF),
        backgroundEnd = Color(0xFFE6F0FF),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFEBF3FF),
        primary = Color(0xFF0A7CFF),
        secondary = Color(0xFFE84F9B),
        tertiary = Color(0xFF009EC2),
        onBackground = Color(0xFF0B1733),
        onSurfaceMuted = Color(0xFF4E6288),
        border = Color(0xFFC9DAF5),
        petalColor = Color(0xFFFF88C2),
        particleColor = Color(0xFF38B6FF),
        badgeLabel = "LIGHT"
    ),
    LushThemePreset(
        id = "minecraft_classic",
        name = "Minecraft Classic",
        isLight = false,
        backgroundStart = Color(0xFF0B160E),
        backgroundEnd = Color(0xFF162B1A),
        surface = Color(0xFF122116),
        surfaceElevated = Color(0xFF1C3322),
        primary = Color(0xFF55D665),
        secondary = Color(0xFF5CE1FF),
        tertiary = Color(0xFFA6E34B),
        onBackground = Color(0xFFF4FFF5),
        onSurfaceMuted = Color(0xFF9AC2A1),
        border = Color(0xFF2B5234),
        petalColor = Color(0xFF7BE882),
        particleColor = Color(0xFF5CE1FF),
        badgeLabel = "VOXEL"
    )
)

fun findThemePreset(id: String): LushThemePreset =
    BuiltInLushThemes.firstOrNull { it.id == id } ?: BuiltInLushThemes.first()
