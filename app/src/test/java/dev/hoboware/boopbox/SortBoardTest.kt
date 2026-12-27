package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Mark
import dev.hoboware.boopbox.boards.SortRule
import dev.hoboware.boopbox.boards.sortCounts
import dev.hoboware.boopbox.boards.sortPalette
import dev.hoboware.boopbox.boards.sortRound
import dev.hoboware.boopbox.boards.thingsByColour
import dev.hoboware.boopbox.boards.thingsByFamily
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.boards.basketRows
import androidx.compose.ui.geometry.Offset
import dev.hoboware.boopbox.boards.farRow
import dev.hoboware.boopbox.boards.basketPlaces
import dev.hoboware.boopbox.boards.basketAt
import dev.hoboware.boopbox.boards.nearRow
import dev.hoboware.boopbox.boards.tidyToys
import dev.hoboware.boopbox.boards.toyFloor
import dev.hoboware.boopbox.boards.toyHomes
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.ui.Look
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sqrt
import kotlin.random.Random

class SortBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun firstThreeLevelsAreTodaysCounts() {
        assertEquals(listOf(2 to 4, 3 to 6, 4 to 8), (1..3).map { sortCounts(it) })
    }

    @Test
    fun laterLevelsAddColours() {
        assertEquals(5 to 10, sortCounts(4))
        assertEquals(6 to 12, sortCounts(5))
    }

    @Test
    fun everyColourGetsTwoBalls() {
        (1..Climb.SORT.classicTop).forEach { level ->
            val (colours, balls) = sortCounts(level)
            assertEquals(balls, colours * 2)
        }
    }

    @Test
    fun firstThreeLevelsKeepTodaysFourPaints() {
        (1..3).forEach { assertEquals(listOf("red", "blue", "yellow", "green"), sortPalette(it).map { p -> p.name }) }
    }

    @Test
    fun everyLevelHasEnoughPaints() {
        (1..Climb.SORT.classicTop).forEach { assertTrue(sortPalette(it).size >= sortCounts(it).first) }
    }

    @Test
    fun paintsAreClearlyDifferent() {
        val paints = sortPalette(Climb.SORT.classicTop)
        assertEquals(paints.size, paints.map { it.name }.toSet().size)
        paints.forEachIndexed { i, a ->
            paints.drop(i + 1).forEach { b ->
                val dr = (a.color.red - b.color.red) * 255
                val dg = (a.color.green - b.color.green) * 255
                val db = (a.color.blue - b.color.blue) * 255
                assertTrue("${a.name} ${b.name}", sqrt(dr * dr + dg * dg + db * db) > 50f)
            }
        }
    }

    @Test
    fun everyPaintIsSpoken() {
        Language.entries.forEach { language ->
            val dir = assets.voiceDir(language)
            sortPalette(Climb.SORT.classicTop).forEach {
                assertTrue("${language.id} ${it.name}", File(dir, "color_${it.name}.ogg").exists())
            }
        }
    }

    @Test
    fun theFirstLevelsSortToysByColour() {
        (1..5).forEach { level ->
            val round = sortRound(level, last = null, rng = Random(level))
            assertEquals(SortRule.TOYS, round.rule)
            assertEquals(sortCounts(level), round.bins.size to round.things.size)
            round.things.forEach { thing ->
                val paint = (thing.mark as Mark.Toy).paint
                assertEquals(round.bins[thing.bin].paint, paint)
                assertEquals(listOf("color_${paint.name}"), thing.words)
            }
        }
    }

    @Test
    fun toddlersSortByOneRuleOnly() {
        val rules = (1..Climb.SORT.toddlerTop).map { sortRound(it, last = null, rng = Random(it)).rule }.toSet()
        assertEquals(setOf(SortRule.TOYS, SortRule.COLOUR_OF_THINGS, SortRule.FAMILY), rules)
    }

    @Test
    fun everyNewRoundFillsEveryBasketEqually() {
        (6..10).forEach { level ->
            repeat(20) { seed ->
                val round = sortRound(level, last = null, rng = Random(seed))
                val perBin = round.things.groupingBy { it.bin }.eachCount()
                assertEquals(round.bins.indices.toSet(), perBin.keys)
                assertEquals(1, perBin.values.toSet().size)
                assertTrue(round.things.size <= 12)
            }
        }
    }

    @Test
    fun shapeRoundsMixTheColoursAndColourRoundsMixTheShapes() {
        repeat(20) { seed ->
            val byShape = sortRound(8, last = null, rng = Random(seed))
            byShape.things.groupBy { it.bin }.values.forEach { things ->
                assertEquals(1, things.map { (it.mark as Mark.Blob).shape }.toSet().size)
                assertEquals(2, things.map { (it.mark as Mark.Blob).paint }.toSet().size)
            }
            val both = sortRound(9, last = null, rng = Random(seed))
            both.things.forEach { assertEquals(both.bins[it.bin].mark, it.mark) }
        }
    }

    @Test
    fun theTopLevelNeverRepeatsARule() {
        listOf(SortRule.COLOUR_OF_SHAPES, SortRule.SHAPE, SortRule.FAMILY).forEach { last ->
            repeat(20) { assertTrue(sortRound(10, last, Random(it)).rule != last) }
        }
    }

    @Test
    fun everyThingIsDrawnAndSpoken() {
        (thingsByColour.values + thingsByFamily.values).flatten().forEach { thing ->
            assertTrue(thing.picture, File(assets, "img/${thing.picture}.webp").exists())
            Language.entries.forEach { assertTrue("${it.id} ${thing.word}", File(assets.voiceDir(it), "${thing.word}.ogg").exists()) }
        }
    }

    @Test
    fun levelOneSortsOneKindOfToyAndLaterLevelsMixThem() {
        repeat(20) { seed ->
            fun kinds(level: Int) = sortRound(level, last = null, rng = Random(seed)).things.map { (it.mark as Mark.Toy).kind }.toSet()
            assertEquals(1, kinds(1).size)
            assertTrue(kinds(5).size >= 4)
        }
    }

    @Test
    fun everyToyStandsOnTheFloorClearOfTheOthers() {
        (1..Climb.SORT.top).forEach { level ->
            repeat(20) { seed ->
                val round = sortRound(level, last = null, rng = Random(seed))
                val size = toyFloor(round.things.size).size
                val homes = toyHomes(round.things.size, farRow(round.bins.size), nearRow(round.bins.size), Random(seed))
                homes.forEach { assertTrue("level $level $it", it.x - size / 2 >= 0f && it.x + size / 2 <= 1f && it.y in 0.34f..0.74f) }
                homes.forEachIndexed { i, a ->
                    homes.drop(i + 1).forEach { b -> assertTrue("level $level", abs(a.x - b.x) > size * 0.8f || abs(a.y - b.y) > 0.08f) }
                }
            }
        }
    }

    @Test
    fun manyBasketsStandInTwoRows() {
        assertEquals(listOf(4), basketRows(4))
        assertEquals(listOf(2, 3), basketRows(5))
        assertEquals(listOf(3, 3), basketRows(6))
    }

    @Test
    fun everyToyAndThePlayroomAreDrawnInEveryTheme() {
        Look.entries.forEach { look ->
            val folder = if (look == Look.FELT) "img" else "img/${look.id}"
            (tidyToys + "tidy_basket" + "tidy_basket_front").forEach { assertTrue("$it ${look.id}", File(assets, "$folder/$it.webp").exists()) }
            assertTrue(look.id, File(assets, Places.file("tidy_floor", look.id)).exists())
        }
    }

    @Test
    fun aToyDroppedOnABasketGoesIntoThatBasket() {
        (2..6).forEach { count ->
            val baskets = basketPlaces(count, w = 720f, h = 1360f)
            baskets.forEachIndexed { k, basket ->
                listOf(0f, 0.25f, 0.5f, 0.75f, 0.95f).forEach { down ->
                    listOf(0.2f, 0.5f, 0.8f).forEach { across ->
                        val at = Offset(basket.left + basket.width * across, basket.top + basket.height * down)
                        assertEquals("$count baskets, $k at $across $down", k, basketAt(at, baskets, reach = 62f))
                    }
                }
            }
        }
    }

    @Test
    fun aToyHeldJustAboveALowerBasketGoesIntoTheLowerOne() {
        val baskets = basketPlaces(6, w = 720f, h = 1360f)
        (3..5).forEach { k -> assertEquals(k, basketAt(baskets[k].topCenter - Offset(0f, 30f), baskets, reach = 62f)) }
    }

    @Test
    fun theTwoRowsOfBasketsNeverTouchEachOtherOrTheToys() {
        listOf(5, 6).forEach { count ->
            val baskets = basketPlaces(count, w = 720f, h = 1360f)
            val upper = basketRows(count).first()
            assertTrue(baskets.take(upper).maxOf { it.bottom } + 50f < baskets.drop(upper).minOf { it.top })
            assertTrue(nearRow(count) * 1360f + 20f < baskets.minOf { it.top })
        }
    }
}
