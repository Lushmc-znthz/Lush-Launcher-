package com.example.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

data class BuiltInSkinPreset(
    val id: String,
    val name: String,
    val category: String, // Classic, Anime, Gaming, Cute, PvP, Casual
    val isSlim: Boolean,
    val skinTone: Int,
    val hairColor: Int,
    val eyeColor: Int,
    val shirtColor: Int,
    val accentColor: Int,
    val pantsColor: Int,
    val shoeColor: Int,
    val hasOuterJacket: Boolean = true
)

data class BuiltInCapePreset(
    val id: String,
    val name: String,
    val style: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val accentColor: Int
)

/**
 * Default Minecraft skins (Steve & Alex first) plus curated built-in presets.
 */
val BuiltInSkins = listOf(
    BuiltInSkinPreset(
        id = "builtin_steve",
        name = "Steve (Default)",
        category = "Classic",
        isSlim = false,
        skinTone = 0xFFC59373.toInt(),
        hairColor = 0xFF422A1B.toInt(),
        eyeColor = 0xFF493D9E.toInt(),
        shirtColor = 0xFF00A8B5.toInt(),
        accentColor = 0xFF0093A1.toInt(),
        pantsColor = 0xFF3A449C.toInt(),
        shoeColor = 0xFF6B6B6B.toInt(),
        hasOuterJacket = false
    ),
    BuiltInSkinPreset(
        id = "builtin_alex",
        name = "Alex (Default)",
        category = "Classic",
        isSlim = true,
        skinTone = 0xFFEBC3A4.toInt(),
        hairColor = 0xFFD9722E.toInt(),
        eyeColor = 0xFF4E8C38.toInt(),
        shirtColor = 0xFF6E9A43.toInt(),
        accentColor = 0xFF84B554.toInt(),
        pantsColor = 0xFF634832.toInt(),
        shoeColor = 0xFF7B7B7B.toInt(),
        hasOuterJacket = true
    ),
    BuiltInSkinPreset("builtin_sakura_knight", "Sakura Knight", "Anime", false, 0xFFF2C8B2.toInt(), 0xFF212D4E.toInt(), 0xFF00E5FF.toInt(), 0xFF14264F.toInt(), 0xFFFF88C2.toInt(), 0xFF0E1833.toInt(), 0xFF38B6FF.toInt()),
    BuiltInSkinPreset("builtin_cyan_striker", "Cyan Striker", "PvP", false, 0xFFE8BEAC.toInt(), 0xFF101926.toInt(), 0xFF38B6FF.toInt(), 0xFF132033.toInt(), 0xFF00E5FF.toInt(), 0xFF1A283B.toInt(), 0xFF00E5FF.toInt()),
    BuiltInSkinPreset("builtin_cherry_mage", "Cherry Mage", "Cute", true, 0xFFF6D2C1.toInt(), 0xFFFF9ECE.toInt(), 0xFF66B2FF.toInt(), 0xFFF2E8F5.toInt(), 0xFFFF7EB6.toInt(), 0xFF3B2447.toInt(), 0xFFFF88C2.toInt()),
    BuiltInSkinPreset("builtin_night_ninja", "Midnight Ninja", "Gaming", false, 0xFFD9AE96.toInt(), 0xFF0A0F1D.toInt(), 0xFFFF5E7E.toInt(), 0xFF101829.toInt(), 0xFF3CE69A.toInt(), 0xFF0B111E.toInt(), 0xFF24344D.toInt()),
    BuiltInSkinPreset("builtin_casual_sky", "Sky Hoodie", "Casual", true, 0xFFEEC5AE.toInt(), 0xFF63422B.toInt(), 0xFF2E7D32.toInt(), 0xFF5AA9FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF2D3A4F.toInt(), 0xFFE0E7FF.toInt()),
    BuiltInSkinPreset("builtin_frost_pro", "Frost Bedwars", "PvP", true, 0xFFF0C6B2.toInt(), 0xFFDCEEFF.toInt(), 0xFF00B8FF.toInt(), 0xFF1F3B5C.toInt(), 0xFF8BE8FF.toInt(), 0xFF16273B.toInt(), 0xFF70D6FF.toInt()),
    BuiltInSkinPreset("builtin_neon_kitsune", "Neon Kitsune", "Anime", true, 0xFFF5CFC0.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF66B2.toInt(), 0xFF1B1538.toInt(), 0xFFFF88C2.toInt(), 0xFF121029.toInt(), 0xFF70D6FF.toInt())
)

val BuiltInCapes = listOf(
    BuiltInCapePreset("builtin_sakura", "Sakura Blossom", "BLOSSOM", 0xFF0D1D42.toInt(), 0xFF38B6FF.toInt(), 0xFFFF88C2.toInt()),
    BuiltInCapePreset("builtin_cyan", "Crystal Cyan", "DIAMOND", 0xFF071B33.toInt(), 0xFF00E5FF.toInt(), 0xFFFFFFFF.toInt()),
    BuiltInCapePreset("builtin_navy", "LoomingLush Navy", "EMBLEM", 0xFF040A1E.toInt(), 0xFF38B6FF.toInt(), 0xFFFF9BD2.toInt()),
    BuiltInCapePreset("builtin_emerald", "Emerald Edge", "STRIPE", 0xFF0B241A.toInt(), 0xFF3CE69A.toInt(), 0xFFA6FFCB.toInt()),
    BuiltInCapePreset("builtin_sunset", "Sunset Blaze", "SUNSET", 0xFF2C123B.toInt(), 0xFFFF6B6B.toInt(), 0xFFFFD166.toInt()),
    BuiltInCapePreset("builtin_frost", "Pure Frost", "DIAMOND", 0xFF102A42.toInt(), 0xFF9EEEFF.toInt(), 0xFFFFFFFF.toInt())
)

object BuiltInSkinsAndCapes {
    /**
     * Generates a clean, authentic 64x64 Minecraft skin bitmap with subtle pixel shading
     * and outer hair/belt layers for Steve, Alex, and all built-in presets.
     */
    fun generateSkinBitmap(preset: BuiltInSkinPreset): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply { isAntiAlias = false }

        fun px(x: Int, y: Int, w: Int, h: Int, color: Int) {
            p.color = color
            c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
        }

        val skinDark = darken(preset.skinTone, 0.90f)
        val hairDark = darken(preset.hairColor, 0.85f)
        val shirtDark = darken(preset.shirtColor, 0.88f)
        val pantsDark = darken(preset.pantsColor, 0.86f)

        // Head base (front 8,8..16,16, sides, back, top, bottom)
        px(0, 8, 32, 8, preset.skinTone)
        px(8, 0, 8, 8, preset.hairColor) // top
        px(16, 0, 8, 8, skinDark) // bottom
        // Hair detail
        px(0, 8, 8, 4, preset.hairColor) // right
        px(16, 8, 8, 4, preset.hairColor) // left
        px(24, 8, 8, 7, preset.hairColor) // back
        px(8, 8, 8, 2, preset.hairColor) // forehead
        if (preset.id == "builtin_steve") {
            px(8, 10, 1, 1, preset.hairColor)
            px(15, 10, 1, 1, preset.hairColor)
            px(11, 13, 2, 1, skinDark) // nose
            px(10, 14, 4, 1, hairDark) // beard/smile
        } else if (preset.id == "builtin_alex") {
            // Side ponytail/bangs silhouette
            px(8, 9, 2, 2, preset.hairColor)
            px(14, 9, 2, 2, preset.hairColor)
            px(0, 11, 2, 4, preset.hairColor)
            px(10, 14, 4, 1, darken(preset.skinTone, 0.84f))
        } else {
            px(9, 10, 1, 1, hairDark)
            px(14, 10, 1, 1, hairDark)
            px(11, 14, 2, 1, darken(preset.skinTone, 0.85f))
        }
        // Subtle texture pixel variation on hair top
        px(9, 2, 2, 2, hairDark)
        px(13, 5, 2, 2, hairDark)
        // Eyes
        px(9, 12, 2, 1, 0xFFFFFFFF.toInt())
        px(10, 12, 1, 1, preset.eyeColor)
        px(13, 12, 2, 1, 0xFFFFFFFF.toInt())
        px(13, 12, 1, 1, preset.eyeColor)

        // Torso (front 20,20..28,32, back 32,20..40,32)
        px(16, 16, 24, 16, preset.shirtColor)
        px(20, 29, 8, 3, shirtDark)
        px(32, 29, 8, 3, shirtDark)
        if (preset.id == "builtin_steve") {
            px(22, 20, 4, 1, preset.skinTone) // collar
            px(21, 20, 1, 1, shirtDark)
            px(26, 20, 1, 1, shirtDark)
        } else if (preset.id == "builtin_alex") {
            px(20, 28, 8, 2, preset.pantsColor) // brown belt
            px(23, 28, 2, 2, 0xFFD9B26F.toInt()) // buckle
            px(22, 20, 4, 2, preset.skinTone) // collar
        } else {
            px(22, 20, 4, 11, preset.accentColor) // front emblem stripe
            px(34, 21, 4, 3, preset.accentColor) // back emblem
        }

        // Outer Jacket layer (only when enabled)
        if (preset.hasOuterJacket && preset.id != "builtin_alex") {
            px(20, 36, 2, 10, shirtDark)
            px(26, 36, 2, 10, shirtDark)
        }

        // Right Leg & Left Leg
        px(0, 16, 16, 16, preset.pantsColor)
        px(0, 29, 16, 3, preset.shoeColor)
        px(4, 25, 2, 3, pantsDark)
        px(16, 48, 16, 16, preset.pantsColor)
        px(16, 61, 16, 3, preset.shoeColor)
        px(22, 57, 2, 3, pantsDark)

        // Arms (Classic 4px or Slim 3px)
        val armW = if (preset.isSlim) 3 else 4
        // Right Arm
        px(40, 16, 16, 16, preset.shirtColor)
        px(44, 20, armW, 4, preset.shirtColor) // sleeve top
        px(44, 24, armW, 8, preset.skinTone) // forearm/hand
        px(40, 24, 4, 8, preset.skinTone)
        px(48, 24, 4, 8, preset.skinTone)
        px(52, 24, armW, 8, preset.skinTone)
        if (preset.id != "builtin_steve") {
            px(40, 24, 16, 2, preset.accentColor) // cuff
        }
        // Left Arm
        px(32, 48, 16, 16, preset.shirtColor)
        px(36, 52, armW, 4, preset.shirtColor)
        px(36, 56, armW, 8, preset.skinTone)
        px(32, 56, 4, 8, preset.skinTone)
        px(40, 56, 4, 8, preset.skinTone)
        px(44, 56, armW, 8, preset.skinTone)
        if (preset.id != "builtin_steve") {
            px(32, 56, 16, 2, preset.accentColor)
        }

        return bmp
    }

    /**
     * Generates a valid 64x32 Minecraft cape bitmap with crisp geometric / sakura designs.
     */
    fun generateCapeBitmap(preset: BuiltInCapePreset): Bitmap {
        val bmp = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply { isAntiAlias = false }
        fun rect(x: Int, y: Int, w: Int, h: Int, color: Int) {
            p.color = color
            c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), p)
        }

        rect(0, 0, 22, 18, preset.primaryColor)
        when (preset.style) {
            "BLOSSOM" -> {
                rect(2, 1, 8, 1, preset.secondaryColor)
                rect(4, 5, 4, 4, preset.accentColor)
                rect(5, 4, 2, 6, preset.accentColor)
                rect(3, 6, 6, 2, preset.accentColor)
                rect(5, 6, 2, 2, 0xFFFFFFFF.toInt())
                rect(2, 13, 8, 2, preset.secondaryColor)
            }
            "DIAMOND" -> {
                rect(5, 3, 2, 11, preset.secondaryColor)
                rect(3, 6, 6, 5, preset.secondaryColor)
                rect(4, 7, 4, 3, preset.accentColor)
                rect(2, 15, 8, 1, preset.secondaryColor)
            }
            "SUNSET" -> {
                rect(1, 1, 10, 5, preset.primaryColor)
                rect(1, 6, 10, 5, preset.secondaryColor)
                rect(1, 11, 10, 6, preset.accentColor)
                rect(4, 8, 4, 3, 0xFFFFFFFF.toInt())
            }
            else -> {
                rect(2, 2, 8, 14, preset.primaryColor)
                rect(3, 3, 2, 10, preset.secondaryColor)
                rect(3, 11, 6, 2, preset.secondaryColor)
                rect(7, 4, 2, 2, preset.accentColor)
            }
        }
        return bmp
    }

    fun isValidSkinDimensions(bmp: Bitmap): Boolean =
        (bmp.width == 64 && (bmp.height == 64 || bmp.height == 32)) ||
            (bmp.width % 64 == 0 && bmp.height % 32 == 0)

    private fun darken(color: Int, factor: Float): Int {
        val a = (color ushr 24) and 0xFF
        val r = (((color ushr 16) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val g = (((color ushr 8) and 0xFF) * factor).toInt().coerceIn(0, 255)
        val b = ((color and 0xFF) * factor).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
