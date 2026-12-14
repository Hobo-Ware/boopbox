package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Hide
import dev.hoboware.boopbox.boards.hides
import dev.hoboware.boopbox.boards.hidingPlaces
import dev.hoboware.boopbox.boards.peekOutcome
import dev.hoboware.boopbox.boards.peekRound
import dev.hoboware.boopbox.boards.slotSwaps
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PeekabooBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun levelOneIsStillTodaysThreeCovers() {
        assertEquals(
            listOf(Hide("blanket", "cat", -0.18f), Hide("bush", "frog", 0.18f), Hide("box", "chick", -0.18f)),
            hides.take(peekRound(1).covers),
        )
        repeat(20) { assertEquals(listOf("cat", "frog", "chick"), hidingPlaces(peekRound(1), emptyList(), Random(it))) }
    }

    @Test
    fun coversAndSwapsGrow() {
        assertEquals(listOf(3, 3, 5, 3, 5), (1..5).map { peekRound(it).covers })
        assertEquals(listOf(0, 0, 0, 1, 3), (1..5).map { peekRound(it).swaps })
    }

    @Test
    fun everyAnimalMovesHouse() {
        (2..3).forEach { level ->
            var before: List<String?> = hides.map { it.animal }
            repeat(50) { seed ->
                val now = hidingPlaces(peekRound(level), before, Random(seed))
                assertEquals(hides.take(peekRound(level).covers).map { it.animal }.toSet(), now.toSet())
                assertTrue(now.indices.none { now[it] == before[it] })
                before = now
            }
        }
    }

    @Test
    fun oneAnimalHidesInASwapRoundAndNeverUnderTheSameCoverTwice() {
        (4..5).forEach { level ->
            var before: List<String?> = emptyList()
            repeat(50) { seed ->
                val now = hidingPlaces(peekRound(level), before, Random(seed))
                assertEquals(1, now.count { it != null })
                assertNotEquals(before.indexOfFirst { it != null }, now.indexOfFirst { it != null })
                before = now
            }
        }
    }

    @Test
    fun theFirstSwapMovesTheAnimalAndNoSwapIsUndoneAtOnce() {
        (4..5).forEach { level ->
            val round = peekRound(level)
            repeat(50) { seed ->
                val swaps = slotSwaps(round, start = 1, rng = Random(seed))
                assertEquals(round.swaps, swaps.size)
                assertEquals(1, swaps.first().first)
                assertTrue(swaps.all { (a, b) -> a != b && a in 0 until round.covers && b in 0 until round.covers })
                swaps.zipWithNext().forEach { (a, b) -> assertNotEquals(a.toList().toSet(), b.toList().toSet()) }
            }
        }
    }

    @Test
    fun onlyASwapRoundCanBeRough() {
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.ROUGH), (0..2).map { peekOutcome(peekRound(4), it) })
        assertEquals(Outcome.GOOD, peekOutcome(peekRound(3), misses = 9))
    }

    @Test
    fun everyHideHasItsPicturesAndCall() {
        hides.forEach {
            assertTrue(it.cover, File(assets, "img/${it.cover}.webp").exists())
            assertTrue(it.animal, File(assets, "img/${it.animal}.webp").exists())
            assertTrue(it.animal, File(assets, "sound/call_${it.animal}.ogg").exists())
        }
    }
}
