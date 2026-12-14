package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.FeelGame
import dev.hoboware.boopbox.boards.Feeling
import dev.hoboware.boopbox.boards.copyChoices
import dev.hoboware.boopbox.boards.copyTarget
import dev.hoboware.boopbox.boards.facePuzzle
import dev.hoboware.boopbox.boards.facesFor
import dev.hoboware.boopbox.boards.feelGame
import dev.hoboware.boopbox.boards.feelOutcome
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

class FeelingsBoardTest {
    private val todaysSix = listOf("happy", "sad", "grumpy", "surprised", "sleepy", "silly")

    @Test
    fun levelOneIsStillTodaysSixFaces() {
        assertEquals(FeelGame.TOUCH, feelGame(1))
        assertEquals(todaysSix, facesFor(1).map { it.id })
    }

    @Test
    fun toddlersKeepTheSixFaces() {
        (1..Climb.FEELINGS.toddlerTop).forEach { assertEquals(todaysSix, facesFor(it).map { face -> face.id }) }
        assertEquals(9, facesFor(4).size)
    }

    @Test
    fun copyingStartsWithHappyAndSadAndGrowsSlowly() {
        assertEquals(setOf(Feeling.HAPPY, Feeling.SAD), copyChoices(0).toSet())
        assertEquals(listOf(2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 6), (0..10).map { copyChoices(it).size })
    }

    @Test
    fun theFaceToCopyIsAlwaysANewOneSheCanTouch() {
        repeat(100) { seed ->
            val choices = copyChoices(seed % 9)
            val target = copyTarget(choices, Feeling.HAPPY, Random(seed))
            assertTrue(target in choices)
            assertNotEquals(Feeling.HAPPY, target)
        }
    }

    @Test
    fun everyFaceToBuildHasItsPartsAndNoLookalikeMouths() {
        repeat(300) { seed ->
            val puzzle = facePuzzle(Feeling.SILLY, Random(seed))
            assertNotEquals(Feeling.SILLY, puzzle.target)
            assertEquals(3, puzzle.eyes.toSet().size)
            assertEquals(3, puzzle.mouths.toSet().size)
            assertTrue(puzzle.target in puzzle.eyes && puzzle.target in puzzle.mouths)
            assertFalse(Feeling.SAD in puzzle.mouths && Feeling.GRUMPY in puzzle.mouths)
        }
    }

    @Test
    fun aSlipIsStillAGoodRound() {
        assertEquals(listOf(Outcome.GOOD, Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..4).map { feelOutcome(it) })
    }

    @Test
    fun everyFeelingIsNamedInEveryLanguage() {
        val assets = File("src/main/assets")
        Language.entries.forEach { language ->
            Feeling.entries.forEach { feeling ->
                listOf("feel_${feeling.id}", "word_${feeling.id}").forEach { assertTrue("${language.id} $it", File(assets.voiceDir(language), "$it.ogg").exists()) }
            }
        }
    }
}
