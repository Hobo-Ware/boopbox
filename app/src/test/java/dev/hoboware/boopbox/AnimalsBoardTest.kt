package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.AnimalGame
import dev.hoboware.boopbox.boards.animalRound
import dev.hoboware.boopbox.boards.families
import dev.hoboware.boopbox.boards.familyOutcome
import dev.hoboware.boopbox.boards.swappedPair
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class AnimalsBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun levelOneIsStillTodaysFarm() {
        val round = animalRound(1, Random(1))
        assertEquals(AnimalGame.TOUCH, round.game)
        assertEquals(listOf("cow", "sheep", "pig", "duck", "horse", "dog"), round.animals)
    }

    @Test
    fun theFarmGrowsToNineAndTwelve() {
        assertEquals(listOf(6, 9, 12), (1..3).map { animalRound(it, Random(1)).animals.toSet().size })
        assertEquals(animalRound(1, Random(1)).animals, animalRound(3, Random(1)).animals.take(6))
    }

    @Test
    fun draggingWaitsForPreschool() {
        val games = (1..Climb.ANIMALS.top).map { animalRound(it, Random(1)).game }
        assertFalse(AnimalGame.MUMS in games.take(Climb.ANIMALS.toddlerTop))
        assertTrue(games.drop(Climb.ANIMALS.toddlerTop).all { it == AnimalGame.MUMS })
        assertEquals(listOf(false, true), (6..7).map { animalRound(it, Random(1)).outlined })
    }

    @Test
    fun everyAnimalHasItsPictureNameAndCall() {
        (1..Climb.ANIMALS.top).flatMap { animalRound(it, Random(1)).animals }.toSet().forEach {
            assertTrue(it, File(assets, "img/$it.webp").exists())
            assertTrue(it, File(assets, "voice/animal_$it.ogg").exists())
            assertTrue(it, File(assets, "sound/call_$it.ogg").exists())
        }
        families.values.forEach { assertTrue(it, File(assets, "img/$it.webp").exists()) }
    }

    @Test
    fun aSwapMovesOnlyTwo() {
        assertEquals(listOf(0, 4, 2, 3, 1, 5), swappedPair((0..5).toList(), first = 1, second = 4))
    }

    @Test
    fun manyWrongMumsMakeARoughRound() {
        assertEquals(
            listOf(Outcome.GOOD, Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH),
            (0..4).map { familyOutcome(families = 3, misses = it) },
        )
    }
}
