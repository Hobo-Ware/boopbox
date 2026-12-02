package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Calc
import dev.hoboware.boopbox.boards.CalcKey
import dev.hoboware.boopbox.boards.ClockTime
import dev.hoboware.boopbox.boards.clockChoices
import dev.hoboware.boopbox.boards.hourHandAngle
import dev.hoboware.boopbox.boards.machineFor
import dev.hoboware.boopbox.boards.makeTenStart
import dev.hoboware.boopbox.boards.tensOnes
import dev.hoboware.boopbox.boards.tensOnesChoices
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SchoolBoardsTest {
    @Test
    fun makeTenAlwaysLeavesAGap() {
        val rng = Random(11)
        repeat(300) { assertTrue(makeTenStart(1 + it % 3, rng) in 1..9) }
    }

    @Test
    fun tensOnesChoicesHoldTheAnswerAndTheSwappedTrap() {
        val rng = Random(12)
        repeat(500) {
            val n = tensOnes(1 + it % 3, rng)
            val options = tensOnesChoices(n, rng)
            assertEquals(3, options.size)
            assertEquals(3, options.toSet().size)
            assertTrue(n in options)
            assertTrue(options.all { o -> o in 10..99 })
        }
        assertTrue(34 in tensOnesChoices(43, Random(1)))
    }

    @Test
    fun clockChoicesAreDistinctAndHoldTheTime() {
        val rng = Random(13)
        for (h in 1..12) for (half in listOf(false, true)) repeat(20) {
            val t = ClockTime(h, half)
            val options = clockChoices(t, rng)
            assertEquals(3, options.toSet().size)
            assertTrue(t in options)
        }
    }

    @Test
    fun hourHandMovesWithTheMinutes() {
        assertEquals(90f, hourHandAngle(ClockTime(3, false)))
        assertEquals(105f, hourHandAngle(ClockTime(3, true)))
        assertEquals(0f, hourHandAngle(ClockTime(12, false)))
    }

    @Test
    fun machineStaysInRange() {
        val rng = Random(14)
        repeat(500) {
            val level = 1 + it % 4
            val m = machineFor(level, rng)
            assertTrue(m.output >= 0)
            assertTrue(m.output <= if (level >= 4) 90 else 20)
        }
    }

    @Test
    fun calculatorAddsTakesAwayAndRefusesNegatives() {
        val c = Calc()
        listOf(CalcKey.Digit(7), CalcKey.Op(true), CalcKey.Digit(5), CalcKey.Equals).forEach { assertTrue(c.press(it)) }
        assertEquals(12, c.result)
        assertEquals("7 + 5 = 12", c.display())
        assertTrue(c.press(CalcKey.Op(false)))
        assertTrue(c.press(CalcKey.Digit(2)))
        assertTrue(c.press(CalcKey.Equals))
        assertEquals(10, c.result)
        c.clear()
        listOf(CalcKey.Digit(3), CalcKey.Op(false), CalcKey.Digit(5)).forEach { c.press(it) }
        assertFalse(c.press(CalcKey.Equals))
        c.clear()
        c.press(CalcKey.Digit(2))
        assertFalse(c.press(CalcKey.Digit(5)))
        assertEquals("2", c.display())
    }
}

class LogicBoardsTest {
    @Test
    fun everyBugLevelIsSolvableInFewSteps() {
        val rng = kotlin.random.Random(15)
        for (level in 1..3) repeat(100) {
            val grid = dev.hoboware.boopbox.boards.bugLevel(level, rng)
            val steps = dev.hoboware.boopbox.boards.shortestSteps(grid)!!
            assertTrue(steps in 2..(if (level == 1) 3 else 5))
            assertFalse(grid.start in grid.rocks || grid.leaf in grid.rocks)
        }
    }

    @Test
    fun theBugStopsAtWallsAndRocks() {
        val grid = dev.hoboware.boopbox.boards.BugLevel(3, 0 to 0, 2 to 2, setOf(1 to 0))
        val path = dev.hoboware.boopbox.boards.runSteps(grid, listOf(dev.hoboware.boopbox.boards.Step.RIGHT, dev.hoboware.boopbox.boards.Step.DOWN))
        assertEquals(listOf(0 to 0), path)
        val up = dev.hoboware.boopbox.boards.runSteps(grid, listOf(dev.hoboware.boopbox.boards.Step.UP))
        assertEquals(listOf(0 to 0), up)
    }

    @Test
    fun aTangramPieceGoesOnlyWhereTheChildTaps() {
        val outlines = listOf(
            dev.hoboware.boopbox.boards.tanPoints(0, Offset(0f, 100f), 100f, 0),
            dev.hoboware.boopbox.boards.tanPoints(3, Offset(0f, -100f), 100f, 0),
        )
        fun at(x: Float, y: Float) = dev.hoboware.boopbox.boards.tanSlotAt(Offset(x, y), outlines, 20f)
        assertEquals(0, at(0f, 100f))
        assertEquals(1, at(0f, -100f))
        assertEquals(0, at(110f, 100f))
        assertEquals(null, at(150f, 100f))
        assertEquals(null, at(300f, 0f))
        assertEquals(null, at(90f, -120f))
    }

    @Test
    fun tangramPiecesFitOnlyTheRightWayRound() {
        assertTrue(dev.hoboware.boopbox.boards.tanFits(0, 90, 0 to 0))
        assertTrue(dev.hoboware.boopbox.boards.tanFits(2, 180, 2 to 0))
        assertFalse(dev.hoboware.boopbox.boards.tanFits(1, 90, 1 to 0))
        assertFalse(dev.hoboware.boopbox.boards.tanFits(1, 0, 0 to 0))
        assertTrue(dev.hoboware.boopbox.boards.tanFits(1, 270, 1 to 270))
    }

    @Test
    fun measureRoundsHaveOneLongest() {
        val rng = kotlin.random.Random(16)
        repeat(200) {
            val r = dev.hoboware.boopbox.boards.ribbons(1, rng)
            assertEquals(3, r.toSet().size)
        }
    }
}

class MissingSumTest {
    @Test
    fun missingSumsStayWithinTwentyAndNeverGoNegative() {
        val rng = kotlin.random.Random(17)
        repeat(500) {
            val s = dev.hoboware.boopbox.boards.missingSum(1 + it % 3, rng)
            assertTrue(s.total in 0..20)
            assertTrue(s.b >= 1)
            val options = dev.hoboware.boopbox.boards.numberChoices(s.b, 1, if (s.plus) 20 else s.a, rng)
            assertEquals("$s", 3, options.toSet().size)
        }
    }
}
