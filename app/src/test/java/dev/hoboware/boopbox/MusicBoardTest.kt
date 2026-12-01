package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.barColors
import dev.hoboware.boopbox.boards.echoTune
import dev.hoboware.boopbox.boards.tunePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MusicBoardTest {
    @Test
    fun tunesGrowFromTwoNotesToFour() {
        assertEquals(listOf(2, 3, 4, 4), (1..4).map { tunePlan(it).length })
    }

    @Test
    fun onlyTheFirstLevelGlowsTheNextBarAndOnlyTheLastHidesTheDemo() {
        assertEquals(listOf(true, false, false, false), (1..4).map { tunePlan(it).hint })
        assertEquals(listOf(true, true, true, false), (1..4).map { tunePlan(it).lit })
    }

    @Test
    fun tunesStayOnBarsWithoutRepeatingAndWithinReach() {
        val rng = Random(11)
        (1..4).forEach { level ->
            val plan = tunePlan(level)
            repeat(300) {
                val tune = echoTune(level, rng)
                assertEquals(plan.length, tune.size)
                assertTrue(tune.all { it in barColors.indices })
                tune.zipWithNext().forEach { (a, b) ->
                    assertTrue("level $level repeated $a", a != b)
                    assertTrue("level $level jumped $a to $b", abs(a - b) <= plan.reach)
                }
            }
        }
    }

    @Test
    fun lowLevelsStayCloseAndTheTopLevelCanLeap() {
        val rng = Random(5)
        assertFalse((1..300).any { echoTune(1, rng).let { abs(it[0] - it[1]) > 2 } })
        assertTrue((1..300).any { echoTune(4, rng).zipWithNext().any { (a, b) -> abs(a - b) > 3 } })
    }
}
