package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class TexturedQuadFace(
    val corners: List<Vec3>, // TL, TR, BR, BL in model space
    val uvX: Int,
    val uvY: Int,
    val uvW: Int,
    val uvH: Int,
    val bitmap: Bitmap,
    val shade: Float,
    val avgZ: Float,
    val isOuterLayer: Boolean = false
)

/**
 * Seamless, zero-grid-line 3D Minecraft character renderer.
 *
 * Maps each complete UV face onto its projected 3D perspective quad using Android's
 * native Canvas Matrix.setPolyToPoly() with nearest-neighbor sampling (isFilterBitmap = false,
 * isAntiAlias = false) so there are ZERO sub-pixel seams, ZERO dark grid lines, and crisp
 * authentic Minecraft pixel textures with full outer skin layer support (hat, jacket, sleeves, pants).
 */
@Composable
fun MinecraftCharacter3D(
    skinBitmap: Bitmap,
    capeBitmap: Bitmap?,
    username: String,
    isSlim: Boolean = false,
    yawOverride: Float? = null,
    showUsername: Boolean = true,
    idleAnimation: Boolean = true,
    modifier: Modifier = Modifier
) {
    var dragYaw by remember(yawOverride) { mutableFloatStateOf(yawOverride ?: -0.34f) }
    var dragPitch by remember { mutableFloatStateOf(0.06f) }

    val phase = if (idleAnimation) {
        val anim = rememberInfiniteTransition(label = "mc_char_idle")
        val p by anim.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
            label = "mc_idle_phase"
        )
        p
    } else 0f

    val idleSwing = sin(phase) * 0.065f
    val capeSwing = 0.22f + sin(phase * 1.15f) * 0.09f
    val breathBob = sin(phase * 2f) * 0.14f

    // Cache cropped crisp face bitmaps whenever skin/cape changes to eliminate GC & seams completely
    val faceCache = remember(skinBitmap, capeBitmap) { mutableMapOf<Long, Bitmap?>() }
    val reusablePaint = remember {
        Paint().apply {
            isFilterBitmap = false
            isAntiAlias = false
            isDither = false
        }
    }
    val reusableMatrix = remember { Matrix() }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, drag ->
                change.consume()
                dragYaw += drag.x * 0.015f
                dragPitch = (dragPitch - drag.y * 0.008f).coerceIn(-0.42f, 0.42f)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = (minOf(size.width / 20f, size.height / 35f)).coerceAtLeast(1f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.52f

            // Subtle grounded soft contact shadow & ambient backlight
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF000000).copy(alpha = 0.52f), Color.Transparent),
                    center = Offset(cx, cy + 16.0f * scale),
                    radius = 7.6f * scale
                ),
                topLeft = Offset(cx - 7.6f * scale, cy + 14.3f * scale),
                size = Size(15.2f * scale, 3.4f * scale)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF70D6FF).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(cx, cy - 2f * scale),
                    radius = 16f * scale
                ),
                radius = 16f * scale,
                center = Offset(cx, cy - 2f * scale)
            )

            val cosY = cos(dragYaw)
            val sinY = sin(dragYaw)
            val cosX = cos(dragPitch)
            val sinX = sin(dragPitch)

            fun rotatePt(v: Vec3): Vec3 {
                val x1 = v.x * cosY + v.z * sinY
                val z1 = -v.x * sinY + v.z * cosY
                val y2 = v.y * cosX - z1 * sinX
                val z2 = v.y * sinX + z1 * cosX
                return Vec3(x1, y2, z2)
            }

            fun project(v: Vec3): Offset {
                val dist = 68f
                val persp = dist / (dist - v.z)
                return Offset(cx + v.x * scale * persp, cy + v.y * scale * persp)
            }

            val faces = ArrayList<TexturedQuadFace>(64)

            val texScaleX = (skinBitmap.width / 64f).coerceAtLeast(1f)
            val texScaleY = if (skinBitmap.height >= skinBitmap.width) (skinBitmap.height / 64f).coerceAtLeast(1f)
            else (skinBitmap.height / 32f).coerceAtLeast(1f)

            fun addBox(
                x: Float, y: Float, z: Float,
                bw: Float, bh: Float, bd: Float,
                bmp: Bitmap,
                texFront: IntArray, // [u, v, w, h] in 64x64 logical units
                texBack: IntArray,
                texRight: IntArray,
                texLeft: IntArray,
                texTop: IntArray,
                texBottom: IntArray,
                pivotY: Float? = null,
                rotX: Float = 0f,
                isOuter: Boolean = false,
                useCapeScale: Boolean = false
            ) {
                val hw = bw / 2f
                val hh = bh / 2f
                val hd = bd / 2f
                val su = if (useCapeScale) (bmp.width / 64f).coerceAtLeast(1f) else texScaleX
                val sv = if (useCapeScale) (bmp.height / 32f).coerceAtLeast(1f) else texScaleY

                fun localPt(lx: Float, ly: Float, lz: Float): Vec3 {
                    var py = ly
                    var pz = lz
                    if (pivotY != null && rotX != 0f) {
                        val dy = py - pivotY
                        val cr = cos(rotX)
                        val sr = sin(rotX)
                        py = pivotY + dy * cr - pz * sr
                        pz = dy * sr + pz * cr
                    }
                    return rotatePt(Vec3(x + lx, y + py + breathBob, z + pz))
                }

                val p000 = localPt(-hw, -hh, -hd)
                val p100 = localPt(hw, -hh, -hd)
                val p110 = localPt(hw, hh, -hd)
                val p010 = localPt(-hw, hh, -hd)
                val p001 = localPt(-hw, -hh, hd)
                val p101 = localPt(hw, -hh, hd)
                val p111 = localPt(hw, hh, hd)
                val p011 = localPt(-hw, hh, hd)

                fun push(pts: List<Vec3>, uv: IntArray, shade: Float) {
                    val u = (uv[0] * su).toInt()
                    val v = (uv[1] * sv).toInt()
                    val w = (uv[2] * su).toInt().coerceAtLeast(1)
                    val h = (uv[3] * sv).toInt().coerceAtLeast(1)
                    if (u + w > bmp.width || v + h > bmp.height) return
                    val avgZ = (pts[0].z + pts[1].z + pts[2].z + pts[3].z) * 0.25f + (if (isOuter) 0.08f else 0f)
                    faces.add(TexturedQuadFace(pts, u, v, w, h, bmp, shade, avgZ, isOuter))
                }

                // Order of corners is strictly TL, TR, BR, BL facing outward
                push(listOf(p001, p101, p111, p011), texFront, 1.00f)
                push(listOf(p100, p000, p010, p110), texBack, 0.84f)
                push(listOf(p000, p001, p011, p010), texRight, 0.90f)
                push(listOf(p101, p100, p110, p111), texLeft, 0.86f)
                push(listOf(p000, p100, p101, p001), texTop, 1.04f)
                push(listOf(p011, p111, p110, p010), texBottom, 0.72f)
            }

            val is64 = skinBitmap.height >= skinBitmap.width
            val armW = if (isSlim) 3f else 4f
            val armWi = armW.toInt()
            val armOffX = 4f + armW / 2f

            // --- Base Player Rig ---
            // Head
            addBox(
                0f, -12f, 0f, 8f, 8f, 8f, skinBitmap,
                intArrayOf(8, 8, 8, 8), intArrayOf(24, 8, 8, 8),
                intArrayOf(0, 8, 8, 8), intArrayOf(16, 8, 8, 8),
                intArrayOf(8, 0, 8, 8), intArrayOf(16, 0, 8, 8)
            )
            // Outer Hat / Hair layer (expanded slightly by 0.55)
            addBox(
                0f, -12f, 0f, 8.9f, 8.9f, 8.9f, skinBitmap,
                intArrayOf(40, 8, 8, 8), intArrayOf(56, 8, 8, 8),
                intArrayOf(32, 8, 8, 8), intArrayOf(48, 8, 8, 8),
                intArrayOf(40, 0, 8, 8), intArrayOf(48, 0, 8, 8),
                isOuter = true
            )

            // Body / Torso
            addBox(
                0f, -2f, 0f, 8f, 12f, 4f, skinBitmap,
                intArrayOf(20, 20, 8, 12), intArrayOf(32, 20, 8, 12),
                intArrayOf(16, 20, 4, 12), intArrayOf(28, 20, 4, 12),
                intArrayOf(20, 16, 8, 4), intArrayOf(28, 16, 8, 4)
            )
            // Outer Jacket layer
            if (is64) {
                addBox(
                    0f, -2f, 0f, 8.5f, 12.5f, 4.5f, skinBitmap,
                    intArrayOf(20, 36, 8, 12), intArrayOf(32, 36, 8, 12),
                    intArrayOf(16, 36, 4, 12), intArrayOf(28, 36, 4, 12),
                    intArrayOf(20, 32, 8, 4), intArrayOf(28, 32, 8, 4),
                    isOuter = true
                )
            }

            // Right Arm
            addBox(
                -armOffX, -2f, 0f, armW, 12f, 4f, skinBitmap,
                intArrayOf(44, 20, armWi, 12), intArrayOf(52, 20, armWi, 12),
                intArrayOf(40, 20, 4, 12), intArrayOf(48, 20, 4, 12),
                intArrayOf(44, 16, armWi, 4), intArrayOf(48, 16, armWi, 4),
                pivotY = -5f, rotX = idleSwing
            )
            if (is64) {
                addBox(
                    -armOffX, -2f, 0f, armW + 0.45f, 12.45f, 4.45f, skinBitmap,
                    intArrayOf(44, 36, armWi, 12), intArrayOf(52, 36, armWi, 12),
                    intArrayOf(40, 36, 4, 12), intArrayOf(48, 36, 4, 12),
                    intArrayOf(44, 32, armWi, 4), intArrayOf(48, 32, armWi, 4),
                    pivotY = -5f, rotX = idleSwing, isOuter = true
                )
            }

            // Left Arm
            addBox(
                armOffX, -2f, 0f, armW, 12f, 4f, skinBitmap,
                if (is64) intArrayOf(36, 52, armWi, 12) else intArrayOf(44, 20, armWi, 12),
                if (is64) intArrayOf(44, 52, armWi, 12) else intArrayOf(52, 20, armWi, 12),
                if (is64) intArrayOf(32, 52, 4, 12) else intArrayOf(40, 20, 4, 12),
                if (is64) intArrayOf(40, 52, 4, 12) else intArrayOf(48, 20, 4, 12),
                if (is64) intArrayOf(36, 48, armWi, 4) else intArrayOf(44, 16, armWi, 4),
                if (is64) intArrayOf(40, 48, armWi, 4) else intArrayOf(48, 16, armWi, 4),
                pivotY = -5f, rotX = -idleSwing
            )
            if (is64) {
                addBox(
                    armOffX, -2f, 0f, armW + 0.45f, 12.45f, 4.45f, skinBitmap,
                    intArrayOf(52, 52, armWi, 12), intArrayOf(60, 52, armWi, 12),
                    intArrayOf(48, 52, 4, 12), intArrayOf(56, 52, 4, 12),
                    intArrayOf(52, 48, armWi, 4), intArrayOf(56, 48, armWi, 4),
                    pivotY = -5f, rotX = -idleSwing, isOuter = true
                )
            }

            // Right Leg
            addBox(
                -2f, 10f, 0f, 4f, 12f, 4f, skinBitmap,
                intArrayOf(4, 20, 4, 12), intArrayOf(12, 20, 4, 12),
                intArrayOf(0, 20, 4, 12), intArrayOf(8, 20, 4, 12),
                intArrayOf(4, 16, 4, 4), intArrayOf(8, 16, 4, 4),
                pivotY = -6f, rotX = -idleSwing * 0.5f
            )
            if (is64) {
                addBox(
                    -2f, 10f, 0f, 4.4f, 12.4f, 4.4f, skinBitmap,
                    intArrayOf(4, 36, 4, 12), intArrayOf(12, 36, 4, 12),
                    intArrayOf(0, 36, 4, 12), intArrayOf(8, 36, 4, 12),
                    intArrayOf(4, 32, 4, 4), intArrayOf(8, 32, 4, 4),
                    pivotY = -6f, rotX = -idleSwing * 0.5f, isOuter = true
                )
            }

            // Left Leg
            addBox(
                2f, 10f, 0f, 4f, 12f, 4f, skinBitmap,
                if (is64) intArrayOf(20, 52, 4, 12) else intArrayOf(4, 20, 4, 12),
                if (is64) intArrayOf(28, 52, 4, 12) else intArrayOf(12, 20, 4, 12),
                if (is64) intArrayOf(16, 52, 4, 12) else intArrayOf(0, 20, 4, 12),
                if (is64) intArrayOf(24, 52, 4, 12) else intArrayOf(8, 20, 4, 12),
                if (is64) intArrayOf(20, 48, 4, 4) else intArrayOf(4, 16, 4, 4),
                if (is64) intArrayOf(24, 48, 4, 4) else intArrayOf(8, 16, 4, 4),
                pivotY = -6f, rotX = idleSwing * 0.5f
            )
            if (is64) {
                addBox(
                    2f, 10f, 0f, 4.4f, 12.4f, 4.4f, skinBitmap,
                    intArrayOf(4, 52, 4, 12), intArrayOf(12, 52, 4, 12),
                    intArrayOf(0, 52, 4, 12), intArrayOf(8, 52, 4, 12),
                    intArrayOf(4, 48, 4, 4), intArrayOf(8, 48, 4, 4),
                    pivotY = -6f, rotX = idleSwing * 0.5f, isOuter = true
                )
            }

            // Animated 3D Cape attached to upper shoulders
            if (capeBitmap != null) {
                addBox(
                    0f, 0.2f, -2.9f, 9.6f, 15.2f, 0.7f, capeBitmap,
                    intArrayOf(12, 1, 10, 16), intArrayOf(1, 1, 10, 16),
                    intArrayOf(0, 1, 1, 16), intArrayOf(11, 1, 1, 16),
                    intArrayOf(1, 0, 10, 1), intArrayOf(11, 0, 10, 1),
                    pivotY = -7.6f, rotX = -capeSwing, useCapeScale = true
                )
            }

            faces.sortBy { it.avgZ }

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                for (f in faces) {
                    val p0 = project(f.corners[0])
                    val p1 = project(f.corners[1])
                    val p2 = project(f.corners[2])
                    val p3 = project(f.corners[3])

                    // Back-face culling
                    val cross = (p1.x - p0.x) * (p2.y - p0.y) - (p1.y - p0.y) * (p2.x - p0.x)
                    if (cross <= 0f) continue

                    val cacheKey = (f.bitmap.hashCode().toLong() shl 32) xor
                        ((f.uvX.toLong() shl 24) or (f.uvY.toLong() shl 16) or (f.uvW.toLong() shl 8) or f.uvH.toLong())

                    val faceBmp = if (faceCache.containsKey(cacheKey)) {
                        faceCache[cacheKey]
                    } else {
                        val cropped = extractFaceBitmap(f.bitmap, f.uvX, f.uvY, f.uvW, f.uvH, f.isOuterLayer)
                        faceCache[cacheKey] = cropped
                        cropped
                    } ?: continue

                    val srcPts = floatArrayOf(
                        0f, 0f,
                        faceBmp.width.toFloat(), 0f,
                        faceBmp.width.toFloat(), faceBmp.height.toFloat(),
                        0f, faceBmp.height.toFloat()
                    )
                    val dstPts = floatArrayOf(
                        p0.x, p0.y,
                        p1.x, p1.y,
                        p2.x, p2.y,
                        p3.x, p3.y
                    )
                    reusableMatrix.reset()
                    if (reusableMatrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
                        reusablePaint.colorFilter = if (kotlin.math.abs(f.shade - 1f) < 0.02f) null else {
                            ColorMatrixColorFilter(ColorMatrix().apply { setScale(f.shade, f.shade, f.shade, 1f) })
                        }
                        native.save()
                        native.concat(reusableMatrix)
                        native.drawBitmap(faceBmp, 0f, 0f, reusablePaint)
                        native.restore()
                    }
                }
            }
        }

        if (showUsername && username.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFF040918).copy(alpha = 0.65f)
            ) {
                Text(
                    text = username,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Extracts a crisp sub-bitmap for a single cube face.
 * Returns null if the face is completely transparent (skips invisible outer layers immediately).
 */
private fun extractFaceBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int, skipIfEmpty: Boolean): Bitmap? {
    if (x < 0 || y < 0 || x + w > src.width || y + h > src.height || w <= 0 || h <= 0) return null
    val out = Bitmap.createBitmap(src, x, y, w, h)
    if (skipIfEmpty) {
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)
        var anyOpaque = false
        for (px in pixels) {
            if ((px ushr 24) > 20) {
                anyOpaque = true
                break
            }
        }
        if (!anyOpaque) {
            out.recycle()
            return null
        }
    }
    return out
}
