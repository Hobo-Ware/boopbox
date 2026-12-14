package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.classicShapes
import dev.hoboware.boopbox.boards.extraShapes
import dev.hoboware.boopbox.boards.turnToFit
import dev.hoboware.boopbox.boards.shapePicks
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
import kotlin.random.Random

class ShapesBoardTest {
    private val assets = File("src/main/assets")
    private val allShapes = classicShapes + extraShapes

    @Test
    fun firstRoundIsTodaysSixShapes() {
        val first = shapeRound(1)
        assertEquals(6, first.count)
        assertFalse(first.turned)
        assertFalse(first.outlines)
        assertEquals(classicShapes, shapesFor(first.count))
    }

    @Test
    fun roundsOnlyGetHarder() {
        val rounds = (1..5).map { shapeRound(it) }
        rounds.zipWithNext().forEach { (a, b) ->
            assertTrue(b.count >= a.count)
            assertTrue(b.turned || !a.turned)
            assertTrue(b.outlines || !a.outlines)
        }
        assertTrue(rounds.last().turned && rounds.last().outlines && rounds.last().count == allShapes.size)
    }

    @Test
    fun everyRoundHasASlotPerShape() {
        (1..8).flatMap { listOf(shapeRound(it).count, shapeRound(it).count + shapeRound(it).spares) }.forEach { n ->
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
    fun theFirstFiveRoundsAreTodays() {
        val rounds = (1..5).map { shapeRound(it) }
        assertEquals(listOf(6, 8, 8, 10, 10), rounds.map { it.count })
        assertEquals(listOf(false, false, true, true, true), rounds.map { it.turned })
        assertEquals(listOf(false, false, false, false, true), rounds.map { it.outlines })
        rounds.forEach { round ->
            val picks = shapePicks(round, Random(1))
            assertEquals(shapesFor(round.count).toSet(), picks.map { it.toy }.toSet())
            assertTrue(picks.none { it.small } && picks.all { it.hasHole })
        }
    }

    @Test
    fun bigAndSmallPairsEveryShape() {
        listOf(6 to 5, 7 to 6).forEach { (level, shapes) ->
            val picks = shapePicks(shapeRound(level), Random(level))
            assertEquals(shapes * 2, picks.size)
            assertEquals(shapes, picks.map { it.toy }.toSet().size)
            picks.groupBy { it.toy }.values.forEach { pair -> assertEquals(setOf(true, false), pair.map { it.small }.toSet()) }
        }
    }

    @Test
    fun circleAndOvalNeverShareATwoSizeTray() {
        (6..8).forEach { level ->
            repeat(20) { seed ->
                val shapes = shapePicks(shapeRound(level), Random(seed)).map { it.toy.shape }.toSet()
                assertFalse("circle" in shapes && "oval" in shapes)
            }
        }
    }

    @Test
    fun twoPiecesHaveNoHoleAndNoLookalike() {
        repeat(20) { seed ->
            val picks = shapePicks(shapeRound(8), Random(seed))
            val (fitting, spares) = picks.partition { it.hasHole }
            assertEquals(10, fitting.size)
            assertEquals(2, spares.size)
            assertTrue(spares.none { spare -> fitting.any { it.toy == spare.toy } })
            assertEquals(fitting, picks.take(10))
        }
    }

    @Test
    fun theDiamondIsNotATurnedSquare() {
        val diamond = allShapes.single { it.shape == "diamond" }
        assertTrue(diamond.widthScale < 0.8f)
        assertEquals(90, Math.abs(turnToFit(diamond, 0, 90)))
        assertEquals(0, turnToFit(diamond, 180, 0))
    }
}
