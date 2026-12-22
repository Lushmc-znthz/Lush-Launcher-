package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LushAmbientBackground
import com.example.ui.theme.LocalLushVisuals
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    introStyle: String,
    onPlayStartupSound: () -> Unit,
    onFinished: () -> Unit
) {
    val visuals = LocalLushVisuals.current
    val preset = visuals.preset
    val logoScale = remember { Animatable(if (introStyle == "MINIMAL_FADE") 0.96f else 0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0f) }
    var showCreator by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onPlayStartupSound()
        logoAlpha.animateTo(1f, tween(if (visuals.reducedMotion) 250 else 650, easing = FastOutSlowInEasing))
        if (!visuals.reducedMotion) {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        } else {
            logoScale.snapTo(1f)
        }
        showCreator = true
        progressAnim.animateTo(1f, tween(if (visuals.reducedMotion) 550 else 1600, easing = FastOutSlowInEasing))
        delay(200)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LushAmbientBackground(intense = introStyle != "MINIMAL_FADE")

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 18.dp)
        ) {
            // Skip Intro top-right
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("skip_intro_button"),
                shape = CircleShape,
                color = preset.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, preset.border)
            ) {
                TextButton(onClick = onFinished) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        color = preset.onBackground,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Landscape centered hero split: Glowing Logo LEFT, Branding Wordmark RIGHT
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                ) {
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        preset.tertiary.copy(alpha = 0.45f),
                                        preset.secondary.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    Image(
                        painter = painterResource(R.drawable.lush_logo),
                        contentDescription = stringResource(R.string.brand_title),
                        modifier = Modifier
                            .size(152.dp)
                            .clip(RoundedCornerShape(34.dp))
                    )
                }

                Spacer(Modifier.width(34.dp))

                AnimatedVisibility(
                    visible = showCreator,
                    enter = fadeIn(tween(420)),
                    exit = fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = preset.secondary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, preset.secondary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "OFFICIAL LOOMINGLUSH CLIENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = preset.secondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.brand_title),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 46.sp,
                                letterSpacing = 3.5.sp
                            ),
                            color = preset.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 28.dp, height = 2.5.dp)
                                    .background(preset.secondary, CircleShape)
                            )
                            Text(
                                text = stringResource(R.string.brand_creator),
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.2.sp),
                                color = preset.tertiary
                            )
                        }
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = preset.onSurfaceMuted
                        )
                        Text(
                            text = "PROUDLY BUILT IN BANGLADESH",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.6.sp),
                            color = preset.secondary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Bottom widescreen loader strip
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progressAnim.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = preset.tertiary,
                    trackColor = preset.border.copy(alpha = 0.5f),
                    strokeCap = StrokeCap.Round
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Initializing LUSH LAUNCHER Sakura Blue Engine…",
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.onSurfaceMuted
                    )
                    Text(
                        text = "LOOMINGLUSH • v1.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = preset.secondary
                    )
                }
            }
        }
    }
}
