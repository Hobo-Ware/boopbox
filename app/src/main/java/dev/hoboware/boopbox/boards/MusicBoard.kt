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
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import androidx.compose.runtime.mutableStateListOf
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

internal enum class TuneGame { FREE, FOLLOW, COPY }

internal class TunePlan(val game: TuneGame, val length: Int = 0, val reach: Int = 0, val lit: Boolean = true)

internal fun tunePlan(level: Int) = when (level) {
    1 -> TunePlan(TuneGame.FREE)
    2, 3 -> TunePlan(TuneGame.FOLLOW)
    4 -> TunePlan(TuneGame.COPY, length = 2, reach = 2)
    5 -> TunePlan(TuneGame.COPY, length = 3, reach = 3)
    6 -> TunePlan(TuneGame.COPY, length = 4, reach = barColors.lastIndex)
    else -> TunePlan(TuneGame.COPY, length = 4, reach = 3, lit = false)
}

internal val shortSongs = listOf(
    listOf(0, 0, 4, 4, 5, 5, 4),
    listOf(2, 1, 0, 1, 2, 2, 2),
    listOf(0, 1, 2, 0, 0, 1, 2, 0),
)

internal val longSongs = listOf(
    listOf(0, 0, 4, 4, 5, 5, 4, 3, 3, 2, 2, 1, 1, 0),
    listOf(2, 2, 3, 4, 4, 3, 2, 1, 0, 0, 1, 2, 2, 1, 1),
    listOf(0, 1, 2, 0, 0, 1, 2, 0, 2, 3, 4, 2, 3, 4),
)

internal fun tuneFor(level: Int, previous: List<Int>, rng: Random): List<Int> = when (level) {
    1 -> emptyList()
    2 -> shortSongs.filter { it != previous }.random(rng)
    3 -> longSongs.filter { it != previous }.random(rng)
    else -> {
        val plan = tunePlan(level)
        generateSequence(rng.nextInt(barColors.size)) { last ->
            barColors.indices.filter { it != last && abs(it - last) <= plan.reach }.random(rng)
        }.take(plan.length).toList()
    }
}

internal fun tuneOutcome(plan: TunePlan, tune: List<Int>, misses: Int) = when (plan.game) {
    TuneGame.FREE -> Outcome.GOOD
    TuneGame.FOLLOW -> if (misses <= tune.size) Outcome.GOOD else Outcome.OKAY
    TuneGame.COPY -> when (misses) {
        0 -> Outcome.GOOD
        1, 2 -> Outcome.OKAY
        else -> Outcome.ROUGH
    }
}

private const val NOTE_GAP_MS = 650L
private const val HINT_GLOW = 2.2f

@Composable
fun MusicBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val wiggles = remember { barColors.map { Animatable(0f) } }
    val glow = remember { barColors.map { Animatable(0f) } }
    val floaters = rememberFloaters()
    val climber = rememberClimber(Climb.MUSIC)
    var tune by remember { mutableStateOf(emptyList<Int>()) }
    var plan by remember { mutableStateOf(tunePlan(1)) }
    var heard by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var demoing by remember { mutableStateOf(false) }
    var demo by remember { mutableStateOf<Job?>(null) }
    val struck = remember { mutableStateListOf<Int>() }
    val pulse = remember { Animatable(0f) }

    fun playTune(afterMs: Long) {
        demoing = true
        heard = 0
        demo?.cancel()
        demo = scope.launch {
            delay(afterMs)
            tune.forEach { bar ->
                toys.sounds.play("xylo_${bar + 1}")
                if (plan.lit) {
                    scope.wiggle(wiggles[bar])
                    scope.wiggle(glow[bar])
                }
                delay(NOTE_GAP_MS)
            }
            demoing = false
        }
    }

    val invite = rememberInvite(enabled = climber.level > 1) {
        plan = tunePlan(climber.level)
        tune = tuneFor(climber.level, tune, Random)
        heard = 0
        misses = 0
        if (plan.game == TuneGame.COPY) playTune(afterMs = 700L)
    }
    val hintBar = if (invite.open && plan.game == TuneGame.FOLLOW) tune.getOrNull(heard) ?: -1 else -1
    LaunchedEffect(hintBar, heard) {
        pulse.snapTo(0f)
        if (hintBar < 0) return@LaunchedEffect
        while (true) {
            pulse.animateTo(1f, tween(600))
            pulse.animateTo(0.25f, tween(600))
        }
    }

    fun judgeFree(bar: Int) {
        if (climber.level != 1) return
        if (bar !in struck) struck.add(bar)
        if (struck.size < barColors.size) return
        struck.clear()
        climber.finish(Outcome.GOOD)
    }

    fun judge(bar: Int) {
        judgeFree(bar)
        if (!invite.open || demoing) return
        invite.moved()
        if (bar != tune.getOrNull(heard)) {
            misses++
            if (plan.game == TuneGame.COPY) playTune(afterMs = 900L)
            return
        }
        heard++
        if (heard < tune.size) return
        floaters.burst(Offset(area.width / 2f, area.height / 2f), Color(0xFFF2C14B), FloaterKind.NOTE, count = 5)
        toys.cheer(afterMs = 500)
        invite.close()
        climber.finish(tuneOutcome(plan, tune, misses))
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
        drawXylophone(wiggles.map { it.value }, glow.mapIndexed { i, g -> if (i == hintBar) maxOf(g.value, pulse.value * HINT_GLOW) else g.value })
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
            drawRoundRect(Color.White.copy(alpha = (0.35f * glow[i]).coerceIn(0f, 0.8f)), tl, Size(w, h), CornerRadius(h * 0.42f))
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
