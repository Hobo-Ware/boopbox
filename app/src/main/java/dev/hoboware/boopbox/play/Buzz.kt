package dev.hoboware.boopbox.play

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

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

    fun play(feel: Feel) = pattern(feel.timings)

    fun count(n: Int) = pattern(LongArray(n * 2) { if (it % 2 == 0) (if (it == 0) 0L else 140L) else 45L })

    fun stop() {
        vibrator?.cancel()
    }
}

enum class Feel(vararg val timings: Long) {
    TAP(0, 28),
    SOFT(0, 16),
    POP(0, 22, 50, 22),
    THUMP(0, 70),
    CLICK_ON(0, 18, 40, 40),
    CLICK_OFF(0, 40),
    SLIDE(0, 14, 30, 14, 30, 14),
    RING(0, 90, 90, 90, 260, 90, 90, 90),
    SETTLE(0, 40, 90, 20),
    WIPE(0, 20, 20, 20, 20, 20, 20, 60),
    HAPPY(0, 30, 70, 30, 70, 30),
    SAD(0, 260),
    GRUMPY(0, 18, 12, 18, 12, 18, 12, 18, 12, 18, 12, 18),
    SURPRISED(0, 60),
    SLEEPY(0, 120, 300, 80, 400, 40),
    SILLY(0, 20, 40, 60, 30, 15, 60, 40, 40, 20),
    COW(0, 320),
    SHEEP(0, 25, 20, 25, 20, 25, 20, 25, 20, 25),
    DOG(0, 45, 90, 45),
    CAT(0, 15, 30, 15, 30, 15, 30, 15, 30, 15, 30, 15),
    DUCK(0, 30, 50, 30, 50, 30),
    PIG(0, 40, 30, 40, 30, 60),
    HORSE(0, 35, 110, 35, 220, 35, 110, 35),
    OWL(0, 120, 200, 120),
    FROG(0, 25, 140, 70),
    CHICK(0, 14, 50, 14, 50, 14, 50, 14),
    LION(0, 30, 10, 60, 10, 90, 10, 160),
    BEE(0, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12),
    ;

    companion object {
        fun animal(id: String) = entries.firstOrNull { it.name == id.uppercase() } ?: TAP
    }
}
