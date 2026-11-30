package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.emojis
import dev.hoboware.boopbox.boards.letterPictures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AssetsTest {
    private val assets = File("src/main/assets")

    @Test
    fun boardIdsAreUnique() {
        assertEquals(Board.entries.size, Board.entries.map { it.id }.toSet().size)
    }

    @Test
    fun everyBoardIconShips() {
        Board.entries.forEach { assertTrue(it.icon, File(assets, "img/${it.icon}.webp").exists()) }
    }

    @Test
    fun everyTypewriterKeyHasItsSounds() {
        letterPictures.keys.forEach { assertTrue("letter $it", File(assets, "voice/letter_${it.lowercaseChar()}.ogg").exists()) }
        emojis.forEach {
            assertTrue(it.word, File(assets, "voice/emoji_${it.word}.ogg").exists())
            assertTrue(it.effect, File(assets, "sound/${it.effect}.ogg").exists())
        }
    }

    @Test
    fun soundsStaySmall() {
        val bytes = assets.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        assertTrue("assets are $bytes bytes", bytes < 4_000_000)
    }
}
