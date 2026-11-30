package dev.hoboware.boopbox.ui

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

enum class FloaterKind { HEART, NOTE, STAR }

class Floater(val at: Offset, val color: Color, val kind: FloaterKind, val drift: Float, val born: Long)

class Floaters {
    val items = mutableStateListOf<Floater>()
    var now by mutableLongStateOf(0L)

    fun burst(at: Offset, color: Color, kind: FloaterKind, count: Int = 3) {
        repeat(count) { i ->
            if (items.size < MAX_FLOATERS) {
                val spread = (i - (count - 1) / 2f) * 0.6f + (Random.nextFloat() - 0.5f) * 0.3f
                items.add(Floater(at, color, kind, spread, SystemClock.uptimeMillis() + i * 90L))
            }
        }
    }

    companion object {
        const val LIFE_MS = 1300L
        private const val MAX_FLOATERS = 24
    }
}

@Composable
fun rememberFloaters(): Floaters {
    val floaters = remember { Floaters() }
    LaunchedEffect(floaters.items.size > 0) {
        while (floaters.items.isNotEmpty()) {
            withFrameMillis { }
            floaters.now = SystemClock.uptimeMillis()
            floaters.items.removeAll { floaters.now - it.born > Floaters.LIFE_MS }
        }
    }
    return floaters
}

fun DrawScope.drawFloaters(floaters: Floaters, unit: Float) {
    val now = floaters.now
    floaters.items.forEach { f ->
        val t = ((now - f.born) / Floaters.LIFE_MS.toFloat())
        if (t < 0f) return@forEach
        val rise = unit * 2.2f * t
        val x = f.at.x + f.drift * unit * 1.6f * t + sin(t * 9f + f.drift * 4f) * unit * 0.18f
        val y = f.at.y - unit * 0.2f - rise
        val grow = (t * 5f).coerceAtMost(1f)
        val alpha = (1f - t).coerceIn(0f, 1f) * grow
        val s = unit * 0.4f * grow
        val c = f.color.copy(alpha = alpha)
        rotate(f.drift * 25f, Offset(x, y)) {
            when (f.kind) {
                FloaterKind.HEART -> drawPath(heart(x, y, s), c)
                FloaterKind.NOTE -> {
                    drawOval(c, Offset(x - s * 0.55f, y), androidx.compose.ui.geometry.Size(s * 1.1f, s * 0.8f))
                    drawLine(c, Offset(x + s * 0.5f, y + s * 0.4f), Offset(x + s * 0.5f, y - s * 1.3f), s * 0.22f)
                    drawLine(c, Offset(x + s * 0.5f, y - s * 1.3f), Offset(x + s * 1.1f, y - s * 0.9f), s * 0.22f)
                }
                FloaterKind.STAR -> drawPath(star(x, y, s), c)
            }
        }
    }
}

private fun heart(x: Float, y: Float, s: Float) = Path().apply {
    moveTo(x, y + s * 0.9f)
    cubicTo(x - s * 1.4f, y - s * 0.1f, x - s * 0.6f, y - s * 1.1f, x, y - s * 0.35f)
    cubicTo(x + s * 0.6f, y - s * 1.1f, x + s * 1.4f, y - s * 0.1f, x, y + s * 0.9f)
    close()
}

private fun star(x: Float, y: Float, s: Float) = Path().apply {
    for (k in 0 until 10) {
        val r = if (k % 2 == 0) s else s * 0.45f
        val a = Math.PI / 5 * k - Math.PI / 2
        val px = x + (r * kotlin.math.cos(a)).toFloat()
        val py = y + (r * kotlin.math.sin(a)).toFloat()
        if (k == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
