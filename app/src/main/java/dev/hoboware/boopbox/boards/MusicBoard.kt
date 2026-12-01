package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.FloaterKind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.wiggle
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val barColors = listOf(
    Color(0xFFE2553F), Color(0xFFF08A3C), Color(0xFFF2C14B), Color(0xFF8CC269),
    Color(0xFF4FAE9C), Color(0xFF5B9BD5), Color(0xFF7D79C9), Color(0xFFB36BB3),
)

internal class TunePlan(val length: Int, val reach: Int, val hint: Boolean, val lit: Boolean)

internal fun tunePlan(level: Int) = when (level) {
    1 -> TunePlan(2, 2, hint = true, lit = true)
    2 -> TunePlan(3, 3, hint = false, lit = true)
    3 -> TunePlan(4, 5, hint = false, lit = true)
    else -> TunePlan(4, barColors.lastIndex, hint = false, lit = false)
}

internal fun echoTune(level: Int, rng: Random): List<Int> {
    val plan = tunePlan(level)
    val tune = mutableListOf(rng.nextInt(barColors.size))
    while (tune.size < plan.length) {
        tune += barColors.indices.filter { it != tune.last() && abs(it - tune.last()) <= plan.reach }.random(rng)
    }
    return tune
}

@Composable
fun MusicBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val wiggles = remember { barColors.map { Animatable(0f) } }
    val glow = remember { barColors.map { Animatable(0f) } }
    val floaters = rememberFloaters()
    var tune by remember { mutableStateOf(emptyList<Int>()) }
    var tuneLevel by remember { mutableIntStateOf(1) }
    var round by remember { mutableIntStateOf(0) }
    var heard by remember { mutableIntStateOf(0) }
    var demoing by remember { mutableStateOf(false) }
    var demo by remember { mutableStateOf<Job?>(null) }
    val pulse = remember { Animatable(0f) }
    val challenges = rememberChallenges("music", top = 4) { level ->
        tune = echoTune(level, Random)
        tuneLevel = level
        round++
    }

    fun play(intro: String, afterMs: Long) {
        demoing = true
        heard = 0
        demo?.cancel()
        demo = scope.launch {
            delay(afterMs)
            toys.sayLine(intro)
            delay(1300)
            val lit = tunePlan(tuneLevel).lit
            tune.forEach { bar ->
                toys.sounds.play("xylo_${bar + 1}")
                if (lit) {
                    scope.wiggle(wiggles[bar])
                    scope.wiggle(glow[bar])
                }
                delay(650)
            }
            delay(250)
            toys.sayLine("tune_your_turn")
            Prompt.again = { if (challenges.asking) play("tune_listen", 0L) }
            demoing = false
        }
    }

    LaunchedEffect(round) { if (round > 0) play("tune_listen", 0L) }

    val hintBar = if (challenges.asking && !demoing && tunePlan(tuneLevel).hint) tune.getOrNull(heard) ?: -1 else -1
    LaunchedEffect(hintBar) {
        if (hintBar < 0) {
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            pulse.animateTo(1f, tween(600))
            pulse.animateTo(0.25f, tween(600))
        }
    }

    fun judge(bar: Int) {
        if (!challenges.asking || demoing) return
        if (bar == tune.getOrNull(heard)) {
            heard++
            if (heard == tune.size) {
                floaters.burst(Offset(area.width / 2f, area.height / 2f), Color(0xFFF2C14B), FloaterKind.NOTE, count = 5)
                challenges.right()
            }
        } else {
            challenges.wrong()
            play("tune_hint", 500L)
        }
    }

    fun barAt(y: Float): Int {
        if (area.height == 0) return -1
        return (y / area.height * barColors.size).toInt().takeIf { it in barColors.indices }?.let { barColors.size - 1 - it } ?: -1
    }
    val handler = remember(area) {
        object : Fingers {
            val on = HashMap<PointerId, Int>()
            fun strike(bar: Int, at: Offset) {
                val slot = area.height / barColors.size.toFloat()
                floaters.burst(Offset(at.x, slot * (barColors.size - 1 - bar) + slot / 2), barColors[bar], FloaterKind.NOTE, count = 1)
                toys.sounds.play("xylo_${bar + 1}")
                scope.wiggle(wiggles[bar])
                scope.wiggle(glow[bar])
                toys.buzz.pulse(15)
            }
            override fun down(id: PointerId, at: Offset) {
                val bar = barAt(at.y)
                on[id] = bar
                if (bar >= 0) {
                    strike(bar, at)
                    judge(bar)
                } else {
                    toys.buzz.play(Feel.SOFT)
                }
            }
            override fun move(id: PointerId, at: Offset) {
                val bar = barAt(at.y)
                if (bar != on[id]) {
                    on[id] = bar
                    if (bar >= 0) strike(bar, at)
                }
            }
            override fun up(id: PointerId) {
                on.remove(id)
            }
        }
    }
    Canvas(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp).onSizeChanged { area = it }.fingers(area, handler)) {
        drawXylophone(wiggles.map { it.value }, glow.mapIndexed { i, g -> if (i == hintBar) maxOf(g.value, pulse.value) else g.value })
        drawFloaters(floaters, size.height / barColors.size * 1.1f)
    }
}

internal fun DrawScope.drawXylophone(wiggles: List<Float>, glow: List<Float>) {
    val slot = size.height / barColors.size
    val railColor = Color(0xFF8A5A3B)
    drawLine(railColor, Offset(size.width * 0.2f, slot * 0.2f), Offset(size.width * 0.13f, size.height - slot * 0.2f), 14.dp.toPx(), StrokeCap.Round)
    drawLine(railColor, Offset(size.width * 0.8f, slot * 0.2f), Offset(size.width * 0.87f, size.height - slot * 0.2f), 14.dp.toPx(), StrokeCap.Round)
    barColors.indices.forEach { i ->
        val row = barColors.size - 1 - i
        val widthFraction = 0.62f + 0.3f * (i.toFloat() / (barColors.size - 1)).let { 1f - it }
        val w = size.width * widthFraction
        val h = slot * 0.74f
        val c = Offset(size.width / 2, slot * row + slot / 2)
        val tl = Offset(c.x - w / 2, c.y - h / 2)
        rotate(wiggles[i] * 2.2f, c) {
            drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.13f), tl + Offset(0f, h * 0.12f), Size(w, h), CornerRadius(h * 0.42f))
            drawFeltRoundRect(barColors[i], tl, Size(w, h), h * 0.42f, 0.6f)
            drawRoundRect(Color.White.copy(alpha = 0.35f * glow[i].coerceIn(0f, 1f)), tl, Size(w, h), CornerRadius(h * 0.42f))
            val inset = 5.dp.toPx()
            drawRoundRect(
                Color.White.copy(alpha = 0.55f),
                tl + Offset(inset, inset),
                Size(w - inset * 2, h - inset * 2),
                CornerRadius(h * 0.42f - inset),
                style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
            )
            listOf(tl.x + h * 0.5f, tl.x + w - h * 0.5f).forEach { x ->
                drawCircle(Color(0xFFDCC9A8), h * 0.13f, Offset(x, c.y))
                drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.25f), h * 0.13f, Offset(x, c.y), style = Stroke(1.dp.toPx()))
        }
        }
    }
}
