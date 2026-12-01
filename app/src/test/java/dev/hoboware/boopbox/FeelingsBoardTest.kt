package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FEELING_LEVELS
import dev.hoboware.boopbox.boards.Feeling
import dev.hoboware.boopbox.boards.feelGlows
import dev.hoboware.boopbox.boards.feelShowsFace
import dev.hoboware.boopbox.boards.feelTarget
import dev.hoboware.boopbox.play.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class FeelingsBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun theLadderHasThreeSteps() {
        assertEquals(3, FEELING_LEVELS)
        assertTrue(feelGlows(1))
        assertFalse(feelGlows(2))
        assertFalse(feelGlows(3))
        assertFalse(feelShowsFace(1))
        assertFalse(feelShowsFace(2))
        assertTrue(feelShowsFace(3))
    }

    @Test
    fun theSameFeelingIsNeverAskedTwiceInARow() {
        val rng = Random(5)
        (1..FEELING_LEVELS).forEach { level ->
            repeat(300) {
                val previous = Feeling.entries.random(rng)
                assertNotEquals(previous, feelTarget(level, previous, Feeling.HAPPY, rng))
            }
        }
    }

    @Test
    fun theFaceQuestionNeverMatchesTheFaceAlreadyShown() {
        val rng = Random(9)
        repeat(300) {
            val shown = Feeling.entries.random(rng)
            assertNotEquals(shown, feelTarget(3, null, shown, rng))
        }
    }

    @Test
    fun everyFeelingGetsAsked() {
        val rng = Random(11)
        val seen = (1..400).map { feelTarget(1, null, Feeling.HAPPY, rng) }.toSet()
        assertEquals(Feeling.entries.toSet(), seen)
    }

    @Test
    fun everyAskLineIsSpokenOnceTheClipsShip() {
        assumeTrue(File(assets, "voice/find_feel_happy.ogg").exists())
        Language.entries.filter { it.id in setOf("en", "ro", "ru") }.forEach { language ->
            val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
            Feeling.entries.forEach { assertTrue("${language.id} ${it.id}", File(dir, "find_feel_${it.id}.ogg").exists()) }
        }
    }
}
