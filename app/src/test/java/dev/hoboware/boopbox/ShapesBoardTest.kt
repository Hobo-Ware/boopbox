package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.classicShapes
import dev.hoboware.boopbox.boards.extraShapes
import dev.hoboware.boopbox.boards.SHAPE_STAGES
import dev.hoboware.boopbox.boards.turnToFit
import dev.hoboware.boopbox.boards.nextShapeStage
import dev.hoboware.boopbox.boards.shapeRound
import dev.hoboware.boopbox.boards.shapeSlots
import dev.hoboware.boopbox.boards.shapesFor
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShapesBoardTest {
    private val assets = File("src/main/assets")
    private val allShapes = classicShapes + extraShapes

    @Test
    fun firstRoundIsTodaysSixShapes() {
        val first = shapeRound(0)
        assertEquals(6, first.count)
        assertFalse(first.turned)
        assertFalse(first.outlines)
        assertEquals(classicShapes, shapesFor(first.count))
    }

    @Test
    fun roundsOnlyGetHarder() {
        val rounds = (0..8).map { shapeRound(it) }
        rounds.zipWithNext().forEach { (a, b) ->
            assertTrue(b.count >= a.count)
            assertTrue(b.turned || !a.turned)
            assertTrue(b.outlines || !a.outlines)
        }
        assertTrue(rounds.last().turned && rounds.last().outlines && rounds.last().count == allShapes.size)
    }

    @Test
    fun everyRoundHasASlotPerShape() {
        (0..5).map { shapeRound(it).count }.forEach { n ->
            val slots = shapeSlots(n)
            assertEquals(n, slots.size)
            assertEquals(n, slots.toSet().size)
            assertTrue(slots.all { (x, y) -> x in 0f..1f && y in 0f..1f })
        }
    }

    @Test
    fun aTurnedPieceSpinsTheShortWayIntoItsHole() {
        val square = allShapes.first { it.shape == "square" }
        val oval = allShapes.first { it.shape == "oval" }
        val heart = allShapes.first { it.shape == "heart" }
        assertEquals(0, turnToFit(square, 90, 0))
        assertEquals(0, turnToFit(oval, 180, 0))
        assertEquals(90, Math.abs(turnToFit(oval, 90, 0)))
        assertEquals(-90, turnToFit(heart, 90, 0))
        assertEquals(90, turnToFit(heart, 270, 0))
        assertEquals(0, turnToFit(heart, 270, 270))
    }

    @Test
    fun everyShapeIsDrawnInEveryThemeAndSpoken() {
        allShapes.forEach { toy ->
            assertTrue(toy.picture, File(assets, "img/${toy.picture}.webp").exists())
            Look.entries.filter { it != Look.FELT }.forEach { look ->
                assertTrue("${look.id} ${toy.picture}", File(assets, "img/${look.id}/${toy.picture}.webp").exists())
            }
            Language.entries.forEach { language ->
                val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
                listOf("shape_${toy.shape}", "color_${toy.color}").forEach {
                    assertTrue("${language.id} $it", File(dir, "$it.ogg").exists())
                }
            }
        }
    }

    @Test
    fun aCleanTrayStepsUpAndARoughOneStepsDown() {
        assertEquals(1, nextShapeStage(0, misses = 0, count = 6))
        assertEquals(SHAPE_STAGES - 1, nextShapeStage(SHAPE_STAGES - 1, misses = 2, count = 10))
        assertEquals(2, nextShapeStage(3, misses = 11, count = 10))
        assertEquals(0, nextShapeStage(0, misses = 20, count = 6))
    }

    @Test
    fun theDiamondIsNotATurnedSquare() {
        val diamond = allShapes.single { it.shape == "diamond" }
        assertTrue(diamond.widthScale < 0.8f)
        assertEquals(90, Math.abs(turnToFit(diamond, 0, 90)))
        assertEquals(0, turnToFit(diamond, 180, 0))
    }
}
