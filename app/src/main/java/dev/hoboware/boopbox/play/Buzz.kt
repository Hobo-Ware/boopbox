package dev.hoboware.boopbox.play

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build

class Buzz(context: Context, private val prefs: Prefs) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    val available get() = vibrator?.hasVibrator() == true

    fun pulse(ms: Long) {
        if (!prefs.vibration) return
        vibrator?.vibrate(VibrationEffect.createOneShot(ms.coerceIn(8, 400), VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun pattern(timings: LongArray, repeatFrom: Int = -1) {
        if (!prefs.vibration) return
        vibrator?.vibrate(VibrationEffect.createWaveform(timings, repeatFrom))
    }

    fun stop() {
        vibrator?.cancel()
    }
}
