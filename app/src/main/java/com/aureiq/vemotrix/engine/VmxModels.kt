package com.aureiq.vemotrix.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VmxProject(
    @SerialName("vmx_version") val vmxVersion: String = "1.0.0",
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
    @SerialName("tts_tracks") val ttsTracks: List<VmxTtsLayer> = emptyList()
)

@Serializable
data class VmxAudioConfig(
    @SerialName("bundled_file") val bundledFile: String? = null,
    val bpm: Int = 128,
    @SerialName("allow_user_mute") val allowUserMute: Boolean = true,
    @SerialName("preserve_motion_on_mute") val preserveMotionOnMute: Boolean = true,
    @SerialName("ghost_beat_flash_on_mute") val ghostBeatFlashOnMute: Boolean = true,
    @SerialName("beat_markers_ms") val beatMarkersMs: List<Long> = emptyList()
)

@Serializable
data class VmxMediaClip(
    @SerialName("clip_id") val clipId: String,
    @SerialName("media_uri") val mediaUri: String = "",
    @SerialName("is_photo") val isPhoto: Boolean = false,
    @SerialName("start_ms") val startMs: Long,
    @SerialName("end_ms") val endMs: Long,
    @SerialName("pos_x") val posX: Float = 0.5f,
    @SerialName("pos_y") val posY: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val opacity: Float = 1.0f,
    @SerialName("blend_mode") val blendMode: String = "NORMAL",
    @SerialName("ai_cutout_enabled") val aiCutoutEnabled: Boolean = false,
    @SerialName("echo_trail_enabled") val echoTrailEnabled: Boolean = false,
    @SerialName("mask_type") val maskType: String = "NONE", // NONE, CIRCLE, SPLIT, HEART, CHROMA_KEY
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
    @SerialName("color_swatch_index") val colorSwatchIndex: Int = 0,
    @SerialName("font_name") val fontName: String = "DefaultBold",
    @SerialName("animation_id") val animationId: String = "in_pop_center",
    @SerialName("voice_reactive") val voiceReactive: Boolean = false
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
