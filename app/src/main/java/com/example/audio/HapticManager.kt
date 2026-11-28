package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var enabled: Boolean = true

    fun pulseHeartbeat(intensity: Float) {
        if (!enabled) return
        val amp = (35 + intensity * 110).toInt().coerceIn(20, 160)
        vibrate(24L, amp)
    }

    fun pulseLandHeavy() {
        if (!enabled) return
        vibrate(20L, 110)
    }

    fun pulseDeathShock() {
        if (!enabled) return
        vibrate(75L, 255)
    }

    fun pulseShardCollect() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 24L, 65L, 34L),
                        intArrayOf(0, 130, 0, 190),
                        -1
                    )
                )
            } catch (_: Exception) {
            }
        } else {
            vibrate(45L, 160)
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
