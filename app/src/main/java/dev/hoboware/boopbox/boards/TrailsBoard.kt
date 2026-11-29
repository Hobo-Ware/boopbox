package dev.hoboware.boopbox.boards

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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltTexture
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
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

private const val BUMPS = 5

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
                follow(at.x)
            }
            override fun move(id: PointerId, at: Offset) = follow(at.x)
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val w = size.width
        val base = size.height * 0.78f
        val amp = size.height * 0.22f
        val road = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            while (x <= w) { lineTo(x, roadY(x, w, base, amp)); x += 6f }
            lineTo(w, size.height)
            close()
        }
        drawPath(road, Color(0xFF8CC269))
        drawFeltTexture(0.5f, Offset(0f, base - amp), Size(w, size.height - base + amp))
        val stitch = Path().apply {
            var x = 0f
            moveTo(0f, roadY(0f, w, base, amp) + 10.dp.toPx())
            while (x <= w) { lineTo(x, roadY(x, w, base, amp) + 10.dp.toPx()); x += 6f }
        }
        drawPath(stitch, Color.White.copy(alpha = 0.5f), style = Stroke(1.8.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
        val car = Art["car"] ?: return@Canvas
        val x = if (carX < 0f) w * 0.12f else carX
        val y = roadY(x, w, base, amp)
        val slope = (roadY(x + 4f, w, base, amp) - roadY(x - 4f, w, base, amp)) / 8f
        val box = size.height * 0.62f
        rotate((atan(slope) * 180 / PI).toFloat(), Offset(x, y)) {
            drawSprite(car, Offset(x, y - box * 0.36f - hopAnim.value * box * 0.12f), box, shadow = false)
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
            override fun down(id: PointerId, at: Offset) = follow(at.x)
            override fun move(id: PointerId, at: Offset) = follow(at.x)
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val w = size.width
        val left = w * 0.08f
        val right = w * 0.92f
        val mid = size.height / 2
        val band = size.height * 0.2f
        val openX = left + (right - left) * pull
        val gap = size.height * 0.16f
        drawRoundRect(Color(0xFFF6D04D), Offset(left, mid - gap), Size(openX - left, gap * 2), CornerRadius(gap))
        listOf(-1f, 1f).forEach { side ->
            val path = Path().apply {
                moveTo(left, mid + side * band * 0.5f)
                lineTo(right, mid + side * band * 0.5f)
            }
            val topLeftY = mid + side * band * 0.5f - band * 0.5f
            drawRoundRect(Color(0xFF5B9BD5), Offset(left - w * 0.05f, topLeftY + side * band * 0.55f), Size(right - left + w * 0.1f, band), CornerRadius(band / 2))
            drawFeltTexture(0.55f, Offset(left - w * 0.05f, topLeftY + side * band * 0.55f), Size(right - left + w * 0.1f, band))
            drawPath(path, Color.Transparent)
        }
        val teeth = 28
        for (i in 0..teeth) {
            val x = left + (right - left) * i / teeth
            val open = x < openX
            val spread = if (open) gap * (1f - ((openX - x) / (right - left)).coerceIn(0f, 1f) * 0.2f) else 0f
            listOf(-1f, 1f).forEach { side ->
                val y = mid + side * (band * 0.12f + spread)
                drawRoundRect(Color(0xFFDCC9A8), Offset(x - 4.dp.toPx(), y - 3.dp.toPx()), Size(8.dp.toPx(), 6.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
        val tab = Offset(openX, mid)
        drawRoundRect(Color(0xFFE2553F), Offset(tab.x - 16.dp.toPx(), tab.y - 26.dp.toPx()), Size(32.dp.toPx(), 52.dp.toPx()), CornerRadius(12.dp.toPx()))
        drawCircle(Color(0xFFF6ECDD), 7.dp.toPx(), Offset(tab.x, tab.y + 12.dp.toPx()))
        drawLine(Color.White.copy(alpha = 0.5f), Offset(tab.x - 10.dp.toPx(), tab.y - 18.dp.toPx()), Offset(tab.x + 10.dp.toPx(), tab.y - 18.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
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
    val handler = remember {
        object : Fingers {
            var count = 0
            override fun down(id: PointerId, at: Offset) {
                count++
                target = at
                if (!flying) {
                    flying = true
                    toys.buzz.pattern(longArrayOf(0, 35, 30), repeatFrom = 1)
                    toys.sounds.loop("bee_loop", volume = 0.8f)
                }
            }
            override fun move(id: PointerId, at: Offset) { target = at }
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
                settledFor = if (!flying && (goal - bee).getDistance() < 1f) settledFor + dt / 1000f else 0f
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(Unit, handler)) {
        val daisy = Art["daisy"]
        if (daisy != null) {
            listOf(0.18f, 0.5f, 0.82f).forEachIndexed { i, fx ->
                val sway = sin(t * 1.3f + i) * 2.5f
                val p = Offset(size.width * fx, size.height * (0.7f + 0.08f * (i % 2)))
                rotate(sway, Offset(p.x, size.height)) { drawSprite(daisy, p, size.height * 0.42f) }
            }
        }
        val image = Art["bee"] ?: return@Canvas
        if (bee == Offset.Unspecified) return@Canvas
        val bob = if (flying) sin(t * 18f) * 3.dp.toPx() else sin(t * 2f) * 2.dp.toPx()
        drawSprite(image, Offset(bee.x, bee.y + bob), size.height * 0.36f, lift = if (flying) 0.6f else 0.2f)
    }
}
