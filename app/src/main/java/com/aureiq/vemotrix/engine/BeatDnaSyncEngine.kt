package com.aureiq.vemotrix.engine

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlin.math.*

data class EvaluatedTransform(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val alpha: Float = 1f
)

object BeatDnaSyncEngine {

    /**
     * Evaluates real-time 2D & 3D transforms for any clip or text layer at `playbackMs`,
     * combining Keyframes + In Motion + Loop Motion + Out Motion.
     */
    fun evaluateClipTransform(
        clip: VmxMediaClip,
        playbackMs: Long,
        beatPulseIntensity: Float
    ): EvaluatedTransform {
        val clipDuration = maxOf(1L, clip.endMs - clip.startMs)
        val localMs = (playbackMs - clip.startMs).coerceIn(0L, clipDuration)

        // 1. Base transform (or interpolated 3D/2D Keyframes if present)
        var tx = (clip.posX - 0.5f) * 300f
        var ty = (clip.posY - 0.5f) * 500f
        var sx = clip.scale
        var sy = clip.scale
        var rx = clip.rotationX
        var ry = clip.rotationY
        var rz = clip.rotation
        var alpha = clip.opacity

        if (clip.keyframes.isNotEmpty()) {
            val sorted = clip.keyframes.sortedBy { it.timeMs }
            val prev = sorted.lastOrNull { it.timeMs <= localMs } ?: sorted.first()
            val next = sorted.firstOrNull { it.timeMs > localMs } ?: sorted.last()
            val span = maxOf(1L, next.timeMs - prev.timeMs)
            val rawT = ((localMs - prev.timeMs).toFloat() / span).coerceIn(0f, 1f)
            val t = applyEasing(rawT, next.easing)

            tx = ((lerp(prev.posX, next.posX, t)) - 0.5f) * 300f
            ty = ((lerp(prev.posY, next.posY, t)) - 0.5f) * 500f
            val kScale = lerp(prev.scale, next.scale, t)
            sx = kScale
            sy = kScale
            rx = lerp(prev.rotationX, next.rotationX, t)
            ry = lerp(prev.rotationY, next.rotationY, t)
            rz = lerp(prev.rotationZ, next.rotationZ, t)
            alpha = lerp(prev.opacity, next.opacity, t)
        }

        // 2. Apply Active "In Motion" (1,000+ presets)
        clip.motionIn?.let { motionIn ->
            val dur = maxOf(1L, motionIn.durationMs)
            if (localMs < dur) {
                val p = (localMs.toFloat() / dur).coerceIn(0f, 1f)
                val eased = 1f - (1f - p).pow(3) // Smooth cubic out
                val inv = 1f - eased
                val id = motionIn.presetId.lowercase()

                when {
                    id.contains("spin") || id.contains("spiral") || id.contains("twirl") -> {
                        val dir = if (id.contains("ccw")) -1f else 1f
                        rz += dir * 360f * inv
                        sx *= (0.4f + 0.6f * eased)
                        sy *= (0.4f + 0.6f * eased)
                    }
                    id.contains("zoom") || id.contains("hyperzoom") || id.contains("expand") -> {
                        val startScale = if (id.contains("far")) 1.8f else 0.15f
                        val cur = lerp(startScale, 1f, eased)
                        sx *= cur
                        sy *= cur
                    }
                    id.contains("whip") || id.contains("slide") || id.contains("slice") || id.contains("surge") -> {
                        if (id.contains("left")) tx -= 360f * inv
                        else if (id.contains("right")) tx += 360f * inv
                        else if (id.contains("up")) ty -= 520f * inv
                        else if (id.contains("down") || id.contains("drop") || id.contains("dive")) ty += 520f * inv
                        else tx -= 320f * inv
                    }
                    id.contains("cardflip") || id.contains("flip") -> {
                        if (id.contains("flipy")) rx += 180f * inv else ry += 180f * inv
                    }
                    id.contains("tilt3d") || id.contains("perspective") || id.contains("orbit") -> {
                        ry += 45f * inv
                        rx += 25f * inv
                        sx *= (0.75f + 0.25f * eased)
                        sy *= (0.75f + 0.25f * eased)
                    }
                    id.contains("bounce") || id.contains("elastic") || id.contains("pop") || id.contains("stomp") -> {
                        val bounce = sin(p * PI.toFloat() * 2.5f) * (1f - p) * 0.35f
                        sx *= (eased + bounce)
                        sy *= (eased + bounce)
                    }
                    id.contains("shake") || id.contains("glitch") || id.contains("shatter") -> {
                        tx += sin(p * 45f) * 28f * inv
                        rz += cos(p * 35f) * 10f * inv
                    }
                    else -> {
                        sx *= (0.6f + 0.4f * eased)
                        sy *= (0.6f + 0.4f * eased)
                        alpha *= eased
                    }
                }
            }
        }

        // 3. Apply Active "Loop Motion" (500+ presets)
        clip.motionLoop?.let { loop ->
            val phase = (playbackMs % 1000L) / 1000f * (2f * PI.toFloat())
            val amp = loop.intensity.coerceIn(0.1f, 1.5f)
            val id = loop.presetId.lowercase()
            when {
                id.contains("heartbeat") || id.contains("pulse") || id.contains("bass") -> {
                    val pulse = 1f + beatPulseIntensity * 0.14f * amp
                    sx *= pulse
                    sy *= pulse
                }
                id.contains("float") || id.contains("hover") || id.contains("breathe") -> {
                    ty += sin(phase) * 18f * amp
                }
                id.contains("shake") || id.contains("vibrate") || id.contains("jitter") -> {
                    tx += sin(phase * 6f) * 10f * amp
                    ty += cos(phase * 5f) * 10f * amp
                }
                id.contains("tilt3d") || id.contains("orbit") || id.contains("pendulum") || id.contains("sway") -> {
                    ry += sin(phase) * 22f * amp
                    rz += cos(phase) * 8f * amp
                }
                id.contains("spin") -> {
                    rz += ((playbackMs % 4000L) / 4000f) * 360f
                }
                else -> {
                    val wave = 1f + sin(phase) * 0.06f * amp
                    sx *= wave
                    sy *= wave
                }
            }
        }

        // 4. Apply Active "Out Motion" (1,000+ presets)
        clip.motionOut?.let { motionOut ->
            val dur = maxOf(1L, motionOut.durationMs)
            val timeRemaining = clipDuration - localMs
            if (timeRemaining < dur) {
                val p = (1f - (timeRemaining.toFloat() / dur)).coerceIn(0f, 1f)
                val eased = p * p
                val id = motionOut.presetId.lowercase()
                when {
                    id.contains("spin") -> rz += 360f * eased
                    id.contains("zoom") -> {
                        sx *= (1f + 0.8f * eased)
                        sy *= (1f + 0.8f * eased)
                        alpha *= (1f - eased)
                    }
                    id.contains("left") -> tx -= 360f * eased
                    id.contains("right") -> tx += 360f * eased
                    id.contains("up") -> ty -= 520f * eased
                    id.contains("down") -> ty += 520f * eased
                    else -> alpha *= (1f - eased)
                }
            }
        }

        return EvaluatedTransform(tx, ty, sx, sy, rx, ry, rz, alpha.coerceIn(0f, 1f))
    }

    /**
     * Scans a user-imported song on-device and automatically re-syncs all template clips
     * and beat markers to the new song's rhythm while keeping the exact template style.
     */
    fun syncProjectToCustomSong(
        context: Context,
        project: VmxProject,
        songUri: Uri,
        songName: String
    ): VmxProject {
        val detectedBeats = detectSongBeatsMs(context, songUri)
        val songDurationMs = detectedBeats.lastOrNull()?.plus(500L) ?: project.durationMs
        val targetDuration = maxOf(4000L, minOf(songDurationMs, 60_000L))

        val clips = project.mainTrackClips
        val syncedClips = if (clips.isEmpty()) {
            emptyList()
        } else {
            // Snap clip cuts directly onto detected beat markers!
            val usableBeats = detectedBeats.filter { it in 400L until (targetDuration - 400L) }
            val step = maxOf(1, usableBeats.size / clips.size)
            var cursor = 0L
            clips.mapIndexed { index, clip ->
                val nextCut = if (index == clips.lastIndex) {
                    targetDuration
                } else {
                    val beatIdx = ((index + 1) * step).coerceAtMost(usableBeats.lastIndex)
                    usableBeats.getOrElse(beatIdx) { cursor + (targetDuration / clips.size) }
                }
                val end = maxOf(cursor + 500L, nextCut)
                val updated = clip.copy(startMs = cursor, endMs = end)
                cursor = end
                updated
            }
        }

        val finalDuration = syncedClips.lastOrNull()?.endMs ?: targetDuration
        val estimatedBpm = if (detectedBeats.size >= 2) {
            val avgGap = (detectedBeats.last() - detectedBeats.first()).toFloat() / (detectedBeats.size - 1)
            (60_000f / maxOf(250f, avgGap)).toInt().coerceIn(70, 180)
        } else 128

        return project.copy(
            durationMs = finalDuration,
            mainTrackClips = syncedClips,
            audio = project.audio.copy(
                customAudioUri = songUri.toString(),
                customAudioName = songName,
                syncMotionsToCustomSong = true,
                bpm = estimatedBpm,
