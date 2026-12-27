package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Offset
import dev.hoboware.boopbox.boards.CountGame
import dev.hoboware.boopbox.boards.CountRound
import dev.hoboware.boopbox.boards.Exit
import dev.hoboware.boopbox.boards.exitOrder
import dev.hoboware.boopbox.boards.countOutcome
import dev.hoboware.boopbox.boards.countRound
import dev.hoboware.boopbox.boards.countSets
import dev.hoboware.boopbox.boards.countSpots
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CountBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun toddlersAlwaysFillFadedPicturesAndNeverPastTen() {
        val goals = (1..Climb.COUNT.toddlerTop).map { level ->
            val rounds = List(200) { countRound(level, null, Random(it)) }
            assertTrue(rounds.all { it.game == CountGame.FILL && it.places == it.goal })
            rounds.map { it.goal }.toSet()
        }
        assertEquals(listOf((3..5).toSet(), (4..7).toSet(), (5..10).toSet()), goals)
    }

    @Test
    fun preschoolCountsToTwentyThenMakesNumbersThenCountsDown() {
        val games = (4..8).map { countRound(it, null, Random(1)).game }
        assertEquals(listOf(CountGame.FILL, CountGame.FILL, CountGame.SPOTS, CountGame.NUMBER, CountGame.DOWN), games)
        assertEquals(listOf(15, 20), (4..5).map { countRound(it, null, Random(1)).goal })
    }

    @Test
    fun makingANumberAlwaysLeavesSomeOver() {
        repeat(100) { seed -> countRound(7, null, Random(seed)).let { assertTrue(it.places >= it.goal + 2) } }
    }

    @Test
    fun theSameNumberNeverComesTwiceInARow() {
        listOf(1, 2, 3, 6, 7).forEach { level ->
            repeat(100) { seed -> assertNotEquals(5, countRound(level, previous = 5, rng = Random(seed)).goal) }
        }
    }

    @Test
    fun everySpotIsOnTheBoardAndApartFromTheOthers() {
        val wide = 720f
        val tall = 1358f - 292f
        (1..8).forEach { level ->
            repeat(50) { seed ->
                val round = countRound(level, null, Random(seed))
                val spots = countSpots(round, Random(seed))
                assertEquals(round.places, spots.size)
                assertTrue(spots.all { it.x in 0.05f..0.95f && it.y in 0.05f..0.95f })
                val least = if (round.places > 12) 150f else 190f
                spots.forEachIndexed { i, a ->
                    spots.drop(i + 1).forEach { b ->
                        val apart = kotlin.math.hypot((a.x - b.x) * wide, (a.y - b.y) * tall)
                        assertTrue("level $level: $apart", apart > least)
                    }
                }
            }
        }
    }

    @Test
    fun onlyGoingPastTheNumberCanBeRough() {
        val number = CountRound(CountGame.NUMBER, 4, places = 7)
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..3).map { countOutcome(number, it) })
        assertEquals(Outcome.OKAY, countOutcome(CountRound(CountGame.FILL, 3), extra = 30))
        assertEquals(Outcome.GOOD, countOutcome(CountRound(CountGame.FILL, 3), extra = 2))
        assertEquals(Outcome.GOOD, countOutcome(CountRound(CountGame.DOWN, 10), extra = 30))
    }

    @Test
    fun everyPlaceIsDrawnInEveryTheme() {
        countSets.forEach { set ->
            Look.entries.forEach { look -> assertTrue("${set.place} ${look.id}", File(assets, Places.file(set.place, look.id)).exists()) }
        }
    }

    @Test
    fun theOnesAheadLeaveFirstSoNobodyPilesUp() {
        val spots = listOf(Offset(0.2f, 0.1f), Offset(0.8f, 0.5f), Offset(0.5f, 0.9f))
        assertEquals(listOf(0, 1, 2), exitOrder(Exit.FLY, spots))
        assertEquals(listOf(2, 1, 0), exitOrder(Exit.DROP, spots))
        assertEquals(listOf(0, 2, 1), exitOrder(Exit.SWIM, spots))
    }
}
