package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.shapeCount
import dev.hoboware.boopbox.boards.shapeSlots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapesBoardTest {
    @Test
    fun roundsGrowFromTwoToSixShapes() {
        assertEquals(listOf(2, 3, 4, 6, 6, 6), (0..5).map { shapeCount(it) })
    }

    @Test
    fun everyRoundHasASlotPerShape() {
        (0..5).map { shapeCount(it) }.forEach { n ->
            val slots = shapeSlots(n)
            assertEquals(n, slots.size)
            assertEquals(n, slots.toSet().size)
            assertTrue(slots.all { (x, y) -> x in 0f..1f && y in 0f..1f })
        }
    }
}
