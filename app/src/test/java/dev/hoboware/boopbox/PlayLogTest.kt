package dev.hoboware.boopbox

import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.OpenVisit
import dev.hoboware.boopbox.play.Visit
import dev.hoboware.boopbox.play.playTotals
import dev.hoboware.boopbox.play.toLine
import dev.hoboware.boopbox.play.visitOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PlayLogTest {
    private val morning = LocalDateTime.of(2026, 1, 10, 9, 30, 0)

    private fun visit(board: String, seconds: Int, daysAgo: Long = 0) =
        Visit(morning.minusDays(daysAgo), board, "toddler", 1, seconds, 10)

    private fun open(now: Long) = OpenVisit("fishing", Age.TODDLER, 2, morning, lastTouchAt = now)

    @Test
    fun aVisitSurvivesBeingWrittenAndRead() {
        listOf(visit("fishing", 42), visit("doodle", 7).copy(level = null)).forEach { assertEquals(it, visitOf(it.toLine())) }
    }

    @Test
    fun brokenLinesAreSkipped() {
        listOf("", "fishing", "soon,fishing,toddler,1,42,10", "2026-01-10T09:30,fishing,toddler,1,long,10").forEach { assertNull(it, visitOf(it)) }
    }

    @Test
    fun aPhoneLeftLyingOpenAddsNoPlayTime() {
        val played = open(0L).touched(3_000L, newTouch = true).touched(53_000L, newTouch = true).closed()
        assertEquals(11, played.seconds)
        assertEquals(3, played.touches)
    }

    @Test
    fun draggingAddsTimeButNotTouches() {
        val played = open(0L).touched(1_000L, newTouch = false).touched(2_000L, newTouch = false).closed()
        assertEquals(2, played.seconds)
        assertEquals(1, played.touches)
    }

    @Test
    fun anotherGameOrALongBreakStartsANewVisit() {
        assertTrue(open(0L).continues("fishing", Age.TODDLER, 30_000L))
        assertFalse(open(0L).continues("count", Age.TODDLER, 1_000L))
        assertFalse(open(0L).continues("fishing", Age.PRESCHOOL, 1_000L))
        assertFalse(open(0L).continues("fishing", Age.TODDLER, 60_000L))
    }

    @Test
    fun theMostPlayedGameComesFirst() {
        val totals = playTotals(listOf(visit("count", 60), visit("fishing", 50), visit("fishing", 90, daysAgo = 1), visit("puzzle", 2)))
        assertEquals(listOf("fishing", "count"), totals.map { it.board })
        assertEquals(listOf(140, 2, 90, 2), totals.first().let { listOf(it.seconds, it.visits, it.longest, it.days) })
    }

    @Test
    fun onlyVisitsInsideThePeriodCount() {
        val visits = listOf(visit("count", 60), visit("fishing", 500, daysAgo = 7))
        assertEquals(listOf("count"), playTotals(visits, LocalDate.of(2026, 1, 4)).map { it.board })
    }
}
