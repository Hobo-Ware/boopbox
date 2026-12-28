package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.BoardPlay
import dev.hoboware.boopbox.play.Prefs
import dev.hoboware.boopbox.ui.Part
import dev.hoboware.boopbox.ui.Period
import dev.hoboware.boopbox.ui.ageHint
import dev.hoboware.boopbox.ui.boardsSummary
import dev.hoboware.boopbox.ui.durationText
import dev.hoboware.boopbox.ui.playDetail
import dev.hoboware.boopbox.ui.playTimeSummary
import dev.hoboware.boopbox.ui.playsSummary
import dev.hoboware.boopbox.ui.soundSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ParentMenuTest {
    @Test
    fun everyPartHasItsOwnTitleAndTag() {
        assertEquals(Part.entries.size, Part.entries.map { it.title }.toSet().size)
        assertEquals(Part.entries.size, Part.entries.map { it.tag }.toSet().size)
    }

    @Test
    fun summariesSayWhatIsSet() {
        assertEquals("No time limit", playTimeSummary(0, moon = true, darkWhenLow = false))
        assertEquals("20 min, then colours fade", playTimeSummary(20, moon = false, darkWhenLow = false))
        assertEquals("10 min, then a sleepy moon", playTimeSummary(10, moon = true, darkWhenLow = false))
        assertEquals("No time limit, black when held low", playTimeSummary(0, moon = false, darkWhenLow = true))
        assertEquals("Soft sounds, voice on, vibration off", soundSummary(Prefs.SOUND_SOFT, voice = true, vibration = false))
        assertEquals("12 of 18 shown, 5 a day", boardsSummary(12, 18, 5))
        assertEquals("18 of 18 shown, all every day", boardsSummary(18, 18, 0))
    }

    @Test
    fun favouritesReadInPlainWords() {
        val fishing = BoardPlay("fishing", seconds = 2_520, visits = 1, longest = 45, days = 1)
        assertEquals("Last 7 days: Go fishing, 42 min", playsSummary(listOf(fishing)))
        assertEquals("Nothing played in the last 7 days", playsSummary(emptyList()))
        assertEquals("1 visit, longest 45 sec, on 1 day", playDetail(fishing))
        assertEquals("3 visits, longest 1 h 5 min, on 2 days", playDetail(BoardPlay("count", 7_200, 3, 3_900, 2)))
        assertEquals("2 h", durationText(7_200))
    }

    @Test
    fun aWeekIsTodayAndTheSixDaysBefore() {
        val today = LocalDate.of(2026, 1, 10)
        assertEquals(today, Period.TODAY.since(today))
        assertEquals(LocalDate.of(2026, 1, 4), Period.WEEK.since(today))
        assertEquals(null, Period.ALL.since(today))
    }

    @Test
    fun toddlerHintPromisesNoTasks() {
        assertTrue(ageHint(Age.TODDLER).contains("never asks"))
        Age.entries.forEach { assertTrue(ageHint(it).isNotBlank()) }
    }
}
