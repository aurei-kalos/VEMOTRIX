package com.aureiq.vemotrix.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VmxProject(
    @SerialName("vmx_version") val vmxVersion: String = "2.0.0",
    @SerialName("project_id") val projectId: String,
    val title: String,
    @SerialName("is_official_template") val isOfficialTemplate: Boolean = false,
    @SerialName("aspect_ratio") val aspectRatio: String = "9:16",
    val fps: Int = 60,
    @SerialName("duration_ms") val durationMs: Long = 10000L,
    @SerialName("last_modified_ms") val lastModifiedMs: Long = 0L,
    val audio: VmxAudioConfig = VmxAudioConfig(),
    @SerialName("main_track_clips") val mainTrackClips: List<VmxMediaClip> = emptyList(),
    @SerialName("pip_layers") val pipLayers: List<VmxMediaClip> = emptyList(),
    @SerialName("text_layers") val textLayers: List<VmxTextLayer> = emptyList(),
    @SerialName("tts_tracks") val ttsTracks: List<VmxTtsLayer> = emptyList(),
    @SerialName("doodle_layers") val doodleLayers: List<VmxDoodleLayer> = emptyList(),
    @SerialName("bone_rigs") val boneRigs: List<VmxBoneRigLayer> = emptyList()
)

@Serializable
data class VmxAudioConfig(
    @SerialName("bundled_file") val bundledFile: String? = null,
    @SerialName("custom_audio_uri") val customAudioUri: String? = null,
    @SerialName("custom_audio_name") val customAudioName: String? = null,
    @SerialName("sync_motions_to_custom_song") val syncMotionsToCustomSong: Boolean = false,
    val bpm: Int = 128,
    val volume: Float = 1.0f,
    @SerialName("allow_user_mute") val allowUserMute: Boolean = true,
    @SerialName("preserve_motion_on_mute") val preserveMotionOnMute: Boolean = true,
    @SerialName("ghost_beat_flash_on_mute") val ghostBeatFlashOnMute: Boolean = true,
    @SerialName("beat_markers_ms") val beatMarkersMs: List<Long> = emptyList()
)

@Serializable
data class VmxKeyframe(
    @SerialName("time_ms") val timeMs: Long,
    @SerialName("pos_x") val posX: Float = 0.5f,
    @SerialName("pos_y") val posY: Float = 0.5f,
    @SerialName("pos_z") val posZ: Float = 0f,
    val scale: Float = 1.0f,
    @SerialName("rotation_x") val rotationX: Float = 0f,
    @SerialName("rotation_y") val rotationY: Float = 0f,
    @SerialName("rotation_z") val rotationZ: Float = 0f,
    val opacity: Float = 1.0f,
    val easing: String = "EASE_IN_OUT" // LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT, BOUNCE, ELASTIC
)

@Serializable
data class VmxColorAdjust(
    val brightness: Float = 0f,    // -0.5f to +0.5f
    val contrast: Float = 1.0f,    // 0.5f to 1.8f
    val saturation: Float = 1.0f,  // 0f to 2.0f
    val warmth: Float = 0f         // -0.5f to +0.5f
)

@Serializable
data class VmxMediaClip(
    @SerialName("clip_id") val clipId: String,
    @SerialName("media_uri") val mediaUri: String = "",
    @SerialName("stock_backdrop_id") val stockBackdropId: String? = null,
    @SerialName("is_photo") val isPhoto: Boolean = false,
    @SerialName("start_ms") val startMs: Long,
    @SerialName("end_ms") val endMs: Long,
    @SerialName("pos_x") val posX: Float = 0.5f,
    @SerialName("pos_y") val posY: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    @SerialName("rotation_x") val rotationX: Float = 0f,
    @SerialName("rotation_y") val rotationY: Float = 0f,
    @SerialName("playback_speed") val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val opacity: Float = 1.0f,
    @SerialName("border_width") val borderWidth: Float = 0f,
    @SerialName("border_color_hex") val borderColorHex: Long = 0xFF9D4EDD,
    @SerialName("blend_mode") val blendMode: String = "NORMAL",
    @SerialName("ai_cutout_enabled") val aiCutoutEnabled: Boolean = false,
    @SerialName("echo_trail_enabled") val echoTrailEnabled: Boolean = false,
    @SerialName("mask_type") val maskType: String = "NONE", // NONE, CIRCLE, SPLIT, HEART, ROUNDED, CHROMA_KEY
    @SerialName("color_adjust") val colorAdjust: VmxColorAdjust = VmxColorAdjust(),
    val keyframes: List<VmxKeyframe> = emptyList(),
    @SerialName("speed_ramp") val speedRamp: VmxSpeedRamp? = null,
    @SerialName("motion_in") val motionIn: VmxMotionTrigger? = null,
    @SerialName("motion_loop") val motionLoop: VmxMotionLoop? = null,
    @SerialName("motion_out") val motionOut: VmxMotionTrigger? = null,
    @SerialName("transition_next") val transitionNext: VmxTransition? = null,
    @SerialName("filter_stack") val filterStack: List<VmxFilterItem> = emptyList()
)

@Serializable
data class VmxTextLayer(
    @SerialName("text_id") val textId: String,
    val content: String,
    @SerialName("start_ms") val startMs: Long,
    @SerialName("end_ms") val endMs: Long,
    @SerialName("pos_x") val posX: Float = 0.5f,
    @SerialName("pos_y") val posY: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    @SerialName("font_size_sp") val fontSizeSp: Float = 26f,
    @SerialName("color_hex") val colorHex: Long = 0xFFF8F9FA,
    @SerialName("color_swatch_index") val colorSwatchIndex: Int = 0,
    @SerialName("stroke_color_hex") val strokeColorHex: Long = 0xFF9D4EDD,
    @SerialName("stroke_width") val strokeWidth: Float = 2f,
    @SerialName("bg_box_color_hex") val bgBoxColorHex: Long = 0x00000000,
    @SerialName("neon_glow") val neonGlow: Boolean = true,
    @SerialName("font_id") val fontId: String = "font_cyber_bold",
    @SerialName("font_name") val fontName: String = "CyberSpace Pro",
    @SerialName("animation_id") val animationId: String = "in_pop_center",
    @SerialName("voice_reactive") val voiceReactive: Boolean = false
)

@Serializable
data class VmxDoodlePoint(
    val x: Float,
    val y: Float
)

@Serializable
data class VmxDoodleLayer(
    @SerialName("doodle_id") val doodleId: String,
    @SerialName("brush_style") val brushStyle: String = "NEON_PLASMA", // NEON_PLASMA, SPARKLE, SOLID, CALLIGRAPHY
    @SerialName("color_hex") val colorHex: Long = 0xFFFF2A85,
    @SerialName("stroke_width") val strokeWidth: Float = 8f,
    @SerialName("start_ms") val startMs: Long = 0L,
    @SerialName("end_ms") val endMs: Long = 10000L,
    @SerialName("draw_on_animate") val drawOnAnimate: Boolean = true,
    val points: List<VmxDoodlePoint> = emptyList()
)

@Serializable
data class VmxBoneRigLayer(
    @SerialName("rig_id") val rigId: String,
    val name: String = "Cyber Rig",
    @SerialName("preset_cycle") val presetCycle: String = "DANCE_BOUNCE", // IDLE_BREATHE, WAVE_HELLO, WALK_CYCLE, DANCE_BOUNCE, HEAD_NOD, KICK_FLIP
    @SerialName("root_x") val rootX: Float = 0.5f,
    @SerialName("root_y") val rootY: Float = 0.55f,
    val scale: Float = 1.0f,
    @SerialName("head_angle") val headAngle: Float = 0f,
    @SerialName("left_arm_angle") val leftArmAngle: Float = -35f,
    @SerialName("left_forearm_angle") val leftForearmAngle: Float = -20f,
    @SerialName("right_arm_angle") val rightArmAngle: Float = 35f,
    @SerialName("right_forearm_angle") val rightForearmAngle: Float = 20f,
    @SerialName("left_leg_angle") val leftLegAngle: Float = -12f,
    @SerialName("right_leg_angle") val rightLegAngle: Float = 12f,
    @SerialName("neon_color_hex") val neonColorHex: Long = 0xFF00F5D4,
    @SerialName("start_ms") val startMs: Long = 0L,
    @SerialName("end_ms") val endMs: Long = 10000L
)

@Serializable
data class VmxTtsLayer(
    @SerialName("tts_id") val ttsId: String,
    val script: String,
    @SerialName("start_ms") val startMs: Long,
    @SerialName("voice_effect") val voiceEffect: String = "NATURAL",
    val pitch: Float = 1.0f,
    val speed: Float = 1.0f
)

@Serializable
data class VmxSpeedRamp(
    val preset: String,
    val curve: List<List<Float>>
)

@Serializable
data class VmxMotionTrigger(
    @SerialName("preset_id") val presetId: String,
    @SerialName("duration_ms") val durationMs: Long,
    val easing: String
)

@Serializable
data class VmxMotionLoop(
    @SerialName("preset_id") val presetId: String,
    val intensity: Float,
    @SerialName("sync_to_beats") val syncToBeats: Boolean
)

@Serializable
data class VmxTransition(
    @SerialName("preset_id") val presetId: String,
    @SerialName("duration_ms") val durationMs: Long
)

@Serializable
data class VmxFilterItem(
    val type: String, // LUT, SHADER, TREND_COMBO
    @SerialName("preset_id") val presetId: String,
    val intensity: Float
)
