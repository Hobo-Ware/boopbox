package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.lightOutlined
import dev.hoboware.boopbox.boards.lightTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SwitchBoardTest {
    @Test
    fun firstLevelAsksForOneToThreeBulbsAndLaterLevelsForUpToSix() {
        val rng = Random(3)
        repeat(300) {
            assertTrue(lightTarget(1, rng, 0) in 1..3)
            assertTrue(lightTarget(2, rng, 0) in 1..6)
            assertTrue(lightTarget(3, rng, 0) in 1..6)
        }
        assertTrue((1..300).any { lightTarget(2, rng, 0) == 6 })
    }

    @Test
    fun theAskedCountIsNeverAlreadyLit() {
        val rng = Random(9)
        (1..3).forEach { level ->
            (0..6).forEach { lit -> repeat(100) { assertTrue(lightTarget(level, rng, lit) != lit) } }
        }
    }

    @Test
    fun theTargetBulbIsOutlinedUntilTheLastLevel() {
        assertEquals(listOf(true, true, false), (1..3).map { lightOutlined(it) })
    }
}
