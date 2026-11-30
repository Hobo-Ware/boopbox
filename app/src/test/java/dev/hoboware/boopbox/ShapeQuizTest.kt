package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FlatShape
import dev.hoboware.boopbox.boards.shapeRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShapeQuizTest {
    @Test
    fun theNamedShapeShowsExactlyOnce() {
        val rng = Random(4)
        for (level in 1..3) repeat(200) {
            val (target, cards) = shapeRound(level, rng)
            assertEquals(1, cards.count { it.shape == target })
            assertEquals(cards.size, cards.map { it.shape }.toSet().size)
            assertEquals(if (level >= 3) 4 else 3, cards.size)
        }
    }

    @Test
    fun firstLevelKeepsToBasicUprightShapes() {
        val rng = Random(5)
        val basic = setOf(FlatShape.CIRCLE, FlatShape.SQUARE, FlatShape.TRIANGLE)
        repeat(200) {
            val (_, cards) = shapeRound(1, rng)
            assertTrue(cards.all { it.shape in basic && it.turn == 0f })
        }
    }

    @Test
    fun hardLevelOffersTheLookalike() {
        val rng = Random(6)
        repeat(200) {
            val (target, cards) = shapeRound(3, rng)
            val shapes = cards.map { it.shape }
            if (target == FlatShape.SQUARE) assertTrue(FlatShape.RECTANGLE in shapes)
            if (target == FlatShape.CIRCLE) assertTrue(FlatShape.OVAL in shapes)
        }
    }
}
