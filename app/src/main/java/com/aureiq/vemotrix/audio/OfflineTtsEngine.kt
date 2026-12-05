package com.aureiq.vemotrix.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale
import java.util.UUID

data class TtsVoicePreset(
    val id: String,
    val label: String,
    val pitch: Float,
    val speed: Float
)

class OfflineTtsEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false

    val presets = listOf(
        TtsVoicePreset("NATURAL", "Natural Studio", 1.0f, 1.0f),
        TtsVoicePreset("DEEP_TRAILER", "Deep Movie Trailer", 0.65f, 0.88f),
        TtsVoicePreset("ANIME_HYPE", "Anime High-Pitch", 1.45f, 1.15f),
        TtsVoicePreset("FAST_TIKTOK", "Fast Storytime", 1.08f, 1.25f),
        TtsVoicePreset("CYBER_BOT", "Cyberpunk AI", 0.80f, 0.95f)
    )

    private val ttsOutputDir = File(context.filesDir, "vemotrix_tts_audio").apply { mkdirs() }

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                isReady = true
            }
        }
    }

    /**
     * Speaks a quick live preview of the script offline.
     */
    fun previewSpeech(script: String, pitch: Float = 1.0f, speed: Float = 1.0f) {
        if (!isReady || script.isBlank()) return
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
        tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
        tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, "preview_${UUID.randomUUID()}")
    }

    /**
     * Renders the typed script directly into an offline .wav file for the timeline.
     */
    fun synthesizeToWavFile(
        script: String,
        pitch: Float = 1.0f,
        speed: Float = 1.0f,
        onComplete: (File?) -> Unit
    ) {
        if (!isReady || script.isBlank()) {
            onComplete(null)
            return
        }

        val utteranceId = "tts_${UUID.randomUUID().toString().take(8)}"
        val outputFile = File(ttsOutputDir, "$utteranceId.wav")

        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
        tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}

            override fun onDone(id: String?) {
                if (id == utteranceId && outputFile.exists()) {
                    onComplete(outputFile)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                onComplete(null)
            }
        })

        val params = Bundle()
        val result = tts?.synthesizeToFile(script, params, outputFile, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            onComplete(null)
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        isReady = false
    }
}
