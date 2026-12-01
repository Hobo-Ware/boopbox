package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.childIsPlaying
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengesTest {
    @Test
    fun tasksWaitForARecentTouch() {
        assertTrue(childIsPlaying(now = 100_000L, lastTouchAt = 95_000L))
        assertFalse(childIsPlaying(now = 100_000L, lastTouchAt = 80_000L))
        assertFalse(childIsPlaying(now = 100_000L, lastTouchAt = 0L))
    }
}
