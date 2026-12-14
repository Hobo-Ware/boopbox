package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.PanelGoal
import dev.hoboware.boopbox.boards.PanelView
import dev.hoboware.boopbox.boards.panelCovered
import dev.hoboware.boopbox.boards.panelCrossed
import dev.hoboware.boopbox.boards.panelGoals
import dev.hoboware.boopbox.boards.panelOutcome
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SwitchBoardTest {
    private val off = PanelView(lampOn = false, fanOn = false, lights = 0, mix = listOf(false, false, false))
    private val busy = PanelView(lampOn = true, fanOn = true, lights = 4, mix = listOf(true, true, false))

    @Test
    fun goalsGrowFromOneToFour() {
        assertEquals(listOf(1, 2, 4, 2, 2), (2..6).map { panelGoals(it, off, Random(1)).size })
    }

    @Test
    fun noGoalIsAlreadyMet() {
        (2..Climb.SWITCHES.top).forEach { level ->
            listOf(off, busy).forEach { view ->
                repeat(100) { seed -> assertTrue(panelGoals(level, view, Random(seed)).none { it.metBy(view) }) }
            }
        }
    }

    @Test
    fun toddlersNeverMixColoursOrCountLights() {
        (2..Climb.SWITCHES.toddlerTop).forEach { level ->
            repeat(100) { seed ->
                val goals = panelGoals(level, off, Random(seed))
                assertTrue(goals.none { it is PanelGoal.Lights })
                assertTrue(goals.filterIsInstance<PanelGoal.Mix>().all { goal -> goal.buttons.count { it } == 1 })
            }
            assertFalse(panelCrossed(level) || panelCovered(level))
        }
    }

    @Test
    fun crossedWiresAskForTheTwoCrossedThings() {
        assertEquals(setOf(PanelGoal.Lamp(true), PanelGoal.Fan(true)), panelGoals(5, off, Random(1)).toSet())
        assertTrue(panelCrossed(5))
        assertTrue(panelCovered(6))
    }

    @Test
    fun lookingAgainIsAllowed() {
        assertEquals(listOf(Outcome.GOOD, Outcome.OKAY, Outcome.OKAY, Outcome.ROUGH), (1..4).map { panelOutcome(it) })
    }
}
