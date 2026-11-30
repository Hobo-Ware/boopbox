package dev.hoboware.boopbox.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class Ladder(start: Int, val top: Int, private val save: (Int) -> Unit = {}) {
    var level by mutableIntStateOf(start.coerceIn(1, top))
        private set
    private var streak = 0
    private var missedRounds = 0
    private var missedThisRound = false

    fun miss() {
        missedThisRound = true
    }

    fun endRound() {
        if (missedThisRound) wrong() else right()
    }

    fun right() {
        missedThisRound = false
        missedRounds = 0
        streak++
        if (streak >= UP_AFTER && level < top) {
            level++
            streak = 0
            save(level)
        }
    }

    fun wrong() {
        missedThisRound = false
        streak = 0
        missedRounds++
        if (missedRounds >= DOWN_AFTER && level > 1) {
            level--
            missedRounds = 0
            save(level)
        }
    }

    companion object {
        const val UP_AFTER = 3
        const val DOWN_AFTER = 2
    }
}

@Composable
fun rememberLadder(game: String, top: Int, startFor: (Age) -> Int): Ladder {
    val prefs = LocalToys.current.prefs
    val age = prefs.age
    return remember(game, age) {
        Ladder(prefs.level(game, age) ?: startFor(age), top) { prefs.updateLevel(game, age, it) }
    }
}
