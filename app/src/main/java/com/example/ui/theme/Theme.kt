package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class LushVisualConfig(
    val preset: LushThemePreset = BuiltInLushThemes.first(),
    val cardOpacity: Float = 0.56f,
    val cornerRadiusDp: Float = 10f,
    val uiScale: Float = 0.96f,
    val backgroundSceneId: String = "cherry_blossom_world",
    val backgroundBrightness: Float = 0.92f,
    val backgroundBlur: Float = 0f,
    val backgroundOpacity: Float = 1f,
    val backgroundPosition: String = "CENTER",
    val backgroundAnimEnabled: Boolean = true,
    val customWallpaperUri: String? = null,
    val particlesEnabled: Boolean = true,
    val sakuraPetalsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val animationQuality: Int = 1
)

val LocalLushVisuals = staticCompositionLocalOf { LushVisualConfig() }

@Composable
fun LushLauncherTheme(
    visuals: LushVisualConfig = LushVisualConfig(),
    content: @Composable () -> Unit
) {
    val preset = visuals.preset
    val colorScheme = if (preset.isLight) {
        lightColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            primaryContainer = preset.primary.copy(alpha = 0.16f),
            onPrimaryContainer = preset.primary,
            secondary = preset.secondary,
            onSecondary = Color.White,
            secondaryContainer = preset.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = preset.secondary,
            tertiary = preset.tertiary,
            onTertiary = Color.White,
            background = preset.backgroundStart,
            onBackground = preset.onBackground,
            surface = preset.surface.copy(alpha = 0.85f),
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated.copy(alpha = 0.72f),
            onSurfaceVariant = preset.onSurfaceMuted,
            outline = preset.border.copy(alpha = 0.55f),
            outlineVariant = preset.border.copy(alpha = 0.35f),
            error = LushCrimson,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = preset.primary,
            onPrimary = Color(0xFF021024),
            primaryContainer = preset.primary.copy(alpha = 0.18f),
            onPrimaryContainer = LushPureWhite,
            secondary = preset.secondary,
            onSecondary = Color(0xFF230417),
            secondaryContainer = preset.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = LushPureWhite,
            tertiary = preset.tertiary,
            onTertiary = Color(0xFF02141E),
            background = preset.backgroundStart,
            onBackground = preset.onBackground,
            surface = preset.surface.copy(alpha = 0.88f),
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated.copy(alpha = 0.65f),
            onSurfaceVariant = preset.onSurfaceMuted,
            outline = preset.border.copy(alpha = 0.55f),
            outlineVariant = preset.border.copy(alpha = 0.32f),
            error = LushCrimson,
            onError = Color(0xFF2B000B)
        )
    }

    val radius = visuals.cornerRadiusDp.coerceIn(4f, 18f).dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((radius * 0.4f).coerceAtLeast(3.dp)),
        small = RoundedCornerShape((radius * 0.7f).coerceAtLeast(5.dp)),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((radius * 1.2f).coerceAtMost(18.dp)),
        extraLarge = RoundedCornerShape(16.dp)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = preset.isLight
            controller.isAppearanceLightNavigationBars = preset.isLight
        }
    }

    CompositionLocalProvider(LocalLushVisuals provides visuals) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLushTypography(visuals.uiScale),
            shapes = shapes,
            content = content
        )
    }
}
