package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.theme.LocalLushVisuals
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class PetalSeed(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val drift: Float,
    val rotation: Float
)

private data class SparkSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float
)

@Composable
fun LushAmbientBackground(
    modifier: Modifier = Modifier,
    intense: Boolean = false
) {
    val visuals = LocalLushVisuals.current
    val preset = visuals.preset
    val petalCount = if (visuals.reducedMotion || !visuals.sakuraPetalsEnabled) 0
    else when (visuals.animationQuality) {
        0 -> if (intense) 10 else 5
        1 -> if (intense) 18 else 10
        else -> if (intense) 28 else 14
    }
    val sparkCount = if (visuals.reducedMotion || !visuals.particlesEnabled) 0
    else when (visuals.animationQuality) {
        0 -> if (intense) 12 else 6
        1 -> if (intense) 22 else 12
        else -> if (intense) 36 else 18
    }

    val petals = remember(petalCount) {
        val r = Random(42)
        List(petalCount) {
            PetalSeed(
                x = r.nextFloat(),
                y = r.nextFloat(),
                size = 6f + r.nextFloat() * 10f,
                speed = 0.08f + r.nextFloat() * 0.14f,
                drift = (r.nextFloat() - 0.5f) * 0.14f,
                rotation = r.nextFloat() * 360f
            )
        }
    }
    val sparks = remember(sparkCount) {
        val r = Random(108)
        List(sparkCount) {
            SparkSeed(
                x = r.nextFloat(),
                y = r.nextFloat(),
                radius = 1.6f + r.nextFloat() * 3.0f,
                phase = r.nextFloat() * 6.28f,
                speed = 0.4f + r.nextFloat() * 0.9f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "lush_ambient")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (intense) 10000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_clock"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(preset.backgroundStart, preset.backgroundEnd, preset.backgroundStart)
                )
            )
    ) {
        if (!visuals.customWallpaperUri.isNullOrBlank()) {
            AsyncImage(
                model = visuals.customWallpaperUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = (0.38f * visuals.backgroundBrightness).coerceIn(0.15f, 0.75f),
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(preset.backgroundStart.copy(alpha = (1f - visuals.backgroundBrightness * 0.52f).coerceIn(0.32f, 0.85f)))
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft atmospheric glowing orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(preset.primary.copy(alpha = if (intense) 0.28f else 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.18f, size.height * 0.14f),
                radius = size.width * 0.72f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(preset.secondary.copy(alpha = if (intense) 0.24f else 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.78f),
                    radius = size.width * 0.68f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.78f),
                radius = size.width * 0.68f
            )

            // Ambient blue/cyan luminous sparks
            sparks.forEach { sp ->
                val pulse = 0.35f + 0.65f * ((sin(clock * 6.283f * sp.speed + sp.phase) + 1f) * 0.5f)
                val py = ((sp.y - clock * sp.speed * 0.18f) % 1f + 1f) % 1f
                drawCircle(
                    color = preset.particleColor.copy(alpha = pulse * (if (intense) 0.72f else 0.38f)),
                    radius = sp.radius * (if (intense) 1.3f else 1f),
                    center = Offset(sp.x * size.width, py * size.height)
                )
            }

            // Drifting sakura petals
            petals.forEach { pt ->
                val yNorm = ((pt.y + clock * (1f + pt.speed * 2f)) % 1.15f) - 0.08f
                val xNorm = ((pt.x + sin(clock * 6.283f + pt.rotation) * 0.04f + clock * pt.drift) % 1f + 1f) % 1f
                val cx = xNorm * size.width
                val cy = yNorm * size.height
                val deg = pt.rotation + clock * 260f
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    val path = Path().apply {
                        moveTo(cx, cy - pt.size)
                        quadraticBezierTo(cx + pt.size * 0.9f, cy - pt.size * 0.2f, cx, cy + pt.size)
                        quadraticBezierTo(cx - pt.size * 0.9f, cy - pt.size * 0.2f, cx, cy - pt.size)
                        close()
                    }
                    drawPath(path = path, color = preset.petalColor.copy(alpha = if (intense) 0.68f else 0.42f))
                }
            }
        }
    }
}
