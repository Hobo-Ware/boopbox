package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.boardsFor
import dev.hoboware.boopbox.boards.countables
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.boards.emojis
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.SchoolWords
import dev.hoboware.boopbox.play.Words
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AssetsTest {
    private val assets = File("src/main/assets")
    private val voiced = Language.entries.filter { it.id in setOf("en", "ro", "ru") }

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
        Language.EN.letters.forEach { assertTrue("letter ${it.key}", File(assets, "voice/letter_${it.key}.ogg").exists()) }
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
    fun assetsStayInBudget() {
        val bytes = assets.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        assertTrue("assets are $bytes bytes", bytes < 60_000_000)
    }

    @Test
    fun everyThemeRedrawsEveryPicture() {
        val base = File(assets, "img").list().orEmpty().filter { it.endsWith(".webp") }.toSet()
        Look.entries.filter { it != Look.FELT }.forEach { look ->
            val themed = File(assets, "img/${look.id}").list().orEmpty().toSet()
            assertEquals("${look.id} pictures", base, themed)
        }
    }

    @Test
    fun everyLanguageSpeaksEveryLine() {
        val ownWords = listOf("letter_", "lname_", "lsound_", "sw_", "rw_", "sent_", "story_", "noun_")
        fun shared(files: Array<String>?) = files.orEmpty().filter { it.endsWith(".ogg") && ownWords.none { p -> it.startsWith(p) } }.toSet()
        val english = shared(File(assets, "voice").list())
        voiced.filter { it != Language.EN }.forEach { language ->
            assertEquals("${language.id} lines", english, shared(File(assets, "voice/${language.id}").list()))
        }
    }

    @Test
    fun everyLanguageSpeaksItsOwnWords() {
        voiced.forEach { language ->
            val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
            val lang = language.id
            val keys = language.letters.map { "letter_${it.key}" } +
                SchoolWords.words.getValue(lang).keys.map { "sw_$it" } +
                SchoolWords.readKeys.getValue(lang).values +
                SchoolWords.sentences.getValue(lang).indices.map { "sent_$it" } +
                SchoolWords.stories.getValue(lang).flatMap { st -> st.lines.indices.map { "story_${st.id}_$it" } } +
                Words.letterSounds.getValue(lang).map { (glyph, _) -> "lsound_${language.letters.first { it.glyph == glyph }.key}" }
            keys.forEach { assertTrue("$lang $it", File(dir, "$it.ogg").exists()) }
        }
    }

    @Test
    fun everyLineTheBoardsSayShips() {
        val call = Regex("""(?:sayLine|\.say)\(([^\n]*)""")
        val literal = Regex("""(?<!== )"([a-z][a-z0-9_]*)"""")
        val keys = File("src/main/java/dev/hoboware/boopbox/boards").listFiles().orEmpty().flatMap { file ->
            call.findAll(file.readText()).flatMap { literal.findAll(it.groupValues[1]).map { m -> m.groupValues[1] } }.toList()
        }.toSet()
        voiced.forEach { language ->
            val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
            keys.forEach { assertTrue("${language.id} $it", File(dir, "$it.ogg").exists()) }
        }
    }
}
