package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.phoneDigits
import dev.hoboware.boopbox.boards.phoneGlows
import dev.hoboware.boopbox.play.Speech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhoneBoardTest {
    @Test
    fun digitsGrowFromOneToThree() {
        val rng = Random(1)
        assertEquals(listOf(1, 1, 2, 3), (1..4).map { phoneDigits(it, rng).size })
    }

    @Test
    fun digitsAreKeysOnThePadAndNeverRepeatBackToBack() {
        val rng = Random(2)
        (1..4).forEach { level ->
            repeat(300) {
                val digits = phoneDigits(level, rng)
                assertTrue(digits.all { it in 1..9 && Speech.number(it) != null })
                digits.zipWithNext().forEach { (a, b) -> assertTrue(a != b) }
            }
        }
    }

    @Test
    fun onlyTheFirstLevelGlowsTheKey() {
        assertEquals(listOf(true, false, false, false), (1..4).map { phoneGlows(it) })
    }
}
