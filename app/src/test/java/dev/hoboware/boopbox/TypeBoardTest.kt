package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.shortWords
import dev.hoboware.boopbox.boards.spellable
import dev.hoboware.boopbox.boards.typeCard
import dev.hoboware.boopbox.boards.typeOutcome
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class TypeBoardTest {
    private fun card(level: Int, language: Language = Language.EN, name: String = "", previous: String? = null, seed: Int = 1) =
        typeCard(level, language, name, previous, Random(seed))

    @Test
    fun toddlersOnlyGetOneGlowingLetter() {
        (2..Climb.TYPE.toddlerTop).forEach {
            assertEquals(1, card(it).keys.size)
            assertTrue(card(it).glows)
        }
    }

    @Test
    fun helpGoesAwayOneStepAtATime() {
        assertEquals(listOf(true, false, true, false, false), (2..6).map { card(it).glows })
        assertEquals(listOf(1, 1, 3, 3, 1), (2..6).map { card(it).keys.size })
    }

    @Test
    fun everyCardCanBeTypedInEveryLanguage() {
        Language.entries.forEach { language ->
            val glyphs = language.letters.map { it.glyph }
            (2..Climb.TYPE.top).forEach { level ->
                repeat(50) { seed -> assertTrue(card(level, language, seed = seed).keys.all { it in glyphs }) }
            }
        }
    }

    @Test
    fun everyLanguageHasShortWordsWithPictures() {
        Language.entries.forEach { language ->
            val words = shortWords(language)
            assertTrue("${language.id} $words", words.size >= 5)
            words.keys.forEach { assertTrue(it, File("src/main/assets/img/$it.webp").exists()) }
        }
    }

    @Test
    fun theSmallLetterLooksDifferentFromItsKey() {
        repeat(50) { seed -> card(6, seed = seed).let { assertNotEquals(it.keys.first(), it.shown(0)) } }
    }

    @Test
    fun theNameIsSpelledOnlyWhenTheKeysHaveItsLetters() {
        assertEquals("ABBA", card(7, name = "ABBA").word)
        assertFalse(card(7, name = "").isName)
        assertFalse(card(7, Language.RU, name = "ABBA").isName)
        assertFalse(spellable("", listOf("A")))
    }

    @Test
    fun theSameCardNeverComesTwiceInARow() {
        (2..6).forEach { level ->
            repeat(100) { seed ->
                val first = card(level, seed = seed)
                assertNotEquals(first.word, card(level, previous = first.word, seed = seed).word)
            }
        }
    }

    @Test
    fun aFewWrongKeysAreFine() {
        assertEquals(listOf(Outcome.GOOD, Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..4).map { typeOutcome(it) })
    }
}
