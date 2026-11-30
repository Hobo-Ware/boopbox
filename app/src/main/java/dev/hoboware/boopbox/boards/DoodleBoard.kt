package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.fingers
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private val inks = listOf(
    Color(0xFFE2553F), Color(0xFFF2A93B), Color(0xFFF2C94C), Color(0xFF6BA96B),
    Color(0xFF4FAE9C), Color(0xFF5B9BD5), Color(0xFF8E6BC2), Color(0xFFEE8FA0),
)

private class Line(val color: Color, start: Offset) {
    val path = Path().apply { moveTo(start.x, start.y); lineTo(start.x + 0.1f, start.y) }
    var last = start
}

private const val MAX_LINES = 80

@Composable
fun DoodleBoard() {
    val toys = LocalToys.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lines = remember { ArrayList<Line>() }
    var version by remember { mutableIntStateOf(0) }
    var nextInk by remember { mutableIntStateOf(0) }
    var picked by remember { mutableIntStateOf(RAINBOW) }
    val fade = remember { Animatable(1f) }
    val width = with(LocalDensity.current) { 22.dp.toPx() }

    fun wipe() {
        if (lines.isEmpty() || fade.isRunning) return
        toys.sounds.play("wipe")
        toys.buzz.play(Feel.WIPE)
        scope.launch {
            fade.animateTo(0f, tween(500))
            lines.clear()
            version++
            fade.snapTo(1f)
        }
    }

    DisposableEffect(Unit) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val shakes = ArrayDeque<Long>()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val g = sqrt(x * x + y * y + z * z)
                if (g > 19f) {
                    val now = SystemClock.uptimeMillis()
                    if (shakes.lastOrNull()?.let { now - it < 120 } == true) return
                    shakes.addLast(now)
                    while (shakes.isNotEmpty() && now - shakes.first() > 900) shakes.removeFirst()
                    if (shakes.size >= 3) {
                        shakes.clear()
                        wipe()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accel != null) sensors.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensors?.unregisterListener(listener) }
    }

    val handler = remember {
        object : Fingers {
            val active = HashMap<PointerId, Line>()
            val travelled = HashMap<PointerId, Float>()
            override fun down(id: PointerId, at: Offset) {
                val line = Line(if (picked == RAINBOW) inks[nextInk % inks.size] else inks[picked], at)
                nextInk++
                active[id] = line
                lines.add(line)
                if (lines.size > MAX_LINES) lines.removeAt(0)
                toys.sounds.play("swish", volume = 0.35f, rate = 0.9f + (nextInk % 5) * 0.05f)
                toys.buzz.play(Feel.SOFT)
                travelled[id] = 0f
                version++
            }
            override fun move(id: PointerId, at: Offset) {
                val line = active[id] ?: return
                if ((at - line.last).getDistance() < 2f) return
                val step = (at - line.last).getDistance()
                val mid = (line.last + at) / 2f
                line.path.quadraticTo(line.last.x, line.last.y, mid.x, mid.y)
                line.last = at
                val far = (travelled[id] ?: 0f) + step
                travelled[id] = if (far > DOT_EVERY_PX) 0f.also { toys.buzz.pulse(10) } else far
                version++
            }
            override fun up(id: PointerId) {
                active.remove(id)
                travelled.remove(id)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxWidth().weight(1f).fingers(Unit, handler)) {
            version
            val alpha = fade.value
            lines.forEach { line ->
                drawPath(line.path, line.color.copy(alpha = 0.9f * alpha), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Row(
            Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crayon(null, picked == RAINBOW) { picked = RAINBOW; toys.buzz.play(Feel.TAP); toys.sounds.play("tok", volume = 0.5f) }
            inks.take(6).forEachIndexed { i, ink ->
                Crayon(ink, picked == i) { picked = i; toys.buzz.play(Feel.TAP); toys.sounds.play("tok", volume = 0.5f, rate = 0.9f + i * 0.05f) }
            }
            Sponge { wipe(); if (lines.isEmpty()) toys.buzz.play(Feel.SOFT) }
        }
    }
}

private const val RAINBOW = -1

@Composable
private fun Crayon(ink: Color?, selected: Boolean, onPick: () -> Unit) {
    val grow by animateFloatAsState(if (selected) 1f else 0.72f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "crayon")
    Canvas(Modifier.size(44.dp).onEachDown { onPick() }) {
        val r = size.minDimension / 2f * grow
        if (ink == null) {
            inks.forEachIndexed { i, c ->
                drawArc(c, i * 45f - 90f, 45f, true, topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2))
            }
        } else {
            drawFeltCircle(ink, r, center)
        }
        if (selected) drawCircle(Color.White, r * 0.28f, center)
    }
}

@Composable
private fun Sponge(onWipe: () -> Unit) {
    val wiggle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Canvas(
        Modifier
            .size(44.dp)
            .graphicsLayer { rotationZ = wiggle.value * 14f }
            .onEachDown { scope.wiggle(wiggle); onWipe() },
    ) {
        val w = size.width * 0.86f
        val h = size.height * 0.62f
        drawFeltRoundRect(Color(0xFFF4D35E), Offset((size.width - w) / 2f, (size.height - h) / 2f), Size(w, h), h * 0.3f)
        repeat(4) { k ->
            drawCircle(Color(0xFFD9B23F), w * 0.06f, Offset(size.width * (0.28f + 0.15f * k), size.height * (0.42f + 0.1f * (k % 2))))
        }
    }
}

private const val DOT_EVERY_PX = 70f
