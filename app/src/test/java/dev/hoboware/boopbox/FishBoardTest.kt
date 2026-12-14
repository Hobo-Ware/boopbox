package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FishColor
import dev.hoboware.boopbox.boards.bowlLayout
import dev.hoboware.boopbox.boards.fishLevel
import dev.hoboware.boopbox.boards.fishColors
import dev.hoboware.boopbox.boards.isRushing
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class FishBoardTest {
    private val assets = File("src/main/assets")
    private val voiced = Language.entries.filter { it.id in setOf("en", "ro", "ru") }

    @Test
    fun everyFishColourIsDrawnInEveryTheme() {
        FishColor.entries.forEach { color ->
            assertTrue(color.picture, File(assets, "img/${color.picture}.webp").exists())
            Look.entries.filter { it != Look.FELT }.forEach { look ->
                assertTrue("${look.id} ${color.picture}", File(assets, "img/${look.id}/${color.picture}.webp").exists())
            }
        }
    }

    @Test
    fun everyFishLineIsSpoken() {
        val keys = FishColor.entries.map { it.word }
        voiced.forEach { language ->
            keys.forEach { assertTrue("${language.id} $it", File(assets.voiceDir(language), "$it.ogg").exists()) }
        }
    }

    @Test
    fun firstToddlerLevelIsTodaysPond() {
        val first = fishLevel(1)
        assertEquals(6, first.count)
        assertEquals(0.05f, first.reach, 0f)
        assertEquals(9000, first.lapMs)
        assertEquals(0.6f, first.catchReach, 0f)
    }

    @Test
    fun toddlerLevelsOnlyGetHarder() {
        val levels = (1..4).map { fishLevel(it) }
        assertEquals(listOf(6, 8, 8, 10), levels.map { it.count })
        assertEquals(2f, levels[2].reach / levels[0].reach, 0.001f)
        assertEquals(0.45f, levels[3].catchReach, 0f)
        assertTrue(levels.all { it.laps == listOf(1) && it.rise == 0f && !it.weeds && it.shy == 0 && it.bowls == 1 })
        levels.zipWithNext().forEach { (a, b) ->
            assertTrue(b.count >= a.count)
            assertTrue(b.reach >= a.reach)
            assertTrue(b.lapMs <= a.lapMs)
            assertTrue(b.catchReach <= a.catchReach)
        }
    }

    @Test
    fun noNewFishSwimsFasterThanTodays() {
        val fastest = fishLevel(4).lapMs
        (5..10).map { fishLevel(it) }.forEach { assertTrue(it.lapMs / it.laps.max() >= fastest) }
    }

    @Test
    fun toddlersGetOneBowlAndNoShyFish() {
        (1..Climb.FISHING.toddlerTop).map { fishLevel(it) }.forEach {
            assertEquals(1, it.bowls)
            assertEquals(0, it.shy)
        }
    }

    @Test
    fun everyBowlGetsItsOwnColourOfFish() {
        listOf(9 to 2, 10 to 3).forEach { (level, bowls) ->
            val colours = fishColors(fishLevel(level), Random(level)).groupingBy { it }.eachCount()
            assertEquals(bowls, colours.size)
            assertTrue(colours.values.all { it >= 3 })
        }
    }

    @Test
    fun onlyAFastNetScaresAShyFish() {
        assertTrue(isRushing(moved = 40f, unit = 720f, elapsedMs = 16))
        assertTrue(!isRushing(moved = 6f, unit = 720f, elapsedMs = 16))
        assertTrue(!isRushing(moved = 40f, unit = 720f, elapsedMs = 0))
    }

    @Test
    fun everyToddlerLevelHasABowlSlotPerFish() {
        (1..Climb.FISHING.top).map { fishLevel(it).count }.forEach { n ->
            assertTrue(n <= bowlLayout(n).cols * 2)
        }
        assertEquals(4, bowlLayout(8).cols)
        assertEquals(0.19f, bowlLayout(8).step, 0f)
        assertEquals(5, bowlLayout(10).cols)
    }
}
