package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.childIsPlaying
import dev.hoboware.boopbox.boards.inviteTiming
import dev.hoboware.boopbox.play.Age
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitesTest {
    @Test
    fun toddlersPlayFreelyForLongerBeforeAnInvite() {
        val toddler = inviteTiming(Age.TODDLER)
        val preschool = inviteTiming(Age.PRESCHOOL)
        assertTrue(toddler.firstMs > preschool.firstMs)
        assertTrue(toddler.gapMs > preschool.gapMs)
        assertTrue(toddler.ignoredMs < preschool.ignoredMs)
    }

    @Test
    fun invitesWaitForARecentTouch() {
        assertTrue(childIsPlaying(now = 100_000L, lastTouchAt = 95_000L))
        assertFalse(childIsPlaying(now = 100_000L, lastTouchAt = 80_000L))
        assertFalse(childIsPlaying(now = 100_000L, lastTouchAt = 0L))
    }
}
