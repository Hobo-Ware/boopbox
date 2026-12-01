package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.COUNT_LEVELS
import dev.hoboware.boopbox.boards.countJudged
import dev.hoboware.boopbox.boards.countTaskRange
import dev.hoboware.boopbox.boards.countTarget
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

class CountBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun theLadderHasFourStepsThatOnlyGetHarder() {
        assertEquals(4, COUNT_LEVELS)
        assertEquals(1..3, countTaskRange(1))
        assertEquals(2..5, countTaskRange(2))
        assertEquals(4..7, countTaskRange(3))
        assertEquals(6..10, countTaskRange(4))
        (1 until COUNT_LEVELS).forEach {
            assertTrue(countTaskRange(it + 1).first > countTaskRange(it).first)
            assertTrue(countTaskRange(it + 1).last >= countTaskRange(it).last)
        }
    }

    @Test
    fun targetsStayInRangeAndNeverRepeat() {
        val rng = Random(2)
        (1..COUNT_LEVELS).forEach { level ->
            repeat(300) {
                val previous = (1..10).random(rng)
                val n = countTarget(level, previous, rng)
                assertTrue("level $level gave $n", n in countTaskRange(level))
                assertNotEquals(previous, n)
            }
        }
    }

    @Test
    fun everyNumberInARangeGetsAsked() {
        val rng = Random(6)
        (1..COUNT_LEVELS).forEach { level ->
            assertEquals(countTaskRange(level).toSet(), (1..500).map { countTarget(level, null, rng) }.toSet())
        }
    }

    @Test
    fun reachingTheTargetIsRightAndGoingPastIsWrong() {
        assertNull(countJudged(2, 3))
        assertEquals(true, countJudged(3, 3))
        assertEquals(false, countJudged(4, 3))
        assertFalse(countJudged(10, 9)!!)
    }

    @Test
    fun everyAskLineIsSpokenOnceTheClipsShip() {
        assumeTrue(File(assets, "voice/count_to_1.ogg").exists())
        Language.entries.filter { it.id in setOf("en", "ro", "ru") }.forEach { language ->
            val dir = if (language == Language.EN) File(assets, "voice") else File(assets, "voice/${language.id}")
            (1..10).forEach { assertTrue("${language.id} $it", File(dir, "count_to_$it.ogg").exists()) }
        }
    }
}
