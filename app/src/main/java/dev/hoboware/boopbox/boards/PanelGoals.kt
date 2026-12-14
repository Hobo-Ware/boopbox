package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import kotlin.random.Random

internal enum class Control { LAMP, LIGHTS, FAN, MIX }

internal data class PanelView(val lampOn: Boolean, val fanOn: Boolean, val lights: Int, val mix: List<Boolean>)

internal sealed interface PanelGoal {
    fun metBy(view: PanelView): Boolean

    data class Lamp(val on: Boolean) : PanelGoal {
        override fun metBy(view: PanelView) = view.lampOn == on
    }

    data class Fan(val on: Boolean) : PanelGoal {
        override fun metBy(view: PanelView) = view.fanOn == on
    }

    data class Lights(val count: Int) : PanelGoal {
        override fun metBy(view: PanelView) = view.lights == count
    }

    data class Mix(val buttons: List<Boolean>) : PanelGoal {
        override fun metBy(view: PanelView) = view.mix == buttons
    }
}

private val oneButton = listOf(listOf(true, false, false), listOf(false, true, false), listOf(false, false, true))
private val twoButtons = listOf(listOf(true, true, false), listOf(false, true, true), listOf(true, false, true))

internal fun panelCrossed(level: Int) = level == 5

internal fun panelCovered(level: Int) = level >= 6

internal fun panelGoals(level: Int, now: PanelView, rng: Random): List<PanelGoal> {
    val lamp = PanelGoal.Lamp(!now.lampOn)
    val fan = PanelGoal.Fan(!now.fanOn)
    val lights = PanelGoal.Lights((1..LIGHTS).filter { it != now.lights }.random(rng))
    val colours = if (level <= Climb.SWITCHES.toddlerTop) oneButton else twoButtons
    val mix = PanelGoal.Mix(colours.filter { it != now.mix }.random(rng))
    return when (level) {
        2 -> listOf(lamp, fan, mix).shuffled(rng).take(1)
        3 -> listOf(lamp, fan, mix).shuffled(rng).take(2)
        4 -> listOf(lamp, lights, fan, mix)
        5 -> listOf(lamp, fan)
        else -> listOf(lamp, lights, fan, mix).shuffled(rng).take(2)
    }
}

internal fun panelOutcome(looks: Int) = when (looks) {
    0, 1 -> Outcome.GOOD
    2, 3 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private val cardCream = Color(0xFFFFF8EE)
private val matchGreen = Color(0xFF5DAE6B)
private val coverBrown = Color(0xFFD9C7AE)
private const val STILL_FAN_TILT = 20f

private fun DrawScope.drawGoal(goal: PanelGoal) {
    val r = size.minDimension / 2f
    when (goal) {
        is PanelGoal.Lamp -> {
            drawLampGlow(center, r, if (goal.on) 1f else 0f)
            Art["lamp"]?.let { drawSprite(it, center, r * 1.6f, alpha = if (goal.on) 1f else 0.55f, shadow = false) }
        }
        is PanelGoal.Fan -> {
            drawFan(center, r * 0.66f, STILL_FAN_TILT)
            if (goal.on) {
                listOf(0f, 180f).forEach { start ->
                    drawArc(matchGreen, start, 110f, useCenter = false, topLeft = center - Offset(r * 0.92f, r * 0.92f), size = size * 0.92f, style = Stroke(r * 0.1f))
                }
            }
        }
        is PanelGoal.Lights -> repeat(LIGHTS) { i ->
            val step = size.height / LIGHTS
            drawFeltCircle(if (i < goal.count) lightColors[i] else Color(0xFFE4D6BF), step * 0.46f, Offset(center.x, size.height - step * (i + 0.5f)))
        }
        is PanelGoal.Mix -> drawFeltCircle(mix(goal.buttons), r * 0.7f, center)
    }
}

@Composable
internal fun GoalCard(goals: List<PanelGoal>, now: PanelView, covered: Boolean, showsMatches: Boolean, onTouch: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cardCream.copy(alpha = if (goals.isEmpty()) 0.35f else 1f))
            .onEachDown { onTouch() },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        goals.forEach { goal ->
            val matched = showsMatches && goal.metBy(now)
            Canvas(Modifier.size(96.dp)) {
                if (matched) drawRoundRect(matchGreen, cornerRadius = CornerRadius(20.dp.toPx()), style = Stroke(5.dp.toPx()))
                if (covered) drawFeltCircle(coverBrown, size.minDimension * 0.34f, center) else inset(size.minDimension * if (goal is PanelGoal.Lights) 0.06f else 0.12f) { drawGoal(goal) }
            }
        }
    }
}
