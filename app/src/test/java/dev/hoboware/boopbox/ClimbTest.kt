package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.boardsFor
import dev.hoboware.boopbox.boards.climb
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Climber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Rung
import dev.hoboware.boopbox.play.after
import dev.hoboware.boopbox.play.nextLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ClimbTest {
    private fun play(climb: Climb, from: Int, vararg outcomes: Outcome) =
        outcomes.fold(Rung(from)) { rung, outcome -> rung.after(outcome, climb, climb.top) }.level

    @Test
    fun toddlersStartAtTheFirstLevelAndStopBeforePreschool() {
        Climb.entries.forEach {
            assertEquals(1, it.start(Age.TODDLER))
            assertEquals(it.toddlerTop, it.last(Age.TODDLER))
            assertEquals(it.toddlerTop + 1, it.start(Age.PRESCHOOL))
            assertEquals(it.top, it.last(Age.PRESCHOOL))
            assertTrue(it.classicTop < it.toddlerTop && it.toddlerTop < it.top)
        }
    }

    @Test
    fun todaysLevelsKeepTheirPace() {
        listOf(Climb.SHAPES, Climb.PUZZLE, Climb.FISHING).forEach { assertEquals(2, play(it, 1, Outcome.GOOD)) }
        listOf(Climb.SHAPES, Climb.PUZZLE).forEach { assertEquals(2, play(it, 3, Outcome.ROUGH)) }
        assertEquals(3, play(Climb.FISHING, 3, Outcome.ROUGH, Outcome.ROUGH, Outcome.ROUGH))
        assertEquals(1, play(Climb.SORT, 1, Outcome.GOOD, Outcome.GOOD))
        assertEquals(2, play(Climb.SORT, 1, Outcome.GOOD, Outcome.OKAY, Outcome.GOOD, Outcome.GOOD))
        assertEquals(2, play(Climb.SORT, 3, Outcome.ROUGH, Outcome.ROUGH))
    }

    @Test
    fun newLevelsNeedTwoGoodRoundsAndStepBackAfterTwoRoughOnes() {
        Climb.entries.forEach {
            val level = it.classicTop + 1
            assertEquals(level, play(it, level, Outcome.GOOD))
            assertEquals(level + 1, play(it, level, Outcome.GOOD, Outcome.GOOD))
            assertEquals(level, play(it, level, Outcome.GOOD, Outcome.ROUGH, Outcome.GOOD))
            assertEquals(level - 1, play(it, level, Outcome.ROUGH, Outcome.ROUGH))
        }
    }

    @Test
    fun aGoodRoundStillCountsAfterLeavingAndComingBack() {
        var saved = Rung(1)
        fun visit(outcome: Outcome) = Climber(Climb.PEEKABOO, Age.TODDLER, saved) { saved = it }.finish(outcome)
        visit(Outcome.GOOD)
        assertEquals(Rung(1, good = 1), saved)
        visit(Outcome.GOOD)
        assertEquals(Rung(2), saved)
    }

    @Test
    fun nobodyLeavesTheirLevels() {
        assertEquals(1, play(Climb.SHAPES, 1, Outcome.ROUGH, Outcome.ROUGH))
        val stuck = (1..20).fold(Rung(1)) { rung, _ -> rung.after(Outcome.GOOD, Climb.SHAPES, Climb.SHAPES.toddlerTop) }
        assertEquals(Climb.SHAPES.toddlerTop, stuck.level)
    }

    @Test
    fun theTopIsPlayedFirstAndThenMixed() {
        assertEquals(6, nextLevel(Rung(6), last = 6, played = 5, rng = Random(1)))
        val mixed = (1..40).map { nextLevel(Rung(6, good = 1), last = 6, played = 6, rng = Random(it)) }.toSet()
        assertEquals(setOf(4, 5), mixed)
        assertEquals(3, nextLevel(Rung(3, good = 1), last = 6, played = 2, rng = Random(1)))
    }

    @Test
    fun everyClimbingGameShowsForBothAges() {
        listOf(Age.TODDLER, Age.PRESCHOOL).forEach { age ->
            assertEquals(Climb.entries.toSet(), boardsFor(age).mapNotNull { it.climb() }.toSet())
        }
    }
}
