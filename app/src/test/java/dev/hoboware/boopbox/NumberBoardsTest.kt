package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Size
import dev.hoboware.boopbox.boards.numberChoices
import dev.hoboware.boopbox.boards.pathCell
import dev.hoboware.boopbox.boards.quickDots
import dev.hoboware.boopbox.boards.scatterSpots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NumberBoardsTest {
    @Test
    fun quickDotsGrowWithLevel() {
        val rng = Random(1)
        repeat(200) {
            assertTrue(quickDots(1, rng).first in 1..3)
            assertTrue(quickDots(4, rng).first in 1..5)
            assertEquals(false, quickDots(2, rng).second)
        }
    }

    @Test
    fun choicesHoldTheAnswerOnceAndStayInRange() {
        val rng = Random(2)
        for (answer in 1..6) repeat(50) {
            val options = numberChoices(answer, 1, 6, rng)
            assertEquals(3, options.size)
            assertEquals(3, options.toSet().size)
            assertTrue(answer in options)
            assertTrue(options.all { it in 1..6 })
        }
    }

    @Test
    fun scatteredDotsNeverTouch() {
        val rng = Random(3)
        repeat(100) {
            val spots = scatterSpots(6, rng)
            spots.forEachIndexed { i, a ->
                spots.drop(i + 1).forEach { b ->
                    val d = (a.first - b.first) * (a.first - b.first) + (a.second - b.second) * (a.second - b.second)
                    assertTrue(d > 0.06f)
                }
            }
        }
    }

    @Test
    fun pathSnakesSoNeighboursTouch() {
        val area = Size(500f, 800f)
        (0 until 19).forEach { i ->
            val a = pathCell(i, 20, area)
            val b = pathCell(i + 1, 20, area)
            val gap = kotlin.math.abs(a.center.x - b.center.x) + kotlin.math.abs(a.center.y - b.center.y)
            assertTrue("cells $i and ${i + 1}", gap <= maxOf(a.width, a.height) + 0.5f)
        }
    }
}
