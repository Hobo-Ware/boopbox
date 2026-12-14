package dev.hoboware.boopbox.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.random.Random

enum class Outcome { GOOD, OKAY, ROUGH }

internal class Pace(val goodToClimb: Int, val roughToDrop: Int)

internal val newPace = Pace(goodToClimb = 2, roughToDrop = 2)
internal val quickPace = Pace(goodToClimb = 1, roughToDrop = 1)
internal val neverDown = Pace(goodToClimb = 1, roughToDrop = Int.MAX_VALUE)
internal val ladderPace = Pace(goodToClimb = Ladder.UP_AFTER, roughToDrop = Ladder.DOWN_AFTER)

enum class Climb(val key: String, val classicTop: Int, val toddlerTop: Int, val top: Int, internal val classicPace: Pace) {
    SHAPES("shapes", classicTop = 5, toddlerTop = 6, top = 8, classicPace = quickPace),
    PUZZLE("puzzle", classicTop = 5, toddlerTop = 6, top = 8, classicPace = quickPace),
    SORT("sort", classicTop = 5, toddlerTop = 7, top = 10, classicPace = ladderPace),
    FISHING("fishing_toddler", classicTop = 4, toddlerTop = 7, top = 10, classicPace = neverDown),
    COUNT("count_climb", classicTop = 1, toddlerTop = 3, top = 8, classicPace = newPace),
    ANIMALS("animals_climb", classicTop = 1, toddlerTop = 5, top = 7, classicPace = newPace),
    PEEKABOO("peekaboo_climb", classicTop = 1, toddlerTop = 4, top = 5, classicPace = newPace),
    PHONE("phone_climb", classicTop = 1, toddlerTop = 3, top = 7, classicPace = newPace),
    TYPE("type_climb", classicTop = 1, toddlerTop = 2, top = 7, classicPace = newPace),
    FEELINGS("feelings_climb", classicTop = 1, toddlerTop = 3, top = 5, classicPace = newPace),
    MUSIC("music_climb", classicTop = 1, toddlerTop = 3, top = 7, classicPace = newPace),
    SWITCHES("switches_climb", classicTop = 1, toddlerTop = 3, top = 6, classicPace = newPace),
    ;

    fun start(age: Age) = if (age == Age.TODDLER) 1 else toddlerTop + 1

    fun last(age: Age) = if (age == Age.TODDLER) toddlerTop else top

    internal fun paceAt(level: Int) = if (level <= classicTop) classicPace else newPace
}

internal data class Rung(val level: Int, val good: Int = 0, val rough: Int = 0)

internal fun Rung.after(outcome: Outcome, climb: Climb, last: Int): Rung {
    val pace = climb.paceAt(level)
    return when (outcome) {
        Outcome.OKAY -> this
        Outcome.GOOD -> when {
            level < last && good + 1 >= pace.goodToClimb -> Rung(level + 1)
            else -> copy(good = good + 1, rough = 0)
        }
        Outcome.ROUGH -> when {
            level > 1 && rough + 1 >= pace.roughToDrop -> Rung(level - 1)
            else -> copy(good = 0, rough = (rough + 1).coerceAtMost(pace.roughToDrop))
        }
    }
}

private const val MIXED_AT_TOP = 3

internal fun nextLevel(rung: Rung, last: Int, played: Int, rng: Random): Int {
    if (rung.level < last || played < last && rung.good == 0) return rung.level
    val hardest = (last - MIXED_AT_TOP + 1).coerceAtLeast(1)..last
    return hardest.filter { it != played }.random(rng)
}

class Climber internal constructor(private val climb: Climb, age: Age, start: Rung, private val save: (Rung) -> Unit) {
    private val last = climb.last(age)
    private var rung = start.copy(level = start.level.coerceIn(1, last))
    var level by mutableIntStateOf(rung.level)
        private set

    fun finish(outcome: Outcome) {
        rung = rung.after(outcome, climb, last)
        save(rung)
        level = nextLevel(rung, last, played = level, rng = Random)
    }
}

@Composable
fun rememberClimber(climb: Climb): Climber {
    val prefs = LocalToys.current.prefs
    val age = prefs.age
    return remember(climb, age) {
        val start = Rung(level = prefs.level(climb.key, age) ?: climb.start(age), good = prefs.goodRounds(climb.key, age))
        Climber(climb, age, start) { prefs.updateClimb(climb.key, age, level = it.level, goodRounds = it.good) }
    }
}
