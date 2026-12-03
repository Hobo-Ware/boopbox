package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.MIN_HEARD_MS
import dev.hoboware.boopbox.play.REPEAT_REST_MS
import dev.hoboware.boopbox.play.Spoken
import dev.hoboware.boopbox.play.VOICE_REST_MS
import dev.hoboware.boopbox.play.callRepeats
import dev.hoboware.boopbox.play.voiceStartTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceTurnsTest {
    private val happy = listOf("feel_happy")
    private val sad = listOf("feel_sad")
    private val playing = Spoken(happy, startedAt = 1_000, endsAt = 2_200)

    @Test
    fun nothingPlayingStartsAtOnce() {
        assertEquals(500L, voiceStartTime(null, happy, now = 500, interrupt = true))
        assertEquals(800L, voiceStartTime(null, happy, now = 500, afterMs = 300))
    }

    @Test
    fun sameLineTappedAgainDoesNotRestart() {
        for (now in listOf(1_050L, 1_600L, 2_199L)) assertNull(voiceStartTime(playing, happy, now, interrupt = true))
    }

    @Test
    fun sameLinePlaysAgainAfterAShortRest() {
        assertNull(voiceStartTime(playing, happy, now = 2_200 + REPEAT_REST_MS - 1, interrupt = true))
        assertEquals(2_200 + REPEAT_REST_MS, voiceStartTime(playing, happy, now = 2_200 + REPEAT_REST_MS, interrupt = true))
    }

    @Test
    fun untappedRepeatsKeepTheLongRest() {
        assertNull(voiceStartTime(playing, happy, now = 2_200 + VOICE_REST_MS - 1))
        assertEquals(2_200 + VOICE_REST_MS, voiceStartTime(playing, happy, now = 2_200 + VOICE_REST_MS))
    }

    @Test
    fun otherLineWaitsForAShortLineToEnd() {
        assertEquals(2_200L, voiceStartTime(playing, sad, now = 1_100, interrupt = true))
    }

    @Test
    fun otherLineCutsALongLineOnceItIsHeard() {
        val long = Spoken(listOf("feel_mixed"), startedAt = 1_000, endsAt = 8_700)
        assertEquals(1_000 + MIN_HEARD_MS, voiceStartTime(long, sad, now = 1_100, interrupt = true))
        assertEquals(4_000L, voiceStartTime(long, sad, now = 4_000, interrupt = true))
    }

    @Test
    fun followUpKeepsItsOwnDelay() {
        assertEquals(2_400L, voiceStartTime(playing, sad, now = 1_100, afterMs = 1_300, interrupt = true))
    }

    @Test
    fun sameCallDoesNotRestartWhilePlaying() {
        assertTrue(callRepeats("call_cow", busyUntil = 2_000, name = "call_cow", now = 1_500))
        assertFalse(callRepeats("call_cow", busyUntil = 2_000, name = "call_cow", now = 2_000))
        assertFalse(callRepeats("call_cow", busyUntil = 2_000, name = "call_dog", now = 1_500))
    }
}
