package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.inviteTiming
import dev.hoboware.boopbox.play.Age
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
}
