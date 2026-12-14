package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.CountGame
import dev.hoboware.boopbox.boards.CountRound
import dev.hoboware.boopbox.boards.countOutcome
import dev.hoboware.boopbox.boards.countRound
import dev.hoboware.boopbox.boards.countSpots
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CountBoardTest {
    @Test
    fun levelOneIsStillTodaysCountToTen() {
        assertEquals(CountRound(CountGame.FREE, 10), countRound(1, null, Random(1)))
    }

    @Test
    fun toddlersNeverGetPastFiveInTheNewGames() {
        (2..Climb.COUNT.toddlerTop).forEach { level ->
            repeat(100) { seed -> assertTrue(countRound(level, null, Random(seed)).goal in 3..5) }
        }
    }

    @Test
    fun preschoolCountsToTwentyThenMakesNumbersThenCountsDown() {
        val games = (4..8).map { countRound(it, null, Random(1)).game }
        assertEquals(listOf(CountGame.FREE, CountGame.FREE, CountGame.SPOTS, CountGame.NUMBER, CountGame.DOWN), games)
        assertEquals(listOf(15, 20), (4..5).map { countRound(it, null, Random(1)).goal })
    }

    @Test
    fun theSameNumberNeverComesTwiceInARow() {
        listOf(2, 3, 6, 7).forEach { level ->
            repeat(100) { seed -> assertNotEquals(4, countRound(level, previous = 4, rng = Random(seed)).goal) }
        }
    }

    @Test
    fun everySpotIsOnTheBoardAndApartFromTheOthers() {
        (2..8).filter { countRound(it, null, Random(1)).game in setOf(CountGame.TOUCH, CountGame.LEAF, CountGame.SPOTS, CountGame.DOWN) }.forEach { level ->
            repeat(50) { seed ->
                val round = countRound(level, null, Random(seed))
                val spots = countSpots(round, Random(seed))
                assertEquals(round.goal, spots.size)
                assertTrue(spots.all { it.x in 0f..1f && it.y in 0f..1f })
                spots.forEachIndexed { i, a -> spots.drop(i + 1).forEach { b -> assertTrue("level $level", (a - b).getDistance() > 0.18f) } }
            }
        }
    }

    @Test
    fun onlyGoingPastTheNumberCanBeRough() {
        val number = CountRound(CountGame.NUMBER, 4)
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..3).map { countOutcome(number, it) })
        assertEquals(Outcome.OKAY, countOutcome(CountRound(CountGame.TOUCH, 3), extra = 30))
        assertEquals(Outcome.GOOD, countOutcome(CountRound(CountGame.FREE, 10), extra = 30))
    }
}
