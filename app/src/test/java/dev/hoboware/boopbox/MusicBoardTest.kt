package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.TuneGame
import dev.hoboware.boopbox.boards.barColors
import dev.hoboware.boopbox.boards.longSongs
import dev.hoboware.boopbox.boards.shortSongs
import dev.hoboware.boopbox.boards.tuneFor
import dev.hoboware.boopbox.boards.tuneOutcome
import dev.hoboware.boopbox.boards.tunePlan
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import dev.hoboware.boopbox.boards.band
import dev.hoboware.boopbox.boards.danceSide
import dev.hoboware.boopbox.ui.Look
import java.io.File
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MusicBoardTest {
    @Test
    fun toddlersFollowTheLightAndNeverHaveToRemember() {
        assertEquals(TuneGame.FREE, tunePlan(1).game)
        (2..Climb.MUSIC.toddlerTop).forEach { assertEquals(TuneGame.FOLLOW, tunePlan(it).game) }
        (Climb.MUSIC.toddlerTop + 1..Climb.MUSIC.top).forEach { assertEquals(TuneGame.COPY, tunePlan(it).game) }
    }

    @Test
    fun copiedTunesGrowAndOnlyTheLastIsUnlit() {
        assertEquals(listOf(2, 3, 4, 4), (4..7).map { tunePlan(it).length })
        assertEquals(listOf(true, true, true, false), (4..7).map { tunePlan(it).lit })
    }

    @Test
    fun everyNoteHasABar() {
        (shortSongs + longSongs).forEach { song -> assertTrue(song.all { it in barColors.indices }) }
        assertTrue(shortSongs.maxOf { it.size } < longSongs.minOf { it.size })
    }

    @Test
    fun copiedTunesNeverRepeatANoteAndStayInReach() {
        (4..7).forEach { level ->
            repeat(200) { seed ->
                val tune = tuneFor(level, emptyList(), Random(seed))
                assertEquals(tunePlan(level).length, tune.size)
                tune.zipWithNext().forEach { (a, b) -> assertTrue(a != b && abs(a - b) <= tunePlan(level).reach) }
            }
        }
    }

    @Test
    fun theSameSongNeverComesTwiceInARow() {
        repeat(50) { seed -> assertNotEquals(shortSongs[0], tuneFor(2, shortSongs[0], Random(seed))) }
    }

    @Test
    fun followingCanNeverBeRough() {
        assertEquals(Outcome.OKAY, tuneOutcome(tunePlan(2), shortSongs[0], misses = 99))
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (0..3).map { tuneOutcome(tunePlan(5), listOf(1, 2, 3), it) })
    }

    @Test
    fun everyBarHasItsOwnDancerInEveryTheme() {
        assertEquals(barColors.size, band.toSet().size)
        Look.entries.forEach { look ->
            val folder = if (look == Look.FELT) "img" else "img/${look.id}"
            (band + "music_bar").forEach { assertTrue("$it ${look.id}", File("src/main/assets/$folder/$it.webp").exists()) }
        }
    }

    @Test
    fun neighbouringDancersStandOnOppositeSides() {
        band.indices.drop(1).forEach { assertEquals(-danceSide(it - 1), danceSide(it)) }
    }
}
