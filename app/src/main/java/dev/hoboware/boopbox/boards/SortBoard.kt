package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.wiggle
import dev.hoboware.boopbox.ui.wobbleOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random

private val settle = spring<Offset>(dampingRatio = 0.55f, stiffness = 420f)

internal class Paint(val name: String, val color: Color)

private val sortPaints = listOf(
    Paint("red", Color(0xFFE2553F)),
    Paint("blue", Color(0xFF5B9BD5)),
    Paint("yellow", Color(0xFFF6D04D)),
    Paint("green", Color(0xFF6BA96B)),
    Paint("orange", Color(0xFFF39237)),
    Paint("purple", Color(0xFF8E63C7)),
)

internal const val SORT_TOP = 5

internal fun sortPalette(level: Int): List<Paint> = sortPaints.take(if (level <= 3) 4 else 6)

internal fun sortCounts(level: Int): Pair<Int, Int> = when (level) {
    1 -> 2 to 4
    2 -> 3 to 6
    3 -> 4 to 8
    4 -> 5 to 10
    else -> 6 to 12
}

private class Ball(val paint: Int, val home: Offset) {
    val at = Animatable(home, Offset.VectorConverter)
    var heldBy: PointerId? = null
    var grab = Offset.Zero
    var sorted by mutableStateOf(false)
}

@Composable
fun SortBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("sort", top = SORT_TOP) { 1 }
    var round by remember { mutableIntStateOf(0) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val counts = remember(round) { sortCounts(ladder.level) }
    val paints = remember(round) { sortPalette(ladder.level).shuffled(Random).take(counts.first) }
    val wobbles = remember(round) { List(paints.size) { Animatable(0f) } }
    var misses by remember(round) { mutableIntStateOf(0) }
    val floaters = rememberFloaters()
    val w = area.width.toFloat()
    val h = area.height.toFloat()
    val radius = min(w / 11f, h / 15f)
    val balls = remember(round, area) {
        if (area == IntSize.Zero) emptyList() else {
            val random = Random(round)
            List(counts.second) { i ->
                val col = i % 4
                val row = i / 4
                val jitter = Offset((random.nextFloat() - 0.5f) * radius * 0.6f, (random.nextFloat() - 0.5f) * radius * 0.6f)
                Ball(i % paints.size, Offset(w * (0.14f + col * 0.24f), h * (0.2f + row * 0.2f)) + jitter)
            }.shuffled(random).mapIndexed { i, b -> Ball(i % paints.size, b.home) }
        }
    }

    LaunchedEffect(round) { delay(350); toys.sayLine("sort_colours") }

    fun basket(k: Int): Rect {
        val slot = w / paints.size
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
                    toys.sounds.say("color_${paints[ball.paint].name}", interrupt = true)
                    toys.buzz.play(Feel.TAP)
                }

                override fun move(id: PointerId, at: Offset) {
                    val ball = balls.firstOrNull { it.heldBy == id } ?: return
                    scope.launch { ball.at.snapTo((at + ball.grab).keptInside(area, radius)) }
                }

                override fun up(id: PointerId) {
                    val ball = balls.firstOrNull { it.heldBy == id } ?: return
                    ball.heldBy = null
                    val target = paints.indices.filter { basket(it).inflate(radius * 0.6f).contains(ball.at.value) }.minByOrNull { kotlin.math.abs(basket(it).center.x - ball.at.value.x) }
                    when (target) {
                        ball.paint -> {
                            val n = balls.count { it.sorted && it.paint == ball.paint }
                            ball.sorted = true
                            scope.launch { ball.at.animateTo(spotIn(ball.paint, n), settle) }
                            scope.wiggle(wobbles[ball.paint])
                            toys.sounds.play("plink_${(balls.count { it.sorted }).coerceIn(1, 10)}", volume = 0.6f)
                            toys.buzz.play(Feel.POP)
                            floaters.burst(basket(ball.paint).center, paints[ball.paint].color, FloaterKind.HEART, count = 1)
                            if (balls.all { it.sorted }) {
                                if (misses <= 1) ladder.right() else if (misses > balls.size / 2) ladder.wrong()
                                scope.launch {
                                    delay(500)
                                    toys.cheer()
                                    paints.indices.forEach { floaters.burst(basket(it).center, Color(0xFFF2C14B), FloaterKind.STAR, count = 2) }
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
            paints.forEachIndexed { k, paint ->
                val b = basket(k)
                val shake = wobbleOffset(wobbles[k].value, 10f, 18f)
                drawFeltRoundRect(lerp(Color(0xFFE9C58F), paint.color, 0.3f), Offset(b.left + shake, b.top), Size(b.width, b.height), b.width * 0.2f)
                drawFeltRoundRect(paint.color, Offset(b.left + shake, b.top + b.height * 0.08f), Size(b.width, b.height * 0.24f), b.height * 0.12f)
            }
            balls.sortedBy { it.heldBy != null }.forEach { ball ->
                val lift = if (ball.heldBy != null) 1.15f else 1f
                if (!ball.sorted) {
                    drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.12f), radius * 0.9f * lift, ball.at.value + Offset(0f, radius * 0.25f))
                }
                drawFeltCircle(paints[ball.paint].color, if (ball.sorted) min(radius * 0.62f, basket(0).width * 0.27f) else radius * lift, ball.at.value)
            }
            drawFloaters(floaters, radius * 0.9f)
        }
    }
}
