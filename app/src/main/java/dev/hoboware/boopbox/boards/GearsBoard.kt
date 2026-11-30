package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private class Gear(val teeth: Int, val color: Color, val rider: String?)

private const val PITCH = 0.072f

private val layout = listOf(
    Gear(14, Color(0xFF4FAE9C), "chick"),
    Gear(9, Color(0xFFF2C14B), null),
    Gear(12, Color(0xFFE2553F), "duck"),
    Gear(8, Color(0xFF7D79C9), null),
    Gear(11, Color(0xFF5B9BD5), "pig"),
)
private val chainAngles = listOf(35f, 115f, 50f, 120f)

@Composable
fun GearsBoard() {
    val toys = LocalToys.current
    var area by remember { mutableStateOf(IntSize.Zero) }
    var turn by remember { mutableFloatStateOf(0f) }
    var velocity by remember { mutableFloatStateOf(0f) }
    val gears = remember(area) { placeGears(area) }

    val handler = remember(gears) {
        object : Fingers {
            var held: PlacedGear? = null
            var lastAngle = 0f
            var lastTime = 0L
            var clicked = 0f
            fun angle(g: PlacedGear, at: Offset) = Math.toDegrees(atan2((at.y - g.c.y).toDouble(), (at.x - g.c.x).toDouble())).toFloat()
            override fun down(id: PointerId, at: Offset) {
                val g = gears.minByOrNull { (it.c - at).getDistance() - it.r } ?: return
                if ((g.c - at).getDistance() > g.r * 1.25f) {
                    toys.buzz.play(Feel.SOFT)
                    return
                }
                held = g
                lastAngle = angle(g, at)
                lastTime = System.nanoTime()
                velocity = 0f
                toys.buzz.play(Feel.TAP)
            }
            override fun move(id: PointerId, at: Offset) {
                val g = held ?: return
                val a = angle(g, at)
                var d = a - lastAngle
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                lastAngle = a
                val drive = d / g.ratio
                turn += drive
                val now = System.nanoTime()
                val dt = ((now - lastTime) / 1e9f).coerceAtLeast(0.008f)
                lastTime = now
                velocity = velocity * 0.6f + (drive / dt) * 0.4f
                clicked += abs(drive)
                if (clicked > 360f / layout[0].teeth) {
                    clicked = 0f
                    toys.buzz.pulse(12)
                }
            }
            override fun up(id: PointerId) {
                held = null
                velocity = velocity.coerceIn(-900f, 900f)
            }
        }
    }

    LaunchedEffect(Unit) {
        var previous = 0L
        var coast = 0f
        while (true) {
            withFrameMillis { ms ->
                val dt = if (previous == 0L) 0f else ((ms - previous).coerceAtMost(48)) / 1000f
                previous = ms
                if (handler.held == null && abs(velocity) > 4f) {
                    turn += velocity * dt
                    velocity *= (1f - 1.4f * dt).coerceAtLeast(0f)
                    coast += abs(velocity * dt)
                    if (coast > 360f / layout[0].teeth) {
                        coast = 0f
                        toys.buzz.pulse(8)
                    }
                }
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        val angles = gearAngles(gears, turn)
        gears.forEachIndexed { i, g ->
            val spin = angles[i]
            rotate(spin, g.c) { drawGear(g, g.pitch) }
            drawFeltCircle(Color(0xFFFFF6E8), g.r * 0.22f, g.c)
            val rider = g.gear.rider?.let { Art[it] }
            if (rider != null) {
                val a = Math.toRadians((spin - 90f).toDouble())
                val at = Offset(g.c.x + (cos(a) * g.r * 0.45f).toFloat(), g.c.y + (sin(a) * g.r * 0.45f).toFloat())
                drawSprite(rider, at, g.r * 0.7f, shadow = false)
            }
        }
    }
}

private class PlacedGear(val gear: Gear, val c: Offset, val r: Float, val ratio: Float, val contact: Float, val pitch: Float = 0f)

private fun gearAngles(gears: List<PlacedGear>, turn: Float): List<Float> {
    val out = ArrayList<Float>(gears.size)
    gears.forEachIndexed { i, g ->
        if (i == 0) {
            out.add(turn)
        } else {
            val prev = gears[i - 1]
            val a = g.contact
            val f = (a - out[i - 1]) * prev.gear.teeth / g.gear.teeth
            out.add(a + 180f - 180f / g.gear.teeth + f)
        }
    }
    return out
}

private fun placeGears(area: IntSize): List<PlacedGear> {
    if (area.width == 0) return emptyList()
    val pitch = area.width * PITCH
    fun radius(teeth: Int) = teeth * pitch / (2f * PI.toFloat())
    val raw = ArrayList<PlacedGear>()
    val first = layout[0]
    raw.add(PlacedGear(first, Offset.Zero, radius(first.teeth), 1f, 0f))
    var sign = 1f
    for (i in 1 until layout.size) {
        val prev = raw.last()
        val g = layout[i]
        val r = radius(g.teeth)
        val a = chainAngles[i - 1]
        val rad = Math.toRadians(a.toDouble())
        val d = prev.r + r
        val c = Offset(prev.c.x + (cos(rad) * d).toFloat(), prev.c.y + (sin(rad) * d).toFloat())
        sign = -sign
        raw.add(PlacedGear(g, c, r, sign * first.teeth.toFloat() / g.teeth, a))
    }
    val left = raw.minOf { it.c.x - it.r }
    val right = raw.maxOf { it.c.x + it.r }
    val top = raw.minOf { it.c.y - it.r }
    val bottom = raw.maxOf { it.c.y + it.r }
    val k = minOf(area.width * 0.94f / (right - left), area.height * 0.94f / (bottom - top))
    val mid = Offset((left + right) / 2f, (top + bottom) / 2f)
    val screenMid = Offset(area.width / 2f, area.height / 2f)
    return raw.map { PlacedGear(it.gear, screenMid + (it.c - mid) * k, it.r * k, it.ratio, it.contact, pitch * k) }
}

private fun DrawScope.drawGear(g: PlacedGear, pitch: Float) {
    val n = g.gear.teeth
    val depth = pitch * 0.32f
    val outer = g.r + depth
    val inner = g.r - depth
    val path = Path()
    val steps = n * 8
    for (k in 0 until steps) {
        val a = 2 * PI * k / steps
        val phase = k % 8
        val rr = when (phase) {
            7, 0, 1 -> outer
            2, 6 -> g.r
            else -> inner
        }
        val x = g.c.x + (cos(a) * rr).toFloat()
        val y = g.c.y + (sin(a) * rr).toFloat()
        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawFeltPath(path, g.gear.color)
}
