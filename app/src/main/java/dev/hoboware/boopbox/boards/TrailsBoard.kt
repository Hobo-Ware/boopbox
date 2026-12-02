package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.wiggle

import dev.hoboware.boopbox.ui.rememberFloaters

import dev.hoboware.boopbox.ui.drawFloaters

import dev.hoboware.boopbox.ui.FloaterKind

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.hop
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Composable
fun TrailsBoard() {
    val toys = LocalToys.current
    DisposableEffect(Unit) {
        onDispose {
            toys.buzz.stop()
            toys.sounds.stopLoop("bee_loop")
        }
    }
    Column(Modifier.fillMaxSize().padding(vertical = 6.dp)) {
        Box(Modifier.fillMaxWidth().weight(1f)) { BumpyRoad() }
        Box(Modifier.fillMaxWidth().weight(0.8f)) { Zipper() }
        Box(Modifier.fillMaxWidth().weight(1.2f)) { BeeMeadow() }
    }
}

private const val BUMPS = 3

private fun roadY(x: Float, w: Float, base: Float, amp: Float): Float {
    val phase = x / w * BUMPS * 2 * PI
    return base - amp * ((1 - cos(phase)) / 2).toFloat()
}

@Composable
private fun BumpyRoad() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(IntSize.Zero) }
    var carX by remember { mutableFloatStateOf(-1f) }
    val hopAnim = remember { Animatable(0f) }
    val handler = remember(area) {
        object : Fingers {
            var lastPeak = -1
            fun follow(x: Float) {
                if (area.width == 0) return
                val w = area.width.toFloat()
                val clamped = x.coerceIn(w * 0.08f, w * 0.92f)
                val peak = floor(clamped / w * BUMPS - 0.5f).toInt()
                if (carX >= 0f && peak != lastPeak) {
                    toys.buzz.pulse(30)
                    toys.sounds.play("bump", rate = 0.9f + peak * 0.05f)
                    scope.hop(hopAnim)
                }
                lastPeak = peak
                carX = clamped
            }
            override fun down(id: PointerId, at: Offset) {
                if (carX < 0f) carX = at.x
                lastPeak = floor(carX / area.width * BUMPS - 0.5f).toInt()
                toys.buzz.play(Feel.SOFT)
                follow(at.x)
            }
            override fun move(id: PointerId, at: Offset) = follow(at.x)
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val w = size.width
        val base = size.height * 0.9f
        val amp = size.height * 0.11f
        val hills = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            while (x <= w + 6f) { lineTo(x, roadY(x, w, base, amp)); x += 6f }
            lineTo(w, size.height)
            close()
        }
        drawFeltPath(hills, Color(0xFF7DB862), 0.5f)
        val stitch = Path().apply {
            var x = 0f
            moveTo(0f, roadY(0f, w, base, amp) + 9.dp.toPx())
            while (x <= w) { lineTo(x, roadY(x, w, base, amp) + 9.dp.toPx()); x += 6f }
        }
        drawPath(stitch, Color.White.copy(alpha = 0.55f), style = Stroke(1.8.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
        val car = Art["carside"] ?: return@Canvas
        val x = if (carX < 0f) w * 0.12f else carX
        val y = roadY(x, w, base, amp)
        val slope = (roadY(x + 4f, w, base, amp) - roadY(x - 4f, w, base, amp)) / 8f
        val box = size.height * 0.46f
        rotate((atan(slope) * 180 / PI).toFloat().coerceIn(-22f, 22f), Offset(x, y)) {
            drawSprite(car, Offset(x, y - box * 0.3f - hopAnim.value * box * 0.15f), box, shadow = false)
        }
    }
}

@Composable
private fun Zipper() {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var pull by remember { mutableFloatStateOf(0f) }
    val handler = remember(area) {
        object : Fingers {
            var lastTooth = 0
            var lastBuzz = 0L
            fun follow(x: Float) {
                if (area.width == 0) return
                val w = area.width.toFloat()
                pull = ((x - w * 0.08f) / (w * 0.84f)).coerceIn(0f, 1f)
                val tooth = (pull * 28).toInt()
                if (tooth != lastTooth) {
                    val now = SystemClock.uptimeMillis()
                    if (now - lastBuzz > 45) {
                        toys.buzz.pulse(14)
                        toys.sounds.play("zip", rate = 0.9f + pull * 0.3f, volume = 0.8f)
                        lastBuzz = now
                    }
                    lastTooth = tooth
                }
            }
            override fun down(id: PointerId, at: Offset) {
                toys.buzz.play(Feel.SOFT)
                follow(at.x)
            }
            override fun move(id: PointerId, at: Offset) = follow(at.x)
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val w = size.width
        val left = w * 0.08f
        val right = w * 0.92f
        val mid = size.height / 2
        val flap = size.height * 0.32f
        val openX = left + (right - left) * pull
        val gap = size.height * 0.2f
        fun opening(x: Float) = if (x >= openX) 0f else gap * ((openX - x) / (w * 0.22f)).coerceIn(0f, 1f)
        val pouch = Offset(left - w * 0.04f, mid - flap)
        val pouchSize = Size(right - left + w * 0.08f, flap * 2)
        drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.12f), pouch + Offset(0f, 6f), pouchSize, CornerRadius(flap * 0.5f))
        drawFeltRoundRect(Color(0xFFF6D04D), pouch, pouchSize, flap * 0.5f, 0.5f)
        listOf(-1f, 1f).forEach { side ->
            val edge = Path().apply {
                moveTo(pouch.x, mid + side * flap)
                var x = pouch.x
                while (x <= pouch.x + pouchSize.width) {
                    lineTo(x, mid + side * opening(x))
                    x += 5f
                }
                lineTo(pouch.x + pouchSize.width, mid + side * flap)
                close()
            }
            clipPath(Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(pouch.x, pouch.y, pouch.x + pouchSize.width, pouch.y + pouchSize.height, CornerRadius(flap * 0.5f))) }) {
                drawFeltPath(edge, Color(0xFF5B9BD5), 0.5f)
            }
        }
        val teeth = 30
        for (i in 0..teeth) {
            val x = left + (right - left) * i / teeth
            listOf(-1f, 1f).forEach { side ->
                val y = mid + side * (opening(x) + 4.dp.toPx())
                drawRoundRect(Color(0xFFEFE3CC), Offset(x - 4.dp.toPx(), y - 3.5.dp.toPx()), Size(8.dp.toPx(), 7.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
        val tab = Offset(openX, mid)
        drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.15f), Offset(tab.x - 20.dp.toPx(), tab.y - 8.dp.toPx() + 5f), Size(40.dp.toPx(), 66.dp.toPx()), CornerRadius(16.dp.toPx()))
        drawFeltRoundRect(Color(0xFFE2553F), Offset(tab.x - 20.dp.toPx(), tab.y - 8.dp.toPx()), Size(40.dp.toPx(), 66.dp.toPx()), 16.dp.toPx(), 0.5f)
        drawCircle(Color(0xFFF6ECDD), 8.dp.toPx(), Offset(tab.x, tab.y + 36.dp.toPx()))
        drawRoundRect(Color(0xFFB9A58E), Offset(tab.x - 9.dp.toPx(), tab.y - 12.dp.toPx()), Size(18.dp.toPx(), 14.dp.toPx()), CornerRadius(4.dp.toPx()))
    }
}

@Composable
private fun BeeMeadow() {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var target by remember { mutableStateOf(Offset.Unspecified) }
    var bee by remember { mutableStateOf(Offset.Unspecified) }
    var flying by remember { mutableStateOf(false) }
    var t by remember { mutableFloatStateOf(0f) }
    val floaters = rememberFloaters()
    val nods = remember { List(3) { Animatable(0f) } }
    val visited = remember { LongArray(3) }
    val scope = rememberCoroutineScope()
    fun beeSpot(at: Offset) = at.keptInside(area, area.height * 0.18f)
    val handler = remember {
        object : Fingers {
            var count = 0
            override fun down(id: PointerId, at: Offset) {
                count++
                target = beeSpot(at)
                if (!flying) {
                    flying = true
                    toys.buzz.pattern(longArrayOf(0, 35, 30), repeatFrom = 1)
                    toys.sounds.loop("bee_loop", volume = 0.8f)
                }
            }
            override fun move(id: PointerId, at: Offset) { target = beeSpot(at) }
            override fun up(id: PointerId) {
                count = (count - 1).coerceAtLeast(0)
                if (count == 0) {
                    flying = false
                    toys.buzz.stop()
                    toys.sounds.stopLoop("bee_loop")
                }
            }
        }
    }
    LaunchedEffect(area, flying) {
        if (area == IntSize.Zero) return@LaunchedEffect
        if (bee == Offset.Unspecified) bee = Offset(area.width * 0.5f, area.height * 0.35f)
        var last = 0L
        var settledFor = 0f
        while (flying || settledFor < 1.5f) {
            withFrameMillis { ms ->
                val dt = if (last == 0L) 16f else (ms - last).coerceAtMost(48).toFloat()
                last = ms
                t += dt / 1000f
                val goal = if (target == Offset.Unspecified) bee else target
                bee += (goal - bee) * (if (flying) 0.14f else 0.05f)
                if (flying) {
                    daisyFractions.forEachIndexed { i, fx ->
                        val head = daisyAt(i, fx, area.width.toFloat(), area.height.toFloat())
                        if ((bee - head).getDistance() < area.height * 0.14f && ms - visited[i] > 1200) {
                            visited[i] = ms
                            floaters.burst(head, Color(0xFFE88AA0), FloaterKind.HEART, count = 2)
                            scope.wiggle(nods[i])
                            toys.sounds.play("plink_${4 + i * 2}", volume = 0.4f)
                        }
                    }
                }
                settledFor = if (!flying && (goal - bee).getDistance() < 1f) settledFor + dt / 1000f else 0f
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(Unit, handler)) {
        val daisy = Art["daisy"]
        if (daisy != null) {
            daisyFractions.forEachIndexed { i, fx ->
                val sway = sin(t * 1.3f + i) * 2.5f + nods[i].value * 14f
                val p = Offset(size.width * fx, size.height * (0.7f + 0.08f * (i % 2)))
                rotate(sway, Offset(p.x, size.height)) { drawSprite(daisy, p, size.height * 0.42f) }
            }
        }
        val image = Art["bee"] ?: return@Canvas
        if (bee == Offset.Unspecified) return@Canvas
        val bob = if (flying) sin(t * 18f) * 3.dp.toPx() else sin(t * 2f) * 2.dp.toPx()
        drawSprite(image, Offset(bee.x, bee.y + bob), size.height * 0.36f, lift = if (flying) 0.6f else 0.2f)
        drawFloaters(floaters, size.height * 0.2f)
    }
}

private val daisyFractions = listOf(0.18f, 0.5f, 0.82f)

private fun daisyAt(i: Int, fx: Float, w: Float, h: Float) = Offset(w * fx, h * (0.7f + 0.08f * (i % 2)) - h * 0.08f)
