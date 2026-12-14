package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.phoneCard
import dev.hoboware.boopbox.boards.phoneOutcome
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PhoneBoardTest {
    @Test
    fun numbersGrowThenGetCovered() {
        val cards = (2..Climb.PHONE.top).map { phoneCard(it, null, Random(1)) }
        assertEquals(listOf(1, 2, 3, 4, 2, 3), cards.map { it.digits.size })
        assertEquals(listOf(false, false, false, false, true, true), cards.map { it.covered })
    }

    @Test
    fun toddlersGetAtMostTwoNumbersInTheColoursOfTheKeys() {
        (2..Climb.PHONE.toddlerTop).forEach {
            val card = phoneCard(it, null, Random(1))
            assertTrue(card.digits.size <= 2 && card.coloured && !card.covered)
        }
    }

    @Test
    fun digitsAreKeysAndNeverRepeatBackToBack() {
        (2..Climb.PHONE.top).forEach { level ->
            repeat(100) { seed ->
                val digits = phoneCard(level, null, Random(seed)).digits
                assertTrue(digits.all { it in 1..9 })
                digits.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            }
        }
    }

    @Test
    fun theNextCallerIsAlwaysAnotherAnimalThatCanAnswer() {
        repeat(100) { seed ->
            val animal = phoneCard(3, previous = "cow", rng = Random(seed)).animal
            assertNotEquals("cow", animal)
            assertTrue(animal, File("src/main/assets/voice/phone_$animal.ogg").exists())
        }
    }

    @Test
    fun twoSlipsAreFine() {
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..3).map { phoneOutcome(it) })
    }
}
