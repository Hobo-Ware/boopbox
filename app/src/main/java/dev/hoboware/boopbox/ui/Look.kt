package dev.hoboware.boopbox.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Sky { NONE, BUBBLES, STARS, CONFETTI, PETALS }

enum class Swap {
    FADE, SLIDE, ZOOM, BOUNCE;

    fun between(from: Int, to: Int, count: Int): ContentTransform {
        val forward = (to - from).mod(count.coerceAtLeast(1)) <= count / 2
        val dir = if (forward) 1 else -1
        return when (this) {
            FADE -> fadeIn(tween(220)) togetherWith fadeOut(tween(220))
            SLIDE -> (slideInHorizontally(tween(320)) { it * dir } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(320)) { -it * dir } + fadeOut(tween(220)))
            ZOOM -> (scaleIn(tween(320), initialScale = 0.85f) + fadeIn(tween(320))) togetherWith
                (scaleOut(tween(260), targetScale = 1.12f) + fadeOut(tween(260)))
            BOUNCE -> (scaleIn(spring(dampingRatio = 0.5f, stiffness = 380f), initialScale = 0.6f) + fadeIn(tween(160))) togetherWith
                fadeOut(tween(160))
        }
    }
}

enum class Look(
    val id: String,
    val label: String,
    private val tint: Color,
    private val mix: Float,
    val texture: Float,
    val bar: Color,
    val sky: Sky,
    val swap: Swap,
) {
    FELT("felt", "Felt", Color.White, 0f, 0.55f, Color(0xFFFFF8EE), Sky.NONE, Swap.FADE),
    OCEAN("ocean", "Ocean", Color(0xFF7FC3DE), 0.45f, 0.25f, Color(0xFFEAF6FB), Sky.BUBBLES, Swap.SLIDE),
    SPACE("space", "Space", Color(0xFF6468BC), 0.5f, 0.2f, Color(0xFFE8E6F8), Sky.STARS, Swap.ZOOM),
    CANDY("candy", "Candy", Color(0xFFF9B8D3), 0.4f, 0f, Color(0xFFFFF0F6), Sky.CONFETTI, Swap.BOUNCE),
    GARDEN("garden", "Garden", Color(0xFFB5DB9A), 0.4f, 0.4f, Color(0xFFF4FAEC), Sky.PETALS, Swap.SLIDE),
    ;

    fun paint(board: Color): Color = lerp(board, tint, mix)

    companion object {
        const val EACH_DAY = "daily"

        fun of(id: String, day: Long) = if (id == EACH_DAY) forDay(day) else entries.firstOrNull { it.id == id } ?: FELT

        fun forDay(day: Long): Look {
            val round = Math.floorDiv(day, entries.size.toLong())
            val order = shuffled(round)
            val previous = shuffled(round - 1).last()
            if (order.first() == previous) order.add(1, order.removeAt(0))
            return order[Math.floorMod(day, entries.size.toLong()).toInt()]
        }

        private fun shuffled(round: Long) = entries.shuffled(kotlin.random.Random(round)).toMutableList()
    }
}

val LocalLook = staticCompositionLocalOf { Look.FELT }

private val confetti = listOf(Color(0xFFE2553F), Color(0xFFF2A93B), Color(0xFF6BA96B), Color(0xFF5B9BD5), Color(0xFF9B6BB3), Color(0xFFEE8FA0))

@Composable
fun SkyLayer(sky: Sky, modifier: Modifier = Modifier.fillMaxSize()) {
    if (sky == Sky.NONE) return
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(sky) { while (true) withFrameMillis { now = it } }
    Canvas(modifier) {
        val t = now / 1000f
        when (sky) {
            Sky.BUBBLES -> bubbles(t)
            Sky.STARS -> stars(t)
            Sky.CONFETTI -> confetti(t)
            Sky.PETALS -> petals(t)
            Sky.NONE -> Unit
        }
    }
}

private fun seed(i: Int, k: Int): Float {
    val x = sin(i * 12.9898f + k * 78.233f) * 43758.547f
    return x - kotlin.math.floor(x)
}

private fun DrawScope.bubbles(t: Float) {
    val unit = size.minDimension
    repeat(14) { i ->
        val period = 10f + seed(i, 1) * 8f
        val p = ((t / period) + seed(i, 2)) % 1f
        val r = unit * (0.015f + seed(i, 3) * 0.035f)
        val x = size.width * seed(i, 4) + sin(t * 0.8f + i) * unit * 0.03f
        val y = size.height * (1.05f - p * 1.15f)
        val a = 0.4f * sin(p * PI.toFloat())
        drawCircle(Color.White.copy(alpha = a), r, Offset(x, y), style = Stroke(r * 0.18f))
        drawCircle(Color.White.copy(alpha = a * 0.8f), r * 0.22f, Offset(x - r * 0.4f, y - r * 0.4f))
    }
}

private fun DrawScope.stars(t: Float) {
    val unit = size.minDimension
    repeat(26) { i ->
        val period = 2.6f + seed(i, 1) * 3f
        val glow = 0.5f + 0.5f * sin(2 * PI.toFloat() * (t / period + seed(i, 2)))
        val s = unit * (0.008f + seed(i, 3) * 0.014f) * (0.8f + glow * 0.3f)
        val c = Offset(size.width * seed(i, 4), size.height * seed(i, 5))
        drawPath(sparkle(c, s), Color(0xFFFFF4C2).copy(alpha = 0.2f + glow * 0.45f))
    }
}

private fun sparkle(c: Offset, s: Float) = Path().apply {
    for (k in 0 until 8) {
        val r = if (k % 2 == 0) s * 2f else s * 0.5f
        val a = PI / 4 * k - PI / 2
        val x = c.x + (r * cos(a)).toFloat()
        val y = c.y + (r * sin(a)).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun DrawScope.confetti(t: Float) {
    val unit = size.minDimension
    repeat(20) { i ->
        val period = 12f + seed(i, 1) * 8f
        val p = ((t / period) + seed(i, 2)) % 1f
        val w = unit * (0.02f + seed(i, 3) * 0.015f)
        val x = size.width * seed(i, 4) + sin(t * 0.7f + i * 2f) * unit * 0.05f
        val y = size.height * (p * 1.1f - 0.05f)
        rotate(t * 40f * (seed(i, 5) - 0.5f) + i * 30f, Offset(x, y)) {
            drawRoundRect(
                confetti[i % confetti.size].copy(alpha = 0.35f),
                Offset(x - w / 2, y - w * 0.3f),
                Size(w, w * 0.6f),
                CornerRadius(w * 0.2f),
            )
        }
    }
}

private fun DrawScope.petals(t: Float) {
    val unit = size.minDimension
    repeat(16) { i ->
        val period = 14f + seed(i, 1) * 8f
        val p = ((t / period) + seed(i, 2)) % 1f
        val w = unit * (0.04f + seed(i, 3) * 0.03f)
        val x = size.width * seed(i, 4) + sin(t * 0.5f + i * 1.7f) * unit * 0.08f
        val y = size.height * (p * 1.1f - 0.05f)
        val colour = if (i % 3 == 0) Color(0xFFFFF6D8) else Color(0xFFF29BB5)
        rotate(sin(t * 0.9f + i) * 50f, Offset(x, y)) {
            drawOval(colour.copy(alpha = 0.6f), Offset(x - w / 2, y - w * 0.3f), Size(w, w * 0.6f))
        }
    }
}
