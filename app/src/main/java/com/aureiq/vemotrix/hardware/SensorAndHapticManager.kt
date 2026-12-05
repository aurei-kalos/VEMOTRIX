package com.aureiq.vemotrix.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

data class GyroMotionSample(
    val timestampMs: Long,
    val rotX: Float,
    val rotY: Float,
    val rotZ: Float
)

class SensorAndHapticManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var isRecordingGyro = false
    private var recordingStartMs = 0L
    private val recordedSamples = mutableListOf<GyroMotionSample>()
    private var onLiveTiltUpdate: ((Float, Float) -> Unit)? = null

    /**
     * Triggers a crisp 12ms micro-vibration whenever the timeline playhead hits a beat or cut.
     */
    fun triggerBeatTick() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(12L)
        }
    }

    /**
     * Starts recording real-time phone tilt movements for organic handheld camera shake.
     */
    fun startGyroRecording(onTilt: (offsetX: Float, offsetY: Float) -> Unit) {
        recordedSamples.clear()
        recordingStartMs = System.currentTimeMillis()
        onLiveTiltUpdate = onTilt
        isRecordingGyro = true
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    /**
     * Stops gyroscope recording and returns the captured motion keyframes.
     */
    fun stopGyroRecording(): List<GyroMotionSample> {
        isRecordingGyro = false
        onLiveTiltUpdate = null
        sensorManager.unregisterListener(this)
        return recordedSamples.toList()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isRecordingGyro || event?.sensor?.type != Sensor.TYPE_GYROSCOPE) return

        val elapsed = System.currentTimeMillis() - recordingStartMs
        val rx = event.values[0]
        val ry = event.values[1]
        val rz = event.values[2]

        recordedSamples.add(GyroMotionSample(elapsed, rx, ry, rz))
        onLiveTiltUpdate?.invoke(ry * 0.05f, rx * 0.05f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
