package dev.hoboware.boopbox.boards

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.fingers
import kotlin.math.sin
import kotlin.random.Random

private class Bubble(var x: Float, var y: Float, val r: Float, val rise: Float, val seed: Float, val hue: Float, val ceiling: Float) {
    var popAt = 0L
    val born = SystemClock.uptimeMillis()
}

private const val MAX_BUBBLES = 22

@Composable
fun BubblesBoard() {
    val toys = LocalToys.current
    val density = LocalDensity.current
    val bubbles = remember { mutableStateListOf<Bubble>() }
    var frame by remember { mutableIntStateOf(0) }
    val spacing = with(density) { 46.dp.toPx() }
    val minR = with(density) { 24.dp.toPx() }
    val handler = remember {
        object : Fingers {
            val last = HashMap<PointerId, Offset>()
            var height = 0f
            var blown = 0
            fun blow(at: Offset) {
                if (bubbles.count { it.popAt == 0L } >= MAX_BUBBLES) return
                val r = minR * (1f + Random.nextFloat() * 0.9f)
                bubbles.add(Bubble(at.x, at.y, r, minR * (1.2f + Random.nextFloat()), Random.nextFloat() * 6f, Random.nextFloat(), r + Random.nextFloat() * height * 0.45f))
                if (blown % 3 == 0) toys.sounds.play("blow", volume = 0.5f, rate = 0.9f + Random.nextFloat() * 0.2f)
                if (blown++ % 2 == 0) toys.buzz.play(Feel.SOFT)
            }
            override fun down(id: PointerId, at: Offset) {
                val hit = bubbles.lastOrNull { it.popAt == 0L && (Offset(it.x, it.y) - at).getDistance() < it.r * 1.15f }
                if (hit != null) {
                    hit.popAt = SystemClock.uptimeMillis()
                    toys.sounds.play("pop_${Random.nextInt(1, 5)}", rate = (1.25f - hit.r / (minR * 2f) * 0.3f))
                    toys.buzz.play(Feel.POP)
                    frame++
                } else {
                    last[id] = at
                    blow(at)
                }
            }
            override fun move(id: PointerId, at: Offset) {
                val from = last[id] ?: return
                if ((at - from).getDistance() > spacing) {
                    last[id] = at
                    blow(at)
                }
            }
            override fun up(id: PointerId) { last.remove(id) }
        }
    }
    LaunchedEffect(bubbles.size > 0) {
        var previous = 0L
        while (bubbles.isNotEmpty()) {
            withFrameMillis { ms ->
                val dt = if (previous == 0L) 0.016f else ((ms - previous).coerceAtMost(48)) / 1000f
                previous = ms
                val now = SystemClock.uptimeMillis()
                bubbles.forEach { b ->
                    if (b.popAt == 0L) {
                        b.y = (b.y - b.rise * dt).coerceAtLeast(b.ceiling)
                        b.x += sin((now - b.born) / 600f + b.seed) * b.r * 0.6f * dt
                        if (b.y <= b.ceiling) b.y += sin((now - b.born) / 900f + b.seed) * b.r * 0.15f * dt
                    }
                }
                bubbles.removeAll { it.popAt != 0L && now - it.popAt > 320 }
                frame++
            }
        }
    }
    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { box ->
                handler.height = box.height.toFloat()
                if (bubbles.isEmpty()) {
                    repeat(4) { i ->
                        val r = minR * (1.3f + Random.nextFloat() * 0.6f)
                        val x = box.width * (0.2f + 0.2f * i)
                        val y = box.height * (0.25f + Random.nextFloat() * 0.45f)
                        bubbles.add(Bubble(x, y, r, 0f, Random.nextFloat() * 6f, Random.nextFloat(), y))
                    }
                }
            }
            .fingers(Unit, handler),
    ) {
        frame
        val now = SystemClock.uptimeMillis()
        bubbles.forEach { b ->
            val c = Offset(b.x, b.y)
            if (b.popAt != 0L) {
                val t = ((now - b.popAt) / 320f).coerceIn(0f, 1f)
                drawCircle(Color.White.copy(alpha = 0.6f * (1f - t)), b.r * (1f + t * 0.5f), c, style = Stroke(3.dp.toPx() * (1f - t)))
                repeat(6) { k ->
                    val a = k / 6f * 6.283f + b.seed
                    val d = b.r * (0.9f + t * 0.8f)
                    drawCircle(Color.White.copy(alpha = 0.7f * (1f - t)), 3.dp.toPx(), Offset(c.x + kotlin.math.cos(a) * d, c.y + sin(a) * d))
                }
            } else {
                val grow = ((now - b.born) / 220f).coerceIn(0f, 1f)
                val r = (b.r * (0.4f + 0.6f * grow)).coerceAtLeast(1f)
                val tint = Color.hsv(360f * b.hue, 0.35f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.06f),
                        0.7f to tint.copy(alpha = 0.16f),
                        1f to Color.White.copy(alpha = 0.55f),
                        center = c, radius = r,
                    ),
                    r, c,
                )
                drawCircle(
                    Brush.sweepGradient(listOf(Color(0xE6FF9EBB), Color(0xE69ED8FF), Color(0xE6C9F59A), Color(0xE6FFE28A), Color(0xE6FF9EBB)), c),
                    r, c, style = Stroke(2.4.dp.toPx()),
                )
                drawOval(Color.White.copy(alpha = 0.9f), Offset(c.x - r * 0.58f, c.y - r * 0.62f), Size(r * 0.46f, r * 0.28f))
                drawCircle(Color.White.copy(alpha = 0.5f), r * 0.07f, Offset(c.x + r * 0.45f, c.y + r * 0.42f))
            }
        }
    }
}
