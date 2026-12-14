package dev.hoboware.boopbox.boards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import kotlinx.coroutines.delay
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Plate = Color(0xFFFFF6E8)
private val Warm = Color(0xFFFFD36B)

private class PanelState {
    var lampUp by mutableStateOf(false)
    var knob by mutableFloatStateOf(0f)
    var slide by mutableFloatStateOf(0f)
    var lit by mutableIntStateOf(0)
    val mix = mutableStateListOf(false, false, false)
    var crossed by mutableStateOf(false)
    val used = mutableStateListOf<Control>()

    val lampOn get() = if (crossed) knob > KNOB_TURN / 2 else lampUp
    val fanSpeed get() = when {
        !crossed -> knob / KNOB_TURN
        lampUp -> CROSSED_FAN_SPEED
        else -> 0f
    }
    val view get() = PanelView(lampOn = lampOn, fanOn = fanSpeed > FAN_TURNS, lights = lit, mix = mix.toList())

    fun use(control: Control) {
        if (control !in used) used.add(control)
    }
}

private const val KNOB_TURN = 270f
private const val CROSSED_FAN_SPEED = 0.7f
private const val FAN_TURNS = 0.12f
private const val STEADY_MS = 600L
private const val SHOW_CARD_MS = 3_200L
private const val SOLVED_MS = 2_000L

@Composable
fun SwitchBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val climber = rememberClimber(Climb.SWITCHES)
    val panel = remember { PanelState() }
    var goals by remember { mutableStateOf(emptyList<PanelGoal>()) }
    var solved by remember { mutableStateOf(false) }
    var covers by remember { mutableStateOf(false) }
    var covered by remember { mutableStateOf(false) }
    var looks by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) { onDispose { toys.buzz.stop() } }
    val invite = rememberInvite(enabled = climber.level > 1, ready = { !solved }) {
        panel.crossed = panelCrossed(climber.level)
        covers = panelCovered(climber.level)
        goals = panelGoals(climber.level, panel.view, Random)
        looks = 1
    }
    LaunchedEffect(invite.open) { if (!invite.open && !solved) panel.crossed = false }
    LaunchedEffect(looks, invite.open) {
        covered = false
        if (!invite.open || !covers) return@LaunchedEffect
        delay(SHOW_CARD_MS)
        covered = true
    }
    LaunchedEffect(panel.view, invite.open) {
        if (!invite.open) return@LaunchedEffect
        invite.moved()
        delay(STEADY_MS)
        if (goals.any { !it.metBy(panel.view) }) return@LaunchedEffect
        solved = true
        invite.close()
        toys.sounds.play("chime", volume = 0.6f)
        toys.cheer(afterMs = 300)
        scope.launch {
            delay(SOLVED_MS)
            climber.finish(panelOutcome(looks))
            solved = false
            panel.crossed = false
        }
    }
    LaunchedEffect(panel.used.size) {
        if (climber.level > 1 || panel.used.size < Control.entries.size) return@LaunchedEffect
        panel.used.clear()
        climber.finish(Outcome.GOOD)
    }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (climber.level > 1) {
            GoalCard(goals.takeIf { invite.open || solved }.orEmpty(), panel.view, covered && !solved, showsMatches = !covers || solved) {
                if (covered) looks++
                toys.buzz.play(Feel.SOFT)
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel(Modifier.weight(1f)) { LampSwitch(panel) }
            Panel(Modifier.weight(1f)) { LightSlider(panel) }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel(Modifier.weight(1f)) { FanKnob(panel) }
            Panel(Modifier.weight(1f)) { ColourMixer(panel) }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxHeight()
            .padding(2.dp),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawFeltRoundRect(Plate, Offset.Zero, size, 24.dp.toPx(), 0.45f)
            val dot = 4.dp.toPx()
            val inset = 14.dp.toPx()
            listOf(Offset(inset, inset), Offset(size.width - inset, inset), Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset)).forEach {
                drawCircle(Color(0xFFD8C7AE), dot, it)
            }
        }
        content()
    }
}

@Composable
private fun LampSwitch(panel: PanelState) {
    val toys = LocalToys.current
    val flip by animateFloatAsState(if (panel.lampUp) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "flip")
    val glow by animateFloatAsState(if (panel.lampOn) 1f else 0f, tween(260), label = "glow")
    val bob = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Canvas(
        Modifier.fillMaxSize().onEachDown {
            panel.lampUp = !panel.lampUp
            panel.use(Control.LAMP)
            scope.hop(bob)
            toys.sounds.play(if (panel.lampUp) "switch_on" else "switch_off")
            toys.buzz.play(if (panel.lampUp) Feel.CLICK_ON else Feel.CLICK_OFF)
        },
    ) {
        val lampAt = Offset(center.x, size.height * 0.36f)
        drawLampGlow(lampAt, size.minDimension * 0.5f, glow)
        val lamp = Art["lamp"]
        if (lamp != null) {
            drawSprite(lamp, lampAt, size.minDimension * 0.78f, lift = bob.value * 0.4f)
        } else {
            drawFeltCircle(lerp(Color(0xFFE8E0D2), Warm, glow), size.minDimension * 0.17f, lampAt)
        }
        drawToggle(Offset(center.x, size.height * 0.76f), size.minDimension * 0.2f, flip)
    }
}

internal fun DrawScope.drawLampGlow(at: Offset, radius: Float, glow: Float) {
    if (glow <= 0f) return
    drawCircle(Brush.radialGradient(listOf(Warm.copy(alpha = 0.75f * glow), Warm.copy(alpha = 0f)), at, radius.coerceAtLeast(1f)), radius, at)
}

private fun DrawScope.drawToggle(at: Offset, r: Float, flip: Float) {
    val plate = Size(r * 1.5f, r * 2.2f)
    drawFeltRoundRect(Color(0xFFEDE1CC), Offset(at.x - plate.width / 2, at.y - plate.height / 2), plate, r * 0.4f)
    val lever = Size(r * 0.8f, r * 1.1f)
    val y = at.y + (0.5f - flip) * r * 0.9f - lever.height / 2
    drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.15f), Offset(at.x - lever.width / 2, y + r * 0.12f), lever, CornerRadius(r * 0.3f))
    drawFeltRoundRect(lerp(Color(0xFFB9AE9C), Color(0xFF5DAE6B), flip), Offset(at.x - lever.width / 2, y), lever, r * 0.3f)
}

internal const val LIGHTS = 6
internal val lightColors = listOf(
    Color(0xFFE2553F), Color(0xFFF08A3C), Color(0xFFF2C14B), Color(0xFF8CC269), Color(0xFF4FAE9C), Color(0xFF5B9BD5),
)

@Composable
private fun LightSlider(panel: PanelState) {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    val pops = remember { List(LIGHTS) { Animatable(0f) } }
    val scope = rememberCoroutineScope()
    fun setFrom(y: Float) {
        if (area.height == 0) return
        val top = area.height * 0.12f
        val bottom = area.height * 0.88f
        panel.slide = ((bottom - y) / (bottom - top)).coerceIn(0f, 1f)
        val n = (panel.slide * LIGHTS + 0.15f).toInt().coerceIn(0, LIGHTS)
        if (n != panel.lit) {
            if (n > panel.lit) {
                scope.wiggle(pops[n - 1])
                toys.sounds.play("plink_${n + 2}", volume = 0.6f)
            } else {
                toys.sounds.play("plink_${n + 1}", volume = 0.4f, rate = 0.8f)
            }
            toys.buzz.pulse(18L + n * 6L)
            panel.lit = n
            panel.use(Control.LIGHTS)
        }
    }
    val handler = remember(area) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) { setFrom(at.y); toys.buzz.play(Feel.TAP) }
            override fun move(id: PointerId, at: Offset) = setFrom(at.y)
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val top = size.height * 0.12f
        val bottom = size.height * 0.88f
        val trackX = size.width * 0.3f
        val track = Size(size.width * 0.12f, bottom - top)
        drawFeltRoundRect(Color(0xFFE4D6BF), Offset(trackX - track.width / 2, top), track, track.width / 2)
        val knobY = bottom - panel.slide * (bottom - top)
        drawFeltRoundRect(Color(0xFFF2C14B), Offset(trackX - track.width / 2, knobY), Size(track.width, bottom - knobY), track.width / 2)
        drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.15f), size.width * 0.13f, Offset(trackX, knobY + 6f))
        drawFeltCircle(Color(0xFFE2553F), size.width * 0.13f, Offset(trackX, knobY))
        val lightX = size.width * 0.7f
        val step = (bottom - top) / LIGHTS
        repeat(LIGHTS) { i ->
            val c = Offset(lightX, bottom - step * (i + 0.5f))
            val on = i < panel.lit
            val r = step * 0.36f * (1f + pops[i].value * 0.25f)
            if (on) drawCircle(lightColors[i].copy(alpha = 0.3f), r * 1.6f, c)
            drawFeltCircle(if (on) lightColors[i] else Color(0xFFE4D6BF), r, c)
        }
    }
}

internal fun DrawScope.drawFan(fanAt: Offset, blade: Float, spin: Float) {
    rotate(spin, fanAt) {
        listOf(Color(0xFF5B9BD5), Color(0xFF8CC269), Color(0xFFF2C14B), Color(0xFFE07AA0)).forEachIndexed { i, c ->
            val a = Math.toRadians(i * 90.0)
            val tip = Offset(fanAt.x + (cos(a) * blade).toFloat(), fanAt.y + (sin(a) * blade).toFloat())
            drawFeltCircle(c, blade * 0.42f, Offset((fanAt.x + tip.x) / 2f + (cos(a) * blade * 0.1f).toFloat(), (fanAt.y + tip.y) / 2f + (sin(a) * blade * 0.1f).toFloat()))
        }
    }
    drawFeltCircle(Color(0xFFEDE1CC), blade * 0.22f, fanAt)
}

@Composable
private fun FanKnob(panel: PanelState) {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var spin by remember { mutableFloatStateOf(0f) }
    val handler = remember(area) {
        object : Fingers {
            var lastAngle = Float.NaN
            var ticks = 0f
            fun angleOf(at: Offset): Float {
                val c = Offset(area.width / 2f, area.height * 0.74f)
                return Math.toDegrees(atan2((at.y - c.y).toDouble(), (at.x - c.x).toDouble())).toFloat()
            }
            override fun down(id: PointerId, at: Offset) {
                lastAngle = angleOf(at)
                toys.buzz.play(Feel.TAP)
            }
            override fun move(id: PointerId, at: Offset) {
                val a = angleOf(at)
                if (lastAngle.isNaN()) { lastAngle = a; return }
                var d = a - lastAngle
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                lastAngle = a
                panel.knob = (panel.knob + d).coerceIn(0f, KNOB_TURN)
                panel.use(Control.FAN)
                ticks += kotlin.math.abs(d)
                if (ticks > 30f) {
                    ticks = 0f
                    toys.buzz.pulse(14)
                    toys.sounds.play("tok", volume = 0.35f, rate = 0.8f + panel.knob / KNOB_TURN * 0.6f)
                }
            }
            override fun up(id: PointerId) { lastAngle = Float.NaN }
        }
    }
    LaunchedEffect(Unit) {
        var previous = 0L
        while (true) {
            withFrameMillis { ms ->
                val dt = if (previous == 0L) 0f else (ms - previous) / 1000f
                previous = ms
                if (panel.fanSpeed > 0.01f) spin = (spin + panel.fanSpeed * 900f * dt) % 360f
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val fanAt = Offset(center.x, size.height * 0.32f)
        val blade = size.minDimension * 0.24f
        drawFan(fanAt, blade, spin)
        val knobAt = Offset(center.x, size.height * 0.74f)
        val kr = size.minDimension * 0.19f
        repeat(10) { k ->
            val a = Math.toRadians(135.0 + k * 30.0)
            val on = k * 30f <= panel.knob
            drawCircle(if (on) Color(0xFF5DAE6B) else Color(0xFFD8C7AE), kr * 0.09f, Offset(knobAt.x + (cos(a) * kr * 1.32f).toFloat(), knobAt.y + (sin(a) * kr * 1.32f).toFloat()))
        }
        drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.15f), kr, knobAt + Offset(0f, 6f))
        drawFeltCircle(Color(0xFF7D79C9), kr, knobAt)
        val pointer = Math.toRadians(135.0 + panel.knob)
        drawLine(Color.White, knobAt, Offset(knobAt.x + (cos(pointer) * kr * 0.75f).toFloat(), knobAt.y + (sin(pointer) * kr * 0.75f).toFloat()), kr * 0.18f, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

private val mixButtons = listOf(Color(0xFFE2553F), Color(0xFFF2C94C), Color(0xFF4A86C8))

internal fun mix(on: List<Boolean>): Color {
    val (r, y, b) = on
    return when {
        r && y && b -> Color(0xFF8A6A4A)
        r && y -> Color(0xFFF08A3C)
        y && b -> Color(0xFF5FAE5A)
        r && b -> Color(0xFF8E5BB8)
        r -> mixButtons[0]
        y -> mixButtons[1]
        b -> mixButtons[2]
        else -> Color(0xFFE8E0D2)
    }
}

@Composable
private fun ColourMixer(panel: PanelState) {
    val toys = LocalToys.current
    val on = panel.mix
    val bulb by animateColorAsState(mix(on), tween(350), label = "mix")
    val pops = remember { List(3) { Animatable(0f) } }
    val bulbHop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(IntSize.Zero) }
    Canvas(
        Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown { at ->
            val i = ((at.x / area.width) * 3).toInt().coerceIn(0, 2)
            if (at.y > area.height * 0.55f) {
                on[i] = !on[i]
                panel.use(Control.MIX)
                scope.wiggle(pops[i])
                scope.hop(bulbHop)
                toys.sounds.play(if (on[i]) "switch_on" else "switch_off", rate = 0.9f + i * 0.12f)
                toys.buzz.play(if (on[i]) Feel.CLICK_ON else Feel.CLICK_OFF)
            } else {
                scope.launch { bulbHop.snapTo(0f) }
                scope.hop(bulbHop)
                toys.buzz.play(Feel.SOFT)
            }
        },
    ) {
        val bulbAt = Offset(center.x, size.height * 0.3f - bulbHop.value * size.height * 0.04f)
        val r = size.minDimension * 0.2f
        if (on.any { it }) drawCircle(bulb.copy(alpha = 0.3f), r * 1.7f, bulbAt)
        drawFeltCircle(bulb, r, bulbAt)
        drawCircle(Color.White.copy(alpha = 0.5f), r * 0.22f, Offset(bulbAt.x - r * 0.35f, bulbAt.y - r * 0.35f))
        mixButtons.forEachIndexed { i, c ->
            val at = Offset(size.width * (i + 0.5f) / 3f, size.height * 0.76f)
            val br = size.width / 3f * 0.34f * (1f + pops[i].value * 0.15f)
            drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.15f), br, at + Offset(0f, if (on[i]) 2f else 7f))
            drawFeltCircle(if (on[i]) c else lerp(c, Color.White, 0.3f), br, at + Offset(0f, if (on[i]) 4f else 0f))
            if (!on[i]) drawCircle(lerp(c, Color.Black, 0.25f), br, at, style = androidx.compose.ui.graphics.drawscope.Stroke(br * 0.08f))
            if (on[i]) drawCircle(Color.White.copy(alpha = 0.8f), br * 0.2f, at + Offset(0f, 4f))
        }
    }
}
