package dev.hoboware.boopbox

import dev.hoboware.boopbox.ui.Gravity
import dev.hoboware.boopbox.ui.Hold
import dev.hoboware.boopbox.ui.LOW_FOR_MS
import dev.hoboware.boopbox.ui.lean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LeanTest {
    private val low = Hold().after(20f, 0L).after(20f, LOW_FOR_MS)

    @Test
    fun leanIsMeasuredFromLyingFlat() {
        assertEquals(0f, Gravity(0f, 0f, 9.8f).lean(), 0.1f)
        assertEquals(90f, Gravity(0f, 9.8f, 0f).lean(), 0.1f)
        assertEquals(90f, Gravity(9.8f, 0f, 0f).lean(), 0.1f)
        assertEquals(180f, Gravity(0f, 0f, -9.8f).lean(), 0.1f)
    }

    @Test
    fun goesLowOnlyAfterTheWholeWait() {
        assertFalse(Hold().after(20f, 0L).after(20f, LOW_FOR_MS - 1).low)
        assertTrue(low.low)
    }

    @Test
    fun aLiftStartsTheWaitAgain() {
        val lifted = Hold().after(20f, 0L).after(60f, LOW_FOR_MS - 1)
        assertFalse(lifted.after(20f, LOW_FOR_MS).low)
    }

    @Test
    fun comesBackOnlyWhenProperlyLifted() {
        assertTrue(low.after(40f, LOW_FOR_MS + 1).low)
        assertFalse(low.after(45f, LOW_FOR_MS + 1).low)
    }

    @Test
    fun playingWhileLyingDownIsNotLow() {
        assertFalse(Hold().after(150f, 0L).after(150f, LOW_FOR_MS * 2).low)
    }
}
