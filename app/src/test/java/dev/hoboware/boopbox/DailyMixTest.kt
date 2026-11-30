package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.play.todaysBoards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyMixTest {
    private val all = Board.entries.toList()

    @Test
    fun allMeansEveryShownBoard() {
        assertEquals(all, todaysBoards(all, 0, day = 20000))
    }

    @Test
    fun picksTheChosenCountFromShownBoardsOnly() {
        val shown = all.drop(2)
        listOf(3, 5).forEach { n ->
            val today = todaysBoards(shown, n, day = 20000)
            assertEquals(n, today.size)
            assertTrue(shown.containsAll(today))
        }
    }

    @Test
    fun sameDaySameMix() {
        assertEquals(todaysBoards(all, 3, day = 20000), todaysBoards(all, 3, day = 20000))
    }

    @Test
    fun mixChangesAcrossDays() {
        val week = (20000L until 20007L).map { todaysBoards(all, 3, day = it).toSet() }.toSet()
        assertTrue(week.size > 1)
        assertNotEquals(todaysBoards(all, 5, day = 20000), todaysBoards(all, 5, day = 20001))
    }

    @Test
    fun fewerShownThanCountShowsThemAll() {
        val shown = all.take(2)
        assertEquals(shown, todaysBoards(shown, 5, day = 20000))
    }
}
