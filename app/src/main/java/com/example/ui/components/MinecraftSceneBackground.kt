package com.example.ui.components

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalLushVisuals

data class MinecraftScenePreset(
    val id: String,
    val name: String,
    val category: String,
    @param:DrawableRes val drawableRes: Int,
    val tintOverlay: Color = Color.Transparent,
    val vignetteAlpha: Float = 0.42f
)

/**
 * Real high-resolution shader-lit Minecraft landscape artwork presets.
 * Zero blocky procedural placeholder shapes.
 */
val BuiltInMinecraftScenes = listOf(
    MinecraftScenePreset(
        id = "cherry_blossom_world",
        name = "Cherry Blossom Grove",
        category = "Sakura",
        drawableRes = R.drawable.img_bg_cherry_blossom,
        tintOverlay = Color(0xFF061026).copy(alpha = 0.14f),
        vignetteAlpha = 0.44f
    ),
    MinecraftScenePreset(
        id = "minecraft_mountains",
        name = "Alpine Peaks",
        category = "Mountains",
        drawableRes = R.drawable.img_bg_mountains,
        tintOverlay = Color(0xFF051324).copy(alpha = 0.16f),
        vignetteAlpha = 0.46f
    ),
    MinecraftScenePreset(
        id = "minecraft_sunset",
        name = "Riverside Village Sunset",
        category = "Sunset",
        drawableRes = R.drawable.img_bg_sunset,
        tintOverlay = Color(0xFF140818).copy(alpha = 0.14f),
        vignetteAlpha = 0.45f
    ),
    MinecraftScenePreset(
        id = "snowy_mountains",
        name = "Aurora Snowy Valley",
        category = "Snow",
        drawableRes = R.drawable.img_bg_snowy_night,
        tintOverlay = Color(0xFF020A1E).copy(alpha = 0.12f),
        vignetteAlpha = 0.38f
    ),
    MinecraftScenePreset(
        id = "beautiful_plains",
        name = "Sunlit Forest & Plains",
        category = "Plains",
        drawableRes = R.drawable.img_bg_forest_plains,
        tintOverlay = Color(0xFF061626).copy(alpha = 0.20f),
        vignetteAlpha = 0.50f
    ),
    MinecraftScenePreset(
        id = "sakura_landscape",
        name = "Sakura Twilight",
        category = "Sakura",
        drawableRes = R.drawable.img_bg_cherry_blossom,
        tintOverlay = Color(0xFF160830).copy(alpha = 0.34f),
        vignetteAlpha = 0.48f
    ),
    MinecraftScenePreset(
        id = "minecraft_night_sky",
        name = "Midnight Frost",
        category = "Night",
        drawableRes = R.drawable.img_bg_snowy_night,
        tintOverlay = Color(0xFF010412).copy(alpha = 0.28f),
        vignetteAlpha = 0.44f
    ),
    MinecraftScenePreset(
        id = "minecraft_village",
        name = "Lantern Village",
        category = "Village",
        drawableRes = R.drawable.img_bg_sunset,
        tintOverlay = Color(0xFF0B0F26).copy(alpha = 0.24f),
        vignetteAlpha = 0.46f
    ),
    MinecraftScenePreset(
        id = "minecraft_forest",
        name = "Emerald River",
        category = "Forest",
        drawableRes = R.drawable.img_bg_forest_plains,
        tintOverlay = Color(0xFF04211E).copy(alpha = 0.30f),
        vignetteAlpha = 0.48f
    ),
    MinecraftScenePreset(
        id = "ocean_and_island",
        name = "Glacial Waterfall",
        category = "Mountains",
        drawableRes = R.drawable.img_bg_mountains,
        tintOverlay = Color(0xFF04243D).copy(alpha = 0.30f),
        vignetteAlpha = 0.46f
    )
)

fun findMinecraftScene(id: String): MinecraftScenePreset =
    BuiltInMinecraftScenes.firstOrNull { it.id == id } ?: BuiltInMinecraftScenes.first()

@Composable
fun MinecraftSceneBackground(
    modifier: Modifier = Modifier,
    sceneIdOverride: String? = null,
    isThumbnail: Boolean = false
) {
    val visuals = LocalLushVisuals.current
    val scene = remember(sceneIdOverride, visuals.backgroundSceneId) {
        findMinecraftScene(sceneIdOverride ?: visuals.backgroundSceneId)
    }

    val brightness = if (isThumbnail) 1f else visuals.backgroundBrightness.coerceIn(0.35f, 1.15f)
    val opacity = if (isThumbnail) 1f else visuals.backgroundOpacity.coerceIn(0.3f, 1f)
    val align = when (visuals.backgroundPosition) {
        "TOP" -> Alignment.TopCenter
        "BOTTOM" -> Alignment.BottomCenter
        else -> Alignment.Center
    }

    val blurModifier = if (!isThumbnail && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && visuals.backgroundBlur > 0.04f) {
        Modifier.blur((visuals.backgroundBlur * 16f).dp)
    } else {
        Modifier
    }

    val animateZoom = !isThumbnail && visuals.backgroundAnimEnabled && !visuals.reducedMotion
    val zoomScale = if (animateZoom) {
        val transition = rememberInfiniteTransition(label = "bg_kenburns")
        val animVal by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bg_scale"
        )
        animVal
    } else {
        1.0f
    }

    val colorFilter = remember(brightness) {
        if (kotlin.math.abs(brightness - 1f) < 0.02f) null
        else ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(brightness, brightness, brightness, 1f) })
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030816))
    ) {
        if (!isThumbnail && !visuals.customWallpaperUri.isNullOrBlank()) {
            AsyncImage(
                model = visuals.customWallpaperUri,
                contentDescription = "Custom launcher background",
                contentScale = ContentScale.Crop,
                alignment = align,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                    .then(blurModifier)
                    .alpha(opacity)
            )
        } else {
            Image(
                painter = painterResource(scene.drawableRes),
                contentDescription = scene.name,
                contentScale = ContentScale.Crop,
                alignment = align,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                    .then(blurModifier)
                    .alpha(opacity)
            )
        }

        // Mood tint overlay
        if (scene.tintOverlay.alpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scene.tintOverlay)
            )
        }

        // Subtle readability scrim — preserves central sunlit artwork clearly while anchoring UI contrast
        if (!isThumbnail) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 0.85f),
                            0.35f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 0.25f),
                            0.72f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 0.55f),
                            1.0f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 1.15f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 0.72f),
                            0.28f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to Color(0xFF020714).copy(alpha = scene.vignetteAlpha * 0.52f)
                        )
                    )
            )
        }
    }
}
