package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.FloaterKind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.BAR_SPACE
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawFilling
import dev.hoboware.boopbox.ui.drawSoftShadow
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.underTheBar
import kotlin.math.roundToInt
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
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

internal val band = listOf("elephant", "cow", "lion", "pig", "dog", "cat", "frog", "chick")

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
private const val HINT_GLOW = 1f
private const val STAGE = "peek_forest"
private const val DANCE_MS = 520
private const val WAVE_GAP_MS = 70L

private class Dancer {
    val hop = Animatable(0f)
    val lean = Animatable(0f)
    var side = 1f
}

@Composable
fun MusicBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val wiggles = remember { barColors.map { Animatable(0f) } }
    val glow = remember { barColors.map { Animatable(0f) } }
    val dancers = remember { band.map { Dancer() } }
    val beat = remember { Animatable(0f) }
    val place = rememberPlace(STAGE, LocalLook.current.id)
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

    fun dance(bar: Int) {
        val dancer = dancers[bar]
        dancer.side = -dancer.side
        scope.launch {
            dancer.hop.snapTo(0f)
            dancer.hop.animateTo(1f, tween(DANCE_MS, easing = LinearEasing))
        }
        scope.launch {
            dancer.lean.snapTo(dancer.side)
            dancer.lean.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 120f))
        }
        scope.launch {
            beat.snapTo(1f)
            beat.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 300f))
        }
    }

    fun ring(bar: Int) {
        toys.sounds.play("xylo_${bar + 1}")
        scope.wiggle(wiggles[bar])
        scope.wiggle(glow[bar])
        dance(bar)
    }

    fun everyoneDances() = scope.launch {
        repeat(2) {
            band.indices.forEach { bar ->
                dance(bar)
                delay(WAVE_GAP_MS)
            }
            delay(DANCE_MS.toLong())
        }
    }

    fun playTune(afterMs: Long) {
        demoing = true
        heard = 0
        demo?.cancel()
        demo = scope.launch {
            delay(afterMs)
            tune.forEach { bar ->
                if (plan.lit) ring(bar) else toys.sounds.play("xylo_${bar + 1}")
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
        everyoneDances()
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
        everyoneDances()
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
                floaters.burst(Offset(at.x, slot * (barColors.size - 1 - bar) + slot / 2), noteWhite, FloaterKind.NOTE, count = 1)
                ring(bar)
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
    Box(Modifier.underTheBar()) {
        Canvas(Modifier.fillMaxSize()) { place?.let { drawFilling(it, Rect(Offset.Zero, size)) } }
        Canvas(Modifier.fillMaxSize().padding(bottom = BAR_SPACE).padding(horizontal = 6.dp).padding(top = 26.dp, bottom = 8.dp).onSizeChanged { area = it }.fingers(area, handler)) {
            drawXylophone(wiggles.map { it.value }, glow.mapIndexed { i, g -> if (i == hintBar) maxOf(g.value, pulse.value * HINT_GLOW) else g.value })
            band.indices.reversed().forEach { bar -> drawDancer(bar, dancers[bar], beat.value, if (bar == hintBar) pulse.value else 0f) }
            drawFloaters(floaters, size.height / barColors.size * 1.35f)
        }
    }
}

private fun barWidth(bar: Int) = 0.62f + 0.3f * (1f - bar / (barColors.size - 1f))

internal fun danceSide(bar: Int) = if (bar % 2 == 0) -1f else 1f

private val noteWhite = Color(0xFFFFFDF2)
private val glowWarm = Color(0xFFFFE89A)
private val barTints = barColors.map(::lit)
private val litTints = barColors.map { lit(Color((it.red * 1.18f + 0.1f).coerceAtMost(1f), (it.green * 1.18f + 0.1f).coerceAtMost(1f), (it.blue * 1.18f + 0.1f).coerceAtMost(1f))) }

private fun DrawScope.drawDancer(bar: Int, dancer: Dancer, beat: Float, asks: Float) {
    val image = Art[band[bar]] ?: return
    val slot = size.height / barColors.size
    val row = barColors.size - 1 - bar
    val box = slot * (1.0f - bar * 0.025f)
    val x = size.width / 2 + danceSide(bar) * (size.width * barWidth(bar) / 2 - box * 0.66f)
    val hop = hopPose(dancer.hop.value, 0.42f)
    drawStanding(
        image, Offset(x, slot * (row + 0.80f)), box,
        Pose(lift = hop.lift + asks * 0.14f, squash = hop.squash + beat * 0.05f, tilt = dancer.lean.value * 13f),
        shadow = 0.5f,
    )
}

internal fun DrawScope.drawXylophone(wiggles: List<Float>, glow: List<Float>) {
    val slot = size.height / barColors.size
    val rail = Color(0xFF8A5A3B)
    listOf(-1f, 1f).forEach { side ->
        val top = Offset(size.width * (0.5f + side * 0.27f), slot * 0.1f)
        val foot = Offset(size.width * (0.5f + side * 0.36f), size.height - slot * 0.1f)
        drawLine(Color.Black.copy(alpha = 0.18f), top + Offset(0f, 8f), foot + Offset(0f, 10f), 20.dp.toPx(), StrokeCap.Round)
        drawLine(rail, top, foot, 18.dp.toPx(), StrokeCap.Round)
        drawLine(lerp(rail, Color.White, 0.18f), top - Offset(3.dp.toPx(), 0f), foot - Offset(3.dp.toPx(), 0f), 4.dp.toPx(), StrokeCap.Round)
    }
    val image = Art["music_bar"] ?: return
    barColors.indices.forEach { bar ->
        val center = Offset(size.width / 2, slot * (barColors.size - 1 - bar) + slot / 2)
        val light = glow[bar].coerceIn(0f, 1f)
        val shown = Size(size.width * barWidth(bar), slot * 0.78f) * (1f + light * 0.05f)
        val from = IntOffset((center.x - shown.width / 2).roundToInt(), (center.y - shown.height / 2).roundToInt())
        val to = IntSize(shown.width.roundToInt(), shown.height.roundToInt())
        rotate(wiggles[bar] * 2.2f, center) {
            drawSoftShadow(center + Offset(0f, shown.height * 0.32f), shown.width * 1.04f, shown.height * 0.9f, 0.4f)
            if (light > 0f) {
                val rim = 7.dp.toPx()
                drawRoundRect(glowWarm.copy(alpha = light), Offset(from.x - rim, from.y - rim), Size(shown.width + rim * 2, shown.height + rim * 2), CornerRadius(shown.height / 2 + rim))
            }
            drawImage(image, dstOffset = from, dstSize = to, colorFilter = barTints[bar], filterQuality = FilterQuality.Medium)
            if (light > 0f) drawImage(image, dstOffset = from, dstSize = to, alpha = light, colorFilter = litTints[bar], filterQuality = FilterQuality.Medium)
        }
    }
}
