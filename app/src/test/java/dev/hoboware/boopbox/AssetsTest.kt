package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.boardsFor
import dev.hoboware.boopbox.boards.countables
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Speech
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
    fun everyAgeHasBoardsAndEveryBoardHasAnAge() {
        Board.entries.forEach { assertTrue(it.id, it.ages.isNotEmpty()) }
        Age.entries.forEach { assertTrue(it.id, boardsFor(it).size >= 8) }
    }

    @Test
    fun learningGamesHaveTheirVoice() {
        val lines = listOf("plus", "take_away", "which_more", "missing", "whats_next", "find_pairs", "sort_colours") +
            (1..4).map { "yay_$it" } + Speech.numbers.map { "n$it" }
        lines.forEach { assertTrue(it, File(assets, "voice/$it.ogg").exists()) }
        countables.forEach { assertTrue(it, File(assets, "img/$it.webp").exists()) }
    }

    @Test
    fun soundsStaySmall() {
        val bytes = assets.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        assertTrue("assets are $bytes bytes", bytes < 4_000_000)
    }
}
