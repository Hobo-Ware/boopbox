package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.hideAnimals
import dev.hoboware.boopbox.boards.peekOutcome
import dev.hoboware.boopbox.boards.peekPlaces
import dev.hoboware.boopbox.boards.peekRound
import dev.hoboware.boopbox.boards.peekSpots
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PeekabooBoardTest {
    private val assets = File("src/main/assets")
    private val toddlerLevels = 1..Climb.PEEKABOO.toddlerTop

    @Test
    fun aToddlerAlwaysSeesSomeoneBehindEveryCover() {
        toddlerLevels.map { peekRound(it) }.forEach {
            assertEquals(it.spots, it.hiding)
            assertTrue(it.showing >= 0.25f)
        }
    }

    @Test
    fun levelsAddCoversThenShowLessThenHideFully() {
        val rounds = (1..Climb.PEEKABOO.top).map { peekRound(it) }
        assertEquals(listOf(3, 4, 5, 6, 6), rounds.map { it.spots })
        rounds.zipWithNext().forEach { (a, b) -> assertTrue(b.showing < a.showing) }
        assertTrue(rounds.last().hiding < rounds.last().spots)
    }

    @Test
    fun nobodyHidesTwiceAndEveryCoverIsDifferent() {
        peekPlaces.forEach { place ->
            (1..Climb.PEEKABOO.top).forEach { level ->
                repeat(30) { seed ->
                    val round = peekRound(level)
                    val hidden = hideAnimals(place, round, Random(seed))
                    val animals = hidden.mapNotNull { it.second }
                    assertEquals(round.spots, hidden.map { it.first.picture }.toSet().size)
                    assertEquals(round.hiding, animals.toSet().size)
                    assertEquals(round.hiding, animals.size)
                }
            }
        }
    }

    @Test
    fun coversStandApartOnTheGround() {
        (3..6).forEach { count ->
            val spots = peekSpots(count)
            assertEquals(count, spots.size)
            assertTrue(spots.all { it.x in 0.2f..0.8f && it.y in 0.42f..0.98f })
            spots.forEachIndexed { i, a -> spots.drop(i + 1).forEach { b -> assertTrue("$count", (a - b).getDistance() > 0.2f) } }
        }
    }

    @Test
    fun onlyAHiddenRoundCanBeRough() {
        val hidden = peekRound(Climb.PEEKABOO.top)
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.ROUGH), listOf(2, 4, 5).map { peekOutcome(hidden, it) })
        assertEquals(Outcome.GOOD, peekOutcome(peekRound(3), misses = 9))
    }

    @Test
    fun everyPlaceCoverAndAnimalShipsInEveryTheme() {
        peekPlaces.forEach { place ->
            Look.entries.forEach { look ->
                val folder = if (look == Look.FELT) "img" else "img/${look.id}"
                assertTrue("${place.id} ${look.id}", File(assets, Places.file(place.id, look.id)).exists())
                (place.covers.map { it.picture } + place.animals).forEach { assertTrue("$it ${look.id}", File(assets, "$folder/$it.webp").exists()) }
            }
        }
    }
}
