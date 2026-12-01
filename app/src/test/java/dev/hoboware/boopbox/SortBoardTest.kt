package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.SORT_TOP
import dev.hoboware.boopbox.boards.sortCounts
import dev.hoboware.boopbox.boards.sortPalette
import dev.hoboware.boopbox.play.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sqrt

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
        assertEquals(5, SORT_TOP)
    }

    @Test
    fun everyColourGetsTwoBalls() {
        (1..SORT_TOP).forEach { level ->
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
        (1..SORT_TOP).forEach { assertTrue(sortPalette(it).size >= sortCounts(it).first) }
    }

    @Test
    fun paintsAreClearlyDifferent() {
        val paints = sortPalette(SORT_TOP)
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
            val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
            sortPalette(SORT_TOP).forEach {
                assertTrue("${language.id} ${it.name}", File(dir, "color_${it.name}.ogg").exists())
            }
        }
    }
}
