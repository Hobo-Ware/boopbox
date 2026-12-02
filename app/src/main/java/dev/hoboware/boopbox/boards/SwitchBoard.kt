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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
fun SwitchBoard() {
    val toys = LocalToys.current
    DisposableEffect(Unit) { onDispose { toys.buzz.stop() } }
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel(Modifier.weight(1f)) { LampSwitch() }
            Panel(Modifier.weight(1f)) { LightSlider() }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel(Modifier.weight(1f)) { FanKnob() }
            Panel(Modifier.weight(1f)) { ColourMixer() }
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
private fun LampSwitch() {
    val toys = LocalToys.current
    var on by remember { mutableStateOf(false) }
    val flip by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "flip")
    val glow by animateFloatAsState(if (on) 1f else 0f, tween(260), label = "glow")
    val bob = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Canvas(
        Modifier.fillMaxSize().onEachDown {
            on = !on
            scope.hop(bob)
            toys.sounds.play(if (on) "switch_on" else "switch_off")
            toys.buzz.play(if (on) Feel.CLICK_ON else Feel.CLICK_OFF)
        },
    ) {
        val lampAt = Offset(center.x, size.height * 0.36f)
        if (glow > 0f) {
            drawCircle(
                Brush.radialGradient(listOf(Warm.copy(alpha = 0.75f * glow), Warm.copy(alpha = 0f)), lampAt, (size.minDimension * 0.5f).coerceAtLeast(1f)),
                size.minDimension * 0.5f, lampAt,
            )
        }
        val lamp = Art["lamp"]
        if (lamp != null) {
            drawSprite(lamp, lampAt, size.minDimension * 0.78f, lift = bob.value * 0.4f)
        } else {
            drawFeltCircle(lerp(Color(0xFFE8E0D2), Warm, glow), size.minDimension * 0.17f, lampAt)
        }
        drawToggle(Offset(center.x, size.height * 0.76f), size.minDimension * 0.2f, flip)
    }
}

private fun DrawScope.drawToggle(at: Offset, r: Float, flip: Float) {
    val plate = Size(r * 1.5f, r * 2.2f)
    drawFeltRoundRect(Color(0xFFEDE1CC), Offset(at.x - plate.width / 2, at.y - plate.height / 2), plate, r * 0.4f)
    val lever = Size(r * 0.8f, r * 1.1f)
    val y = at.y + (0.5f - flip) * r * 0.9f - lever.height / 2
    drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.15f), Offset(at.x - lever.width / 2, y + r * 0.12f), lever, CornerRadius(r * 0.3f))
    drawFeltRoundRect(lerp(Color(0xFFB9AE9C), Color(0xFF5DAE6B), flip), Offset(at.x - lever.width / 2, y), lever, r * 0.3f)
}

private const val LIGHTS = 6
private val lightColors = listOf(
    Color(0xFFE2553F), Color(0xFFF08A3C), Color(0xFFF2C14B), Color(0xFF8CC269), Color(0xFF4FAE9C), Color(0xFF5B9BD5),
)

internal fun lightTarget(level: Int, rng: Random, lit: Int): Int =
    (1..if (level == 1) 3 else LIGHTS).filter { it != lit }.random(rng)

internal fun lightOutlined(level: Int) = level < 3

@Composable
private fun LightSlider() {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var level by remember { mutableFloatStateOf(0f) }
    var lit by remember { mutableIntStateOf(0) }
    val pops = remember { List(LIGHTS) { Animatable(0f) } }
    val scope = rememberCoroutineScope()
    var target by remember { mutableIntStateOf(0) }
    var outlined by remember { mutableStateOf(false) }
    val challenges = rememberChallenges("switches", top = 3) { level ->
        target = lightTarget(level, Random, lit)
        outlined = lightOutlined(level)
        toys.sayLine("count_to_$target")
    }
    fun setFrom(y: Float) {
        if (area.height == 0) return
        val top = area.height * 0.12f
        val bottom = area.height * 0.88f
        level = ((bottom - y) / (bottom - top)).coerceIn(0f, 1f)
        val n = (level * LIGHTS + 0.15f).toInt().coerceIn(0, LIGHTS)
        if (n != lit) {
            if (n > lit) {
                scope.wiggle(pops[n - 1])
                toys.sounds.play("plink_${n + 2}", volume = 0.6f)
            } else {
                toys.sounds.play("plink_${n + 1}", volume = 0.4f, rate = 0.8f)
            }
            toys.buzz.pulse(18L + n * 6L)
            lit = n
        }
    }
    val handler = remember(area) {
        object : Fingers {
            val held = HashSet<PointerId>()
            override fun down(id: PointerId, at: Offset) { held += id; setFrom(at.y); toys.buzz.play(Feel.TAP) }
            override fun move(id: PointerId, at: Offset) = setFrom(at.y)
            override fun up(id: PointerId) {
                held -= id
                if (held.isNotEmpty() || !challenges.asking) return
                if (lit == target) challenges.right() else challenges.wrong()
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val top = size.height * 0.12f
        val bottom = size.height * 0.88f
        val trackX = size.width * 0.3f
        val track = Size(size.width * 0.12f, bottom - top)
        drawFeltRoundRect(Color(0xFFE4D6BF), Offset(trackX - track.width / 2, top), track, track.width / 2)
        val knobY = bottom - level * (bottom - top)
        drawFeltRoundRect(Color(0xFFF2C14B), Offset(trackX - track.width / 2, knobY), Size(track.width, bottom - knobY), track.width / 2)
        drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.15f), size.width * 0.13f, Offset(trackX, knobY + 6f))
        drawFeltCircle(Color(0xFFE2553F), size.width * 0.13f, Offset(trackX, knobY))
        val lightX = size.width * 0.7f
        val step = (bottom - top) / LIGHTS
        repeat(LIGHTS) { i ->
            val c = Offset(lightX, bottom - step * (i + 0.5f))
            val on = i < lit
            val r = step * 0.36f * (1f + pops[i].value * 0.25f)
            if (on) drawCircle(lightColors[i].copy(alpha = 0.3f), r * 1.6f, c)
            if (challenges.asking && outlined && i == target - 1) {
                drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.7f), r * 1.35f, c, style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
            }
            drawFeltCircle(if (on) lightColors[i] else Color(0xFFE4D6BF), r, c)
        }
    }
}

@Composable
private fun FanKnob() {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var knob by remember { mutableFloatStateOf(0f) }
    var spin by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }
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
                knob = (knob + d).coerceIn(0f, 270f)
                speed = knob / 270f
                ticks += kotlin.math.abs(d)
                if (ticks > 30f) {
                    ticks = 0f
                    toys.buzz.pulse(14)
                    toys.sounds.play("tok", volume = 0.35f, rate = 0.8f + speed * 0.6f)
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
                if (speed > 0.01f) spin = (spin + speed * 900f * dt) % 360f
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val fanAt = Offset(center.x, size.height * 0.32f)
        val blade = size.minDimension * 0.24f
        rotate(spin, fanAt) {
            listOf(Color(0xFF5B9BD5), Color(0xFF8CC269), Color(0xFFF2C14B), Color(0xFFE07AA0)).forEachIndexed { i, c ->
                val a = Math.toRadians(i * 90.0)
                val tip = Offset(fanAt.x + (cos(a) * blade).toFloat(), fanAt.y + (sin(a) * blade).toFloat())
                drawFeltCircle(c, blade * 0.42f, Offset((fanAt.x + tip.x) / 2f + (cos(a) * blade * 0.1f).toFloat(), (fanAt.y + tip.y) / 2f + (sin(a) * blade * 0.1f).toFloat()))
            }
        }
        drawFeltCircle(Color(0xFFEDE1CC), blade * 0.22f, fanAt)
        val knobAt = Offset(center.x, size.height * 0.74f)
        val kr = size.minDimension * 0.19f
        repeat(10) { k ->
            val a = Math.toRadians(135.0 + k * 30.0)
            val on = k * 30f <= knob
            drawCircle(if (on) Color(0xFF5DAE6B) else Color(0xFFD8C7AE), kr * 0.09f, Offset(knobAt.x + (cos(a) * kr * 1.32f).toFloat(), knobAt.y + (sin(a) * kr * 1.32f).toFloat()))
        }
        drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.15f), kr, knobAt + Offset(0f, 6f))
        drawFeltCircle(Color(0xFF7D79C9), kr, knobAt)
        val pointer = Math.toRadians(135.0 + knob)
        drawLine(Color.White, knobAt, Offset(knobAt.x + (cos(pointer) * kr * 0.75f).toFloat(), knobAt.y + (sin(pointer) * kr * 0.75f).toFloat()), kr * 0.18f, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

private val mixButtons = listOf(Color(0xFFE2553F), Color(0xFFF2C94C), Color(0xFF4A86C8))

private fun mix(on: List<Boolean>): Color {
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
private fun ColourMixer() {
    val toys = LocalToys.current
    val on = remember { mutableStateListOf(false, false, false) }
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
