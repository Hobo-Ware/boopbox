package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.Ladder
import dev.hoboware.boopbox.play.Maths
import dev.hoboware.boopbox.play.Speech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MathsTest {
    private val levels = 1..5

    @Test
    fun additionStaysInRangeAndOffersTheAnswer() {
        levels.forEach { level ->
            repeat(500) { seed ->
                val q = Maths.addition(level, Random(seed))
                assertEquals(q.a + q.b, q.answer)
                assertTrue(q.a >= 1 && q.b >= 1)
                assertTrue(q.answer <= if (level == 1) 5 else if (level <= 3) 10 else 20)
                assertEquals(3, q.choices.toSet().size)
                assertTrue(q.answer in q.choices)
                assertTrue(q.choices.all { it in Speech.numbers })
            }
        }
    }

    @Test
    fun takeAwayNeverGoesBelowZero() {
        levels.forEach { level ->
            repeat(500) { seed ->
                val q = Maths.takeAway(level, Random(seed))
                assertEquals(q.a - q.b, q.answer)
                assertTrue(q.answer >= 1)
                assertEquals(3, q.choices.toSet().size)
                assertTrue(q.answer in q.choices)
            }
        }
    }

    @Test
    fun compareNeverTies() {
        levels.forEach { level ->
            repeat(500) { seed ->
                val c = Maths.compare(level, Random(seed))
                assertTrue(c.left != c.right)
                if (level == 1) assertTrue(abs(c.left - c.right) >= 3)
            }
        }
    }

    @Test
    fun missingNumberIsSpokenAndOffered() {
        levels.forEach { level ->
            repeat(500) { seed ->
                val g = Maths.missing(level, Random(seed))
                val hole = g.run[g.hole]
                assertTrue(hole in g.choices)
                assertEquals(3, g.choices.toSet().size)
                assertTrue(g.run.all { it in Speech.numbers })
                assertTrue(g.choices.all { it in Speech.numbers })
                assertTrue(g.hole >= 1)
            }
        }
    }

    @Test
    fun patternAnswerFollowsTheRule() {
        levels.forEach { level ->
            repeat(300) { seed ->
                val p = Maths.pattern(level, 6, Random(seed))
                assertEquals(7, p.cells.size)
                assertTrue(p.answer in p.choices)
                assertEquals(3, p.choices.toSet().size)
                assertEquals(p.cells[p.cells.size - (if (level == 5) 4 else if (level == 1) 2 else 3) + 0], p.answer)
            }
        }
    }

    @Test
    fun ladderClimbsAfterThreeAndStepsDownAfterTwoMissedRounds() {
        val saved = mutableListOf<Int>()
        val ladder = Ladder(1, 3) { saved += it }
        repeat(3) { ladder.endRound() }
        assertEquals(2, ladder.level)
        repeat(4) { ladder.miss() }
        ladder.endRound()
        assertEquals(2, ladder.level)
        ladder.miss()
        ladder.endRound()
        assertEquals(1, ladder.level)
        repeat(20) { ladder.endRound() }
        assertEquals(3, ladder.level)
        assertEquals(listOf(2, 1, 2, 3), saved)
    }

    @Test
    fun aCleanRoundBetweenMissesKeepsTheLevel() {
        val ladder = Ladder(2, 3)
        ladder.miss(); ladder.endRound()
        ladder.endRound()
        ladder.miss(); ladder.endRound()
        assertEquals(2, ladder.level)
    }
}
