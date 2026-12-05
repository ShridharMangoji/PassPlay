package com.example.engine

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class FeedbackEngine(private val context: Context) {
    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private var toneGenerator: ToneGenerator? = null

    private fun getToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            } catch (_: Exception) {
                null
            }
        }
        return toneGenerator
    }

    fun playSuccess(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            runCatching { getToneGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 140) }
        }
        if (vibrationEnabled) vibrate(45L)
    }

    fun playSkip(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            runCatching { getToneGenerator()?.startTone(ToneGenerator.TONE_PROP_NACK, 120) }
        }
        if (vibrationEnabled) vibrate(30L)
    }

    fun playTick(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            runCatching { getToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 70) }
        }
        if (vibrationEnabled) vibrate(20L)
    }

    fun playFanfare(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            runCatching { getToneGenerator()?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260) }
        }
        if (vibrationEnabled) vibrate(85L)
    }

    fun playTap(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) {
            runCatching { getToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 45) }
        }
        if (vibrationEnabled) vibrate(15L)
    }

    private fun vibrate(durationMs: Long) {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
