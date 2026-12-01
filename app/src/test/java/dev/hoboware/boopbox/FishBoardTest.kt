package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FISH_STAGES
import dev.hoboware.boopbox.boards.FishColor
import dev.hoboware.boopbox.boards.bowlLayout
import dev.hoboware.boopbox.boards.fishLevel
import dev.hoboware.boopbox.boards.fishPutLines
import dev.hoboware.boopbox.boards.fishTarget
import dev.hoboware.boopbox.boards.nextFishStage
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

    private fun voiceDir(language: Language) =
        if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")

    @Test
    fun targetsStayInsideTheSpokenLines() {
        val rng = Random(7)
        (1..3).forEach { level ->
            repeat(200) {
                val n = fishTarget(level, rng)
                assertTrue("level $level gave $n", n in 1..fishPutLines.size)
            }
        }
    }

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
        val keys = fishPutLines + FishColor.entries.map { it.word } + listOf("fish_tick", "fish_more", "fish_less")
        voiced.forEach { language ->
            keys.forEach { assertTrue("${language.id} $it", File(voiceDir(language), "$it.ogg").exists()) }
        }
    }

    @Test
    fun firstToddlerLevelIsTodaysPond() {
        val first = fishLevel(0)
        assertEquals(6, first.count)
        assertEquals(0.05f, first.reach, 0f)
        assertEquals(9000, first.lapMs)
        assertEquals(0.6f, first.catchReach, 0f)
    }

    @Test
    fun toddlerLevelsOnlyGetHarder() {
        val levels = (0 until FISH_STAGES).map { fishLevel(it) }
        assertEquals(listOf(6, 8, 8, 10), levels.map { it.count })
        assertEquals(2f, levels[2].reach / levels[0].reach, 0.001f)
        assertEquals(0.45f, levels[3].catchReach, 0f)
        levels.zipWithNext().forEach { (a, b) ->
            assertTrue(b.count >= a.count)
            assertTrue(b.reach >= a.reach)
            assertTrue(b.lapMs <= a.lapMs)
            assertTrue(b.catchReach <= a.catchReach)
        }
    }

    @Test
    fun aFullBowlStepsUpToTheTop() {
        assertEquals(1, nextFishStage(0))
        assertEquals(FISH_STAGES - 1, nextFishStage(FISH_STAGES - 1))
    }

    @Test
    fun everyToddlerLevelHasABowlSlotPerFish() {
        (0 until FISH_STAGES).map { fishLevel(it).count }.forEach { n ->
            assertTrue(n <= bowlLayout(n).cols * 2)
        }
        assertEquals(4, bowlLayout(8).cols)
        assertEquals(0.19f, bowlLayout(8).step, 0f)
        assertEquals(5, bowlLayout(10).cols)
    }
}
