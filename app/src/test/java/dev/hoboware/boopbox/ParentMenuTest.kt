package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Prefs
import dev.hoboware.boopbox.ui.Part
import dev.hoboware.boopbox.ui.ageHint
import dev.hoboware.boopbox.ui.boardsSummary
import dev.hoboware.boopbox.ui.playTimeSummary
import dev.hoboware.boopbox.ui.soundSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentMenuTest {
    @Test
    fun everyPartHasItsOwnTitleAndTag() {
        assertEquals(Part.entries.size, Part.entries.map { it.title }.toSet().size)
        assertEquals(Part.entries.size, Part.entries.map { it.tag }.toSet().size)
    }

    @Test
    fun summariesSayWhatIsSet() {
        assertEquals("No time limit", playTimeSummary(0, moon = true))
        assertEquals("20 min, then colours fade", playTimeSummary(20, moon = false))
        assertEquals("10 min, then a sleepy moon", playTimeSummary(10, moon = true))
        assertEquals("Soft sounds, voice on, vibration off", soundSummary(Prefs.SOUND_SOFT, voice = true, vibration = false))
        assertEquals("12 of 18 shown, 5 a day", boardsSummary(12, 18, 5))
        assertEquals("18 of 18 shown, all every day", boardsSummary(18, 18, 0))
    }

    @Test
    fun toddlerHintPromisesNoTasks() {
        assertTrue(ageHint(Age.TODDLER).contains("never asks"))
        Age.entries.forEach { assertTrue(ageHint(it).isNotBlank()) }
    }
}
