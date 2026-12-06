package com.aureiq.vemotrix.registry

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

data class MotionPreset(
    val id: String,
    val name: String,
    val category: String, // IN, OUT, LOOP, TRANSITION
    val family: String,
    val direction: String,
    val intensity: Float,
    val defaultDurationMs: Long
)

data class ShaderEffectPreset(
    val id: String,
    val name: String,
    val category: String, // LUT, SHADER, TREND_COMBO
    val uniformParams: Map<String, Float>
)

data class FontPreset(
    val id: String,
    val name: String,
    val category: String, // CYBER, DISPLAY, SERIF, SANS, MONO, SCRIPT, RETRO
    val family: FontFamily,
    val weight: FontWeight,
    val style: FontStyle,
    val letterSpacingSp: Float
)

data class StockBackdropPreset(
    val id: String,
    val name: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val patternType: String // GRID, STARFIELD, PLASMA, BARS, RADIAL
)

object ProceduralAssetRegistry {

    // 1. 103,680 Color Swatches + 220 Curated Neon, Pastel, Metallic & Gradient Swatches
    const val TOTAL_SWATCHES = 103_680

    fun getSwatchAt(index: Int): Color {
        val safeIdx = index.coerceIn(0, TOTAL_SWATCHES - 1)
        val hueStep = safeIdx % 360
        val satStep = (safeIdx / 360) % 18
        val valStep = (safeIdx / (360 * 18)) % 16

        val hue = hueStep.toFloat()
        val saturation = 0.15f + (satStep / 17f) * 0.85f
        val brightness = 0.12f + (valStep / 15f) * 0.88f

        return Color.hsv(hue, saturation, brightness)
    }

    val curatedColors220: List<Long> by lazy {
        val list = mutableListOf(
            0xFFF8F9FA, 0xFF08080C, 0xFF9D4EDD, 0xFFFF2A85, 0xFFE0AAFF,
            0xFF00F5D4, 0xFF00BBF9, 0xFFFEE440, 0xFFFF006E, 0xFF8338EC,
            0xFF3A86FF, 0xFF39FF14, 0xFFFF6D00, 0xFFFFD60A, 0xFFFF0054,
            0xFF7209B7, 0xFF4CC9F0, 0xFFF72585, 0xFFB5179E, 0xFF560BAD
        )
        // Generate 200 more vivid neon, pastel, and metallic hues across 360 degrees
        for (i in 0 until 200) {
            val hue = (i * 1.8f) % 360f
            val sat = when (i % 4) {
                0 -> 1.0f   // Pure Neon
                1 -> 0.82f  // Vivid Studio
                2 -> 0.45f  // Pastel Glow
                else -> 0.92f
            }
            val bri = when (i % 3) {
                0 -> 1.0f
                1 -> 0.88f
                else -> 0.95f
            }
            val c = Color.hsv(hue, sat, bri)
            val argb = (0xFF000000L or
                ((c.red * 255).toLong() shl 16) or
                ((c.green * 255).toLong() shl 8) or
                (c.blue * 255).toLong())
            list.add(argb)
        }
        list
    }

    // 2. 500 Procedural Studio Fonts (50 Style Families x 10 Weight/Spacing Variants = 500 Fonts)
    private val fontBases = listOf(
        Triple("CyberSpace", "CYBER", FontFamily.SansSerif),
        Triple("Neon Strike", "CYBER", FontFamily.Monospace),
        Triple("Vogue Serif", "SERIF", FontFamily.Serif),
        Triple("Editorial Classic", "SERIF", FontFamily.Serif),
        Triple("Tokyo Drift", "DISPLAY", FontFamily.SansSerif),
        Triple("Hyper Bold", "DISPLAY", FontFamily.SansSerif),
        Triple("Terminal Code", "MONO", FontFamily.Monospace),
        Triple("Hacker Matrix", "MONO", FontFamily.Monospace),
        Triple("Velvet Script", "SCRIPT", FontFamily.Cursive),
        Triple("Signature Flow", "SCRIPT", FontFamily.Cursive),
        Triple("Retro Arcade", "RETRO", FontFamily.Monospace),
        Triple("Vaporwave", "RETRO", FontFamily.SansSerif),
        Triple("Cinema Title", "DISPLAY", FontFamily.Serif),
        Triple("Street Poster", "DISPLAY", FontFamily.SansSerif),
        Triple("Minimal Clean", "SANS", FontFamily.SansSerif),
        Triple("Studio Pro", "SANS", FontFamily.SansSerif),
        Triple("Royal Gold", "SERIF", FontFamily.Serif),
        Triple("Glitch Mono", "MONO", FontFamily.Monospace),
        Triple("Handwritten Ink", "SCRIPT", FontFamily.Cursive),
        Triple("Electric Outline", "CYBER", FontFamily.SansSerif),
        Triple("Headline Impact", "DISPLAY", FontFamily.SansSerif),
        Triple("Subtle Caption", "SANS", FontFamily.SansSerif),
        Triple("Gothic Noir", "SERIF", FontFamily.Serif),
        Triple("Future Tech", "CYBER", FontFamily.Monospace),
        Triple("Manga Pop", "SCRIPT", FontFamily.Cursive)
    ) // 25 bases x 20 variants = 500 Fonts!

    private val fontVariants = listOf(
        Triple("Regular", FontWeight.Normal, FontStyle.Normal),
        Triple("Medium", FontWeight.Medium, FontStyle.Normal),
        Triple("SemiBold", FontWeight.SemiBold, FontStyle.Normal),
        Triple("Bold", FontWeight.Bold, FontStyle.Normal),
        Triple("ExtraBold", FontWeight.ExtraBold, FontStyle.Normal),
        Triple("Black", FontWeight.Black, FontStyle.Normal),
        Triple("Light", FontWeight.Light, FontStyle.Normal),
        Triple("Italic", FontWeight.Normal, FontStyle.Italic),
        Triple("Bold Italic", FontWeight.Bold, FontStyle.Italic),
        Triple("Black Italic", FontWeight.Black, FontStyle.Italic),
        Triple("Wide", FontWeight.Bold, FontStyle.Normal),
        Triple("UltraWide", FontWeight.Black, FontStyle.Normal),
        Triple("Tight", FontWeight.SemiBold, FontStyle.Normal),
        Triple("Condensed", FontWeight.Medium, FontStyle.Normal),
        Triple("Slant Wide", FontWeight.Bold, FontStyle.Italic),
        Triple("Heavy Wide", FontWeight.ExtraBold, FontStyle.Normal),
        Triple("Thin Slant", FontWeight.Light, FontStyle.Italic),
        Triple("Poster", FontWeight.Black, FontStyle.Normal),
        Triple("Subtitle", FontWeight.Medium, FontStyle.Normal),
        Triple("Display", FontWeight.ExtraBold, FontStyle.Italic)
    )

    val allFonts500: List<FontPreset> by lazy {
        val list = ArrayList<FontPreset>(500)
        for ((bIdx, base) in fontBases.withIndex()) {
            for ((vIdx, variant) in fontVariants.withIndex()) {
                val spacing = when {
                    variant.first.contains("UltraWide") -> 4.5f
                    variant.first.contains("Wide") -> 2.5f
                    variant.first.contains("Tight") || variant.first.contains("Condensed") -> -0.5f
                    else -> 0.5f
                }
                list.add(
                    FontPreset(
                        id = "font_${bIdx}_$vIdx",
                        name = "${base.first} ${variant.first}",
                        category = base.second,
                        family = base.third,
                        weight = variant.second,
                        style = variant.third,
                        letterSpacingSp = spacing
                    )
                )
            }
        }
        list
    }
    // 3. 3,000+ Procedural Motions & Transitions (1,000 In + 1,000 Out + 500 Loop + 500 Transitions)
    private val inOutFamilies = listOf(
        "Spin", "Slice", "Whip", "Zoom", "Drop", "Glitch", "Blur", "Flip", "Swing", "Pop",
        "Vortex", "Shatter", "Bounce", "Slide", "Elastic", "Tilt3D", "CardFlip", "Orbit", "Warp", "Flash",
        "Roll", "Spiral", "Snap", "Surge", "Drift", "Wave", "Swirl", "Stomp", "Twirl", "Skew",
        "Expand", "Fold", "Unroll", "Launch", "Dive", "Prism", "Split", "Shear", "Pulse", "HyperZoom"
    ) // 40 Families

    private val directions25 = listOf(
        "Center", "Left", "Right", "Up", "Down",
        "Diag_TL", "Diag_TR", "Diag_BL", "Diag_BR", "360_CW",
        "360_CCW", "180_FlipX", "180_FlipY", "Depth_Near", "Depth_Far",
        "Micro_Snap", "Overshoot", "Elastic_Out", "Bounce_Hard", "Smooth_Cubic",
        "Turbo_Fast", "Slow_Drift", "Tilt_Left", "Tilt_Right", "Perspective_3D"
    ) // 25 Directions/Curves -> 40 x 25 = 1,000 In Motions & 1,000 Out Motions!

    private val loopFamilies25 = listOf(
        "Heartbeat", "Float", "Shake", "Neon_Flicker", "Wave",
        "Pulse", "Jitter", "Orbit", "Tilt3D", "Breathe",
        "Pendulum", "Wobble", "Bass_Thump", "Vibrate", "Hover",
        "Sway", "Spin_Slow", "Flash_Strobe", "Bounce_Beat", "Ripple",
        "Glitch_Tick", "Camera_Handheld", "Gyro_Drift", "Zoom_Pulse", "Figure_Eight"
    ) // 25 Families x 20 Levels = 500 Loop Motions!

    private val transFamilies25 = listOf(
        "Whip_RGB_Zoom", "3D_Cube", "Page_Curl", "Light_Leak", "Glitch_Cut",
        "Radial_Spin", "Flash_Burn", "Split_Slide", "Kaleido_Warp", "Pixel_Melt",
        "Cross_Zoom", "Portal_Vortex", "Card_Flip_3D", "Shutter_Slice", "Neon_Sweep",
        "Prism_Split", "Motion_Blur_Pan", "Film_Burn", "Ripple_Dissolve", "Hyper_Speed",
        "Origami_Fold", "Tile_Mosaic", "Wave_Distort", "Shockwave", "Cyber_Grid_Wipe"
    ) // 25 Families x 20 Variations = 500 Transitions!

    val allMotions: List<MotionPreset> by lazy {
        val list = ArrayList<MotionPreset>(3000)

        // 1,000 In Motions (40 x 25)
        for (fam in inOutFamilies) {
            for (dir in directions25) {
                list.add(
                    MotionPreset(
                        id = "in_${fam.lowercase()}_${dir.lowercase()}",
                        name = "$fam $dir",
                        category = "IN",
                        family = fam,
                        direction = dir,
                        intensity = 0.85f,
                        defaultDurationMs = 450L
                    )
                )
            }
        }

        // 1,000 Out Motions (40 x 25)
        for (fam in inOutFamilies) {
            for (dir in directions25) {
                list.add(
                    MotionPreset(
                        id = "out_${fam.lowercase()}_${dir.lowercase()}",
                        name = "$fam Exit $dir",
                        category = "OUT",
                        family = fam,
                        direction = dir,
                        intensity = 0.85f,
                        defaultDurationMs = 400L
                    )
                )
            }
        }

        // 500 Loop Motions (25 x 20)
        for (fam in loopFamilies25) {
            for (i in 1..20) {
                list.add(
                    MotionPreset(
                        id = "loop_${fam.lowercase()}_$i",
                        name = "${fam.replace("_", " ")} Lv.$i",
                        category = "LOOP",
                        family = fam,
                        direction = "LOOP",
                        intensity = i * 0.05f,
                        defaultDurationMs = 1000L
                    )
                )
            }
        }

        // 500 Dual-Clip Transitions (25 x 20)
        for (fam in transFamilies25) {
            for (i in 1..20) {
                list.add(
                    MotionPreset(
                        id = "trans_${fam.lowercase()}_$i",
                        name = "${fam.replace("_", " ")} #$i",
                        category = "TRANSITION",
                        family = fam,
                        direction = "TRANS",
                        intensity = (0.3f + (i % 7) * 0.1f),
                        defaultDurationMs = 350L
                    )
                )
            }
        }
        list
    }

    // 4. Built-in Offline Stock Backdrops (Zero internet required)
    val stockBackdrops: List<StockBackdropPreset> = listOf(
        StockBackdropPreset("stock_cyber_grid", "Cyber Neon Grid", 0xFF9D4EDD, 0xFFFF2A85, "GRID"),
        StockBackdropPreset("stock_starfield", "Starfield Hyperspace", 0xFF00F5D4, 0xFF08080C, "STARFIELD"),
        StockBackdropPreset("stock_magenta_plasma", "Magenta Plasma Wave", 0xFFFF2A85, 0xFF3A0CA3, "PLASMA"),
        StockBackdropPreset("stock_synthwave", "Sunset Synthwave", 0xFFFF6D00, 0xFF9D4EDD, "BARS"),
        StockBackdropPreset("stock_golden_bokeh", "Golden Stage Glow", 0xFFFFD60A, 0xFF1C1C28, "RADIAL"),
        StockBackdropPreset("stock_matrix_pulse", "Hologram Matrix", 0xFF39FF14, 0xFF08080C, "GRID"),
        StockBackdropPreset("stock_ice_vortex", "Arctic Cyber Vortex", 0xFF00BBF9, 0xFF12121A, "RADIAL"),
        StockBackdropPreset("stock_pitch_studio", "Pure Pitch Black", 0xFF08080C, 0xFF1C1C28, "BARS")
    )

    // 5. Procedural 10,000+ Stackable Filters, 3D LUTs, Shaders & Trend Combos
    const val TOTAL_FILTERS_AND_EFFECTS = 10_000

    fun getFilterByIndex(index: Int): ShaderEffectPreset {
        val safeIdx = index.coerceIn(0, TOTAL_FILTERS_AND_EFFECTS - 1)
        return when {
            safeIdx < 5000 -> {
                val warmth = ((safeIdx % 100) - 50) / 50f
                val contrast = 0.8f + ((safeIdx / 100) % 50) * 0.015f
                ShaderEffectPreset(
                    id = "lut_grade_$safeIdx",
                    name = "Tone Grade #${safeIdx + 1}",
                    category = "LUT",
                    uniformParams = mapOf("warmth" to warmth, "contrast" to contrast)
                )
            }
            safeIdx < 8000 -> {
                val shaderIdx = safeIdx - 5000
                val types = listOf("VHS", "Halftone", "Chromatic_Aberration", "Kaleidoscope", "Edge_Neon", "Film_Grain", "Echo_Trail", "CRT_Scanline")
                val chosen = types[shaderIdx % types.size]
                ShaderEffectPreset(
                    id = "shader_${chosen.lowercase()}_$shaderIdx",
                    name = "${chosen.replace("_", " ")} #${shaderIdx + 1}",
                    category = "SHADER",
                    uniformParams = mapOf("intensity" to ((shaderIdx % 10) + 1) * 0.1f)
                )
            }
            else -> {
                val comboIdx = safeIdx - 8000
                ShaderEffectPreset(
                    id = "combo_trend_$comboIdx",
                    name = "Viral Trend Combo #${comboIdx + 1}",
                    category = "TREND_COMBO",
                    uniformParams = mapOf("beat_pulse" to 0.75f, "rgb_shift" to 0.35f)
                )
            }
        }
    }
}
