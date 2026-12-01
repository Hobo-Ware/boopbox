package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.houseSequence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HouseBoardTest {
    @Test
    fun sequenceLengthIsTheLevel() {
        val rng = Random(2)
        (1..3).forEach { level -> repeat(50) { assertEquals(level, houseSequence(level, null, rng).size) } }
    }

    @Test
    fun windowsAreRealAndNeverRepeatWithinASequence() {
        val rng = Random(4)
        repeat(200) {
            val sequence = houseSequence(3, null, rng)
            assertTrue(sequence.all { it in 0..3 })
            assertEquals(sequence.size, sequence.toSet().size)
        }
    }

    @Test
    fun nextSequenceStartsElsewhere() {
        val rng = Random(6)
        var previous: Int? = null
        val starts = mutableSetOf<Int>()
        repeat(200) {
            val sequence = houseSequence(2, previous, rng)
            assertTrue(sequence.first() != previous)
            previous = sequence.first()
            starts += sequence.first()
        }
        assertEquals(setOf(0, 1, 2, 3), starts)
    }
}
