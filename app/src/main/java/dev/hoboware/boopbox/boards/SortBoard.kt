package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.wiggle
import dev.hoboware.boopbox.ui.wobbleOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val wicker = Color(0xFFE9C58F)
private val wickerRim = Color(0xFFB9855A)
private val shadowInk = Color(0xFF3B2A1E).copy(alpha = 0.12f)
private val outlineInk = Color(0xFF6D5549)

private val settle = spring<Offset>(dampingRatio = 0.55f, stiffness = 420f)

private class Ball(val thing: Thing, val home: Offset) {
    val bin get() = thing.bin
    val at = Animatable(home, Offset.VectorConverter)
    var heldBy: PointerId? = null
    var grab = Offset.Zero
    var sorted by mutableStateOf(false)
}

private fun unitStar() = Path().apply {
    repeat(10) { i ->
        val reach = if (i % 2 == 0) 1.12f else 0.56f
        val angle = Math.PI / 5 * i - Math.PI / 2
        val x = (cos(angle) * reach).toFloat()
        val y = (sin(angle) * reach).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun unitHeart() = Path().apply {
    moveTo(0f, 0.95f)
    cubicTo(-1.5f, -0.05f, -0.85f, -1.15f, 0f, -0.45f)
    cubicTo(0.85f, -1.15f, 1.5f, -0.05f, 0f, 0.95f)
    close()
}

private val star = unitStar()
private val heart = unitHeart()

private fun DrawScope.drawShape(shape: SortShape, color: Color, at: Offset, radius: Float) {
    when (shape) {
        SortShape.CIRCLE -> drawFeltCircle(color, radius, at)
        SortShape.SQUARE -> drawFeltRoundRect(color, at - Offset(radius * 0.88f, radius * 0.88f), Size(radius * 1.76f, radius * 1.76f), radius * 0.24f)
        SortShape.STAR, SortShape.HEART -> {
            val unit = if (shape == SortShape.STAR) star else heart
            withTransform({ translate(at.x, at.y); scale(radius, radius, Offset.Zero) }) { drawPath(unit, color) }
        }
    }
}

private fun DrawScope.drawMark(mark: Mark, at: Offset, radius: Float) {
    when (mark) {
        is Mark.Blob -> drawShape(mark.shape, mark.paint.color, at, radius)
        is Mark.Outline -> drawShape(mark.shape, outlineInk, at, radius)
        is Mark.Picture -> Art[mark.name]?.let { drawSprite(it, at, radius * 2.3f, shadow = false) }
    }
}

private fun DrawScope.drawMarkShadow(mark: Mark, at: Offset, radius: Float) {
    val shape = (mark as? Mark.Blob)?.shape ?: SortShape.CIRCLE
    if (shape == SortShape.CIRCLE) drawCircle(shadowInk, radius, at) else drawShape(shape, shadowInk, at, radius)
}

@Composable
fun SortBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val climber = rememberClimber(Climb.SORT)
    var round by remember { mutableIntStateOf(0) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val lastRule = remember { mutableStateOf<SortRule?>(null) }
    val sorting = remember(round) { sortRound(climber.level, lastRule.value, Random).also { lastRule.value = it.rule } }
    val bins = sorting.bins
    val wobbles = remember(round) { List(bins.size) { Animatable(0f) } }
    var misses by remember(round) { mutableIntStateOf(0) }
    val floaters = rememberFloaters()
    val w = area.width.toFloat()
    val h = area.height.toFloat()
    val radius = min(w / 11f, h / 15f)
    val balls = remember(round, area) {
        if (area == IntSize.Zero) emptyList() else {
            val random = Random(round)
            List(sorting.things.size) { i ->
                val col = i % 4
                val row = i / 4
                val jitter = Offset((random.nextFloat() - 0.5f) * radius * 0.6f, (random.nextFloat() - 0.5f) * radius * 0.6f)
                Offset(w * (0.14f + col * 0.24f), h * (0.2f + row * 0.2f)) + jitter
            }.shuffled(random).mapIndexed { i, home -> Ball(sorting.things[i], home) }
        }
    }

    fun basket(k: Int): Rect {
        val slot = w / bins.size
        val bw = slot * 0.86f
        val bh = h * 0.2f
        return Rect(slot * k + (slot - bw) / 2, h - bh - h * 0.04f, slot * k + (slot + bw) / 2, h - h * 0.04f)
    }

    fun spotIn(k: Int, n: Int): Offset {
        val b = basket(k)
        return Offset(b.left + b.width * (0.3f + (n % 2) * 0.4f), b.top + b.height * (0.55f - (n / 2) * 0.25f))
    }

    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(balls, object : Fingers {
                override fun down(id: PointerId, at: Offset) {
                    val ball = balls.lastOrNull { !it.sorted && it.heldBy == null && (it.at.value - at).getDistance() < radius * 1.3f } ?: return
                    ball.heldBy = id
                    ball.grab = ball.at.value - at
                    toys.sounds.say(*ball.thing.words.toTypedArray(), gapMs = 40, interrupt = true)
                    toys.buzz.play(Feel.TAP)
                }

                override fun move(id: PointerId, at: Offset) {
                    val ball = balls.firstOrNull { it.heldBy == id } ?: return
                    scope.launch { ball.at.snapTo((at + ball.grab).keptInside(area, radius)) }
                }

                override fun up(id: PointerId) {
                    val ball = balls.firstOrNull { it.heldBy == id } ?: return
                    ball.heldBy = null
                    val target = bins.indices.filter { basket(it).inflate(radius * 0.6f).contains(ball.at.value) }.minByOrNull { kotlin.math.abs(basket(it).center.x - ball.at.value.x) }
                    when (target) {
                        ball.bin -> {
                            val n = balls.count { it.sorted && it.bin == ball.bin }
                            ball.sorted = true
                            scope.launch { ball.at.animateTo(spotIn(ball.bin, n), settle) }
                            scope.wiggle(wobbles[ball.bin])
                            toys.sounds.play("plink_${(balls.count { it.sorted }).coerceIn(1, 10)}", volume = 0.6f)
                            toys.buzz.play(Feel.POP)
                            floaters.burst(basket(ball.bin).center, bins[ball.bin].paint?.color ?: wicker, FloaterKind.HEART, count = 1)
                            if (balls.all { it.sorted }) {
                                climber.finish(if (misses <= 1) Outcome.GOOD else if (misses > balls.size / 2) Outcome.ROUGH else Outcome.OKAY)
                                scope.launch {
                                    delay(500)
                                    toys.cheer()
                                    bins.indices.forEach { floaters.burst(basket(it).center, Color(0xFFF2C14B), FloaterKind.STAR, count = 2) }
                                    delay(NEXT_ROUND_MS + 700)
                                    round++
                                }
                            }
                        }
                        null -> Unit
                        else -> {
                            misses++
                            toys.notQuite()
                            scope.wiggle(wobbles[target])
                            scope.launch { ball.at.animateTo(ball.home, settle) }
                        }
                    }
                }
            }),
        ) {
            bins.forEachIndexed { k, bin ->
                val b = basket(k)
                val shake = wobbleOffset(wobbles[k].value, 10f, 18f)
                drawFeltRoundRect(bin.paint?.let { lerp(wicker, it.color, 0.3f) } ?: wicker, Offset(b.left + shake, b.top), Size(b.width, b.height), b.width * 0.2f)
                drawFeltRoundRect(bin.paint?.color ?: wickerRim, Offset(b.left + shake, b.top + b.height * 0.08f), Size(b.width, b.height * 0.24f), b.height * 0.12f)
                bin.mark?.let { drawMark(it, Offset(b.center.x + shake, b.top + b.height * 0.66f), min(b.width * 0.34f, b.height * 0.28f)) }
            }
            balls.sortedBy { it.heldBy != null }.forEach { ball ->
                val lift = if (ball.heldBy != null) 1.15f else 1f
                if (!ball.sorted) {
                    drawMarkShadow(ball.thing.mark, ball.at.value + Offset(0f, radius * 0.25f), radius * 0.9f * lift)
                }
                drawMark(ball.thing.mark, ball.at.value, if (ball.sorted) min(radius * 0.62f, basket(0).width * 0.27f) else radius * lift)
            }
            drawFloaters(floaters, radius * 0.9f)
        }
    }
}
