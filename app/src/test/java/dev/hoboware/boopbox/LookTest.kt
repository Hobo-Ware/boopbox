package dev.hoboware.boopbox

import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LookTest {
    @Test
    fun eachDayNeverRepeatsYesterdayAndUsesEveryTheme() {
        val year = (20_000L..20_365L).map { Look.forDay(it) }
        year.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        assertEquals(Look.entries.toSet(), year.toSet())
    }

    @Test
    fun eachDayIsTheSameAllDay() {
        assertEquals(Look.forDay(20_400L), Look.of(Look.EACH_DAY, 20_400L))
        assertEquals(Look.CLAY, Look.of("clay", 20_400L))
        assertEquals(Look.FELT, Look.of("ocean", 20_400L))
    }
}
