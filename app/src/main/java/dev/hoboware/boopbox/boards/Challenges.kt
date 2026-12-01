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
import dev.hoboware.boopbox.play.Ladder
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.play.rememberLadder
import kotlinx.coroutines.delay

class Challenges internal constructor(val ladder: Ladder, private val toys: Toys) {
    var asking by mutableStateOf(false)
        private set

    val level get() = ladder.level

    internal fun begin() {
        asking = true
    }

    fun right(cheer: Boolean = true) {
        if (!asking) return
        ladder.endRound()
        asking = false
        if (cheer) toys.cheer()
    }

    fun wrong() {
        if (!asking) return
        ladder.miss()
        toys.notQuite()
    }

    internal fun drop() {
        asking = false
        Prompt.again = null
    }
}

object PlayClock {
    @Volatile var lastTouchAt = 0L
}

internal fun childIsPlaying(now: Long, lastTouchAt: Long) = now - lastTouchAt < PLAYING_WINDOW_MS

private const val PLAYING_WINDOW_MS = 8_000L

internal fun asksTasks(age: Age) = age != Age.TODDLER

internal class ChallengeTiming(val firstAfterMs: Long = 20_000L, val gapMs: Long = 15_000L, val repeatAfterMs: Long = 12_000L, val giveUpAfterMs: Long = 25_000L)

@Composable
internal fun rememberChallenges(game: String, top: Int, timing: ChallengeTiming = ChallengeTiming(), ask: (level: Int) -> Unit): Challenges {
    val toys = LocalToys.current
    val ladder = rememberLadder(game, top) { 1 }
    val challenges = remember(ladder) { Challenges(ladder, toys) }
    val currentAsk by rememberUpdatedState(ask)
    LaunchedEffect(challenges) {
        if (!asksTasks(toys.prefs.age)) return@LaunchedEffect
        delay(timing.firstAfterMs)
        while (true) {
            while (!childIsPlaying(SystemClock.elapsedRealtime(), PlayClock.lastTouchAt)) delay(500L)
            challenges.begin()
            currentAsk(ladder.level)
            var waited = 0L
            var repeated = false
            while (challenges.asking && waited < timing.giveUpAfterMs) {
                delay(250L)
                waited += 250L
                if (!repeated && waited >= timing.repeatAfterMs && childIsPlaying(SystemClock.elapsedRealtime(), PlayClock.lastTouchAt)) {
                    repeated = true
                    Prompt.again?.invoke()
                }
            }
            if (challenges.asking) challenges.drop()
            delay(timing.gapMs)
        }
    }
    return challenges
}
