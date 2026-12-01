package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Hide
import dev.hoboware.boopbox.boards.hides
import dev.hoboware.boopbox.boards.peekabooCount
import dev.hoboware.boopbox.boards.peekabooShuffle
import dev.hoboware.boopbox.boards.peekabooTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PeekabooBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun firstTwoLevelsKeepTodaysThreeCovers() {
        assertEquals(3, peekabooCount(1))
        assertEquals(3, peekabooCount(2))
        assertEquals(
            listOf(Hide("blanket", "cat", -0.18f), Hide("bush", "frog", 0.18f), Hide("box", "chick", -0.18f)),
            hides.take(peekabooCount(1)),
        )
    }

    @Test
    fun lastLevelHasFiveCovers() {
        assertEquals(5, peekabooCount(3))
        assertEquals(5, hides.size)
    }

    @Test
    fun everyHideHasItsPicturesAndCall() {
        hides.forEach {
            assertTrue(it.cover, File(assets, "img/${it.cover}.webp").exists())
            assertTrue(it.animal, File(assets, "img/${it.animal}.webp").exists())
            assertTrue(it.animal, File(assets, "sound/call_${it.animal}.ogg").exists())
        }
        assertEquals(hides.size, hides.map { it.animal }.toSet().size)
        assertEquals(hides.size, hides.map { it.cover }.toSet().size)
    }

    @Test
    fun shuffleMovesEveryCover() {
        val rng = Random(5)
        listOf(3, 5).forEach { count ->
            repeat(100) {
                val moved = peekabooShuffle(count, rng)
                assertEquals((0 until count).toList(), moved.sorted())
                assertTrue(moved.indices.none { moved[it] == it })
            }
        }
    }

    @Test
    fun askedAnimalIsHiddenAndNeverRepeatsBackToBack() {
        val rng = Random(9)
        listOf(3, 5).forEach { count ->
            var previous: Int? = null
            val seen = mutableSetOf<Int>()
            repeat(200) {
                val target = peekabooTarget(count, previous, rng)
                assertTrue(target in 0 until count)
                assertTrue(target != previous)
                previous = target
                seen += target
            }
            assertEquals((0 until count).toSet(), seen)
        }
    }
}
