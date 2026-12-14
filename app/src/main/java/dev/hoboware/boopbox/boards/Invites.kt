package dev.hoboware.boopbox.boards

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.LocalToys
import kotlinx.coroutines.delay

object PlayClock {
    @Volatile var lastTouchAt = 0L
}

private const val PLAYING_WINDOW_MS = 8_000L

internal fun childIsPlaying(now: Long, lastTouchAt: Long) = now - lastTouchAt < PLAYING_WINDOW_MS

internal data class InviteTiming(val firstMs: Long, val gapMs: Long, val ignoredMs: Long)

internal fun inviteTiming(age: Age) = when (age) {
    Age.TODDLER -> InviteTiming(firstMs = 12_000L, gapMs = 10_000L, ignoredMs = 25_000L)
    Age.PRESCHOOL, Age.SCHOOL -> InviteTiming(firstMs = 2_000L, gapMs = 3_000L, ignoredMs = 40_000L)
}

private const val CHECK_MS = 250L

class Invite internal constructor() {
    var open by mutableStateOf(false)
        private set
    private var movedAt = 0L

    internal fun begin() {
        moved()
        open = true
    }

    fun moved() {
        movedAt = SystemClock.elapsedRealtime()
    }

    fun close() {
        open = false
    }

    internal fun ignoredFor(now: Long) = now - movedAt
}

@Composable
internal fun rememberInvite(enabled: Boolean, ready: () -> Boolean = { true }, begin: () -> Unit): Invite {
    val age = LocalToys.current.prefs.age
    val invite = remember { Invite() }
    val currentReady by rememberUpdatedState(ready)
    val currentBegin by rememberUpdatedState(begin)
    LaunchedEffect(enabled, age) {
        invite.close()
        if (!enabled) return@LaunchedEffect
        val timing = inviteTiming(age)
        delay(timing.firstMs)
        while (true) {
            while (!currentReady() || !childIsPlaying(SystemClock.elapsedRealtime(), PlayClock.lastTouchAt)) delay(CHECK_MS)
            currentBegin()
            invite.begin()
            while (invite.open && invite.ignoredFor(SystemClock.elapsedRealtime()) < timing.ignoredMs) delay(CHECK_MS)
            invite.close()
            delay(timing.gapMs)
        }
    }
    return invite
}
