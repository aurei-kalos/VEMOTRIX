package com.aureiq.vemotrix.engine

import kotlin.math.abs
import kotlin.math.exp

data class GhostFrameState(
    val activeMainClip: VmxMediaClip?,
    val activePipLayers: List<VmxMediaClip>,
    val activeTextLayers: List<VmxTextLayer>,
    val beatPulseIntensity: Float, // 0.0f to 1.0f for GPU shader & UI border pulse
    val isExactBeatFrame: Boolean,   // True within +/- 16ms (1 frame at 60fps) for haptic tick
    val showGhostSyncOverlay: Boolean
)

object GhostBeatEngine {

    /**
     * Evaluates the exact visual state at [currentPositionMs].
     * Works identically whether audio is unmuted, muted, or deleted.
     */
    fun evaluateAtTimestamp(
        project: VmxProject,
        currentPositionMs: Long,
        isAudioMutedOrRemoved: Boolean
    ): GhostFrameState {
        // 1. Find active main video/photo clip independent of audio track
        val activeMain = project.mainTrackClips.firstOrNull { clip ->
            currentPositionMs in clip.startMs until clip.endMs
        }

        // 2. Find all active PiP overlay layers at this millisecond
        val activePips = project.pipLayers.filter { pip ->
            currentPositionMs in pip.startMs until pip.endMs
        }

        // 3. Find all active text layers at this millisecond
        val activeTexts = project.textLayers.filter { text ->
            currentPositionMs in text.startMs until text.endMs
        }

        // 4. Calculate distance to the nearest preceding beat marker
        val lastBeatMs = project.audio.beatMarkersMs
            .lastOrNull { it <= currentPositionMs }

        val timeSinceBeat = if (lastBeatMs != null) {
            (currentPositionMs - lastBeatMs).coerceAtLeast(0L)
        } else {
            Long.MAX_VALUE
        }

        // Exponential decay curve for crisp beat impulse (decays over ~220ms)
        val pulseIntensity = if (timeSinceBeat < 300L) {
            exp(-timeSinceBeat / 75.0).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        // 1-frame sync marker check (16ms window for 60fps alignment & tactile haptics)
        val isExactBeat = project.audio.beatMarkersMs.any { beatMs ->
            abs(currentPositionMs - beatMs) <= 16L
        }

        val showGhostOverlay = isAudioMutedOrRemoved && project.audio.ghostBeatFlashOnMute

        return GhostFrameState(
            activeMainClip = activeMain,
            activePipLayers = activePips,
            activeTextLayers = activeTexts,
            beatPulseIntensity = pulseIntensity,
            isExactBeatFrame = isExactBeat,
            showGhostSyncOverlay = showGhostOverlay
        )
    }
}
