package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.TYPE_LEVELS
import dev.hoboware.boopbox.boards.TYPE_SEQUENCE
import dev.hoboware.boopbox.boards.typeGlows
import dev.hoboware.boopbox.boards.typeTask
import dev.hoboware.boopbox.play.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class TypeBoardTest {
    private val assets = File("src/main/assets")
    private val voiced = Language.entries.filter { it.id in setOf("en", "ro", "ru") }

    private fun voiceDir(language: Language) =
        if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")

    private fun askable(language: Language) =
        language.letters.map { it.key }.filter { File(voiceDir(language), "lname_$it.ogg").exists() }

    @Test
    fun everyLanguageHasEnoughNamedLetters() {
        voiced.forEach { assertTrue(it.id, askable(it).size >= TYPE_SEQUENCE) }
    }

    @Test
    fun theFirstTwoStepsAskOneLetterAndOnlyTheFirstGlows() {
        val rng = Random(3)
        (1..2).forEach { level ->
            val task = typeTask(level, askable(Language.EN), null, rng)!!
            assertEquals(1, task.targets.size)
            assertTrue(task.last)
        }
        assertTrue(typeGlows(1))
        assertFalse(typeGlows(2))
        assertFalse(typeGlows(3))
        assertEquals(3, TYPE_LEVELS)
    }

    @Test
    fun theLastStepSpellsThreeDifferentLettersInTurn() {
        val rng = Random(4)
        voiced.forEach { language ->
            repeat(100) {
                val task = typeTask(3, askable(language), null, rng)!!
                assertEquals(TYPE_SEQUENCE, task.targets.size)
                assertEquals(TYPE_SEQUENCE, task.targets.toSet().size)
                assertTrue(task.targets.all { it in askable(language) })
                var step = task
                repeat(TYPE_SEQUENCE - 1) {
                    assertFalse(step.last)
                    step = step.next()
                }
                assertTrue(step.last)
                assertEquals(task.targets.last(), step.expected)
            }
        }
    }

    @Test
    fun theSameLetterIsNotAskedTwiceInARow() {
        val rng = Random(8)
        voiced.forEach { language ->
            val letters = askable(language)
            repeat(200) {
                val previous = letters.random(rng)
                assertNotEquals(previous, typeTask(1, letters, previous, rng)!!.expected)
            }
        }
    }

    @Test
    fun tooFewNamedLettersAskNothing() {
        assertNull(typeTask(1, listOf("a", "b"), null, Random(1)))
    }

    @Test
    fun theAskLineIsSpokenOnceTheClipsShip() {
        assumeTrue(File(assets, "voice/where_is.ogg").exists())
        voiced.forEach { assertTrue(it.id, File(voiceDir(it), "where_is.ogg").exists()) }
    }
}
