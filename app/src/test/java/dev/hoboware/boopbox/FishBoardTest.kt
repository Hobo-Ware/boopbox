package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FishColor
import dev.hoboware.boopbox.boards.fishPutLines
import dev.hoboware.boopbox.boards.fishTarget
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.ui.Look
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
}
