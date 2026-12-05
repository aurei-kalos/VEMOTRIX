package com.aureiq.vemotrix.registry

import androidx.compose.ui.graphics.Color

data class MotionPreset(
    val id: String,
    val name: String,
    val category: String, // IN, OUT, LOOP, TRANSITION
    val family: String,
    val intensity: Float,
    val defaultDurationMs: Long
)

data class ShaderEffectPreset(
    val id: String,
    val name: String,
    val category: String, // LUT, SHADER, TREND_COMBO
    val uniformParams: Map<String, Float>
)

object ProceduralAssetRegistry {

    // 1. Procedural 103,680 Color Swatch Generator (O(1) memory lookup, zero APK bloat)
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

    // 2. Procedural 500+ Motion & Transition Library (usable on Main Clips, PiP, Cutouts & Text)
    private val inFamilies = listOf("Spin", "Slice", "Whip", "Zoom", "Drop", "Glitch", "Blur", "Flip", "Swing", "Pop")
    private val directions = listOf("Left", "Right", "Up", "Down", "Center", "Diag_TL", "Diag_BR", "360", "180", "Micro")
    private val loopFamilies = listOf("Heartbeat", "Float", "Shake", "Neon_Flicker", "Wave", "Pulse", "Jitter", "Orbit", "Tilt", "Breathe")
    private val transFamilies = listOf("Whip_RGB_Zoom", "3D_Cube", "Page_Curl", "Light_Leak", "Glitch_Cut", "Radial_Spin", "Flash_Burn", "Split_Slide", "Kaleido_Warp", "Pixel_Melt")

    val allMotions: List<MotionPreset> by lazy {
        val list = mutableListOf<MotionPreset>()

        // 100 In Motions
        for (fam in inFamilies) {
            for (dir in directions) {
                list.add(
                    MotionPreset(
                        id = "in_${fam.lowercase()}_${dir.lowercase()}",
                        name = "$fam $dir",
                        category = "IN",
                        family = fam,
                        intensity = 0.8f,
                        defaultDurationMs = 400L
                    )
                )
            }
        }

        // 100 Out Motions
        for (fam in inFamilies) {
            for (dir in directions) {
                list.add(
                    MotionPreset(
                        id = "out_${fam.lowercase()}_${dir.lowercase()}",
                        name = "$fam Exit $dir",
                        category = "OUT",
                        family = fam,
                        intensity = 0.8f,
                        defaultDurationMs = 350L
                    )
                )
            }
        }

        // 100 Loop Motions
        for (fam in loopFamilies) {
            for (i in 1..10) {
                list.add(
                    MotionPreset(
                        id = "loop_${fam.lowercase()}_$i",
                        name = "$fam Lv.$i",
                        category = "LOOP",
                        family = fam,
                        intensity = i * 0.1f,
                        defaultDurationMs = 1000L
                    )
                )
            }
        }

        // 200 Dual-Clip Transitions
        for (fam in transFamilies) {
            for (i in 1..20) {
                list.add(
                    MotionPreset(
                        id = "trans_${fam.lowercase()}_$i",
                        name = "${fam.replace("_", " ")} #$i",
                        category = "TRANSITION",
                        family = fam,
                        intensity = (0.3f + (i % 7) * 0.1f),
                        defaultDurationMs = 350L
                    )
                )
            }
        }
        list
    }

    // 3. Procedural 10,000+ Stackable Filters, 3D LUTs, Shaders & Trend Combos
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
