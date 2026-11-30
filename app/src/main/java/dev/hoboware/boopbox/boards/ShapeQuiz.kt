package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.onEachDown
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class FlatShape(val id: String, val corners: Int) {
    CIRCLE("circle", 0), SQUARE("square", 4), TRIANGLE("triangle", 3),
    RECTANGLE("rectangle", 4), OVAL("oval", 0), STAR("star", 10), HEART("heart", 0),
}

class ShapeCard(val shape: FlatShape, val turn: Float, val stretch: Float, val color: Color)

private val shapeColors = listOf(Color(0xFFE2553F), Color(0xFF5B9BD5), Color(0xFF8CC269), Color(0xFFF2C14B), Color(0xFFB36BB3))

private val nearMiss = mapOf(
    FlatShape.SQUARE to FlatShape.RECTANGLE, FlatShape.RECTANGLE to FlatShape.SQUARE,
    FlatShape.CIRCLE to FlatShape.OVAL, FlatShape.OVAL to FlatShape.CIRCLE,
)

internal fun shapeRound(level: Int, rng: Random): Pair<FlatShape, List<ShapeCard>> {
    val pool = if (level == 1) listOf(FlatShape.CIRCLE, FlatShape.SQUARE, FlatShape.TRIANGLE) else FlatShape.entries
    val target = pool.random(rng)
    val count = if (level >= 3) 4 else 3
    val others = mutableListOf<FlatShape>()
    if (level >= 3) nearMiss[target]?.let { others += it }
    others += pool.filter { it != target && it !in others }.shuffled(rng)
    val picks = (listOf(target) + others.take(count - 1)).shuffled(rng)
    val colors = shapeColors.shuffled(rng)
    val cards = picks.mapIndexed { i, s ->
        val turn = if (level == 1) 0f else rng.nextInt(-40, 41).toFloat()
        val stretch = if (level >= 3 && s == FlatShape.TRIANGLE) 0.75f + rng.nextFloat() * 0.5f else 1f
        ShapeCard(s, turn, stretch, colors[i % colors.size])
    }
    return target to cards
}

internal fun DrawScope.drawFlatShape(card: ShapeCard, center: Offset, r: Float) = rotate(card.turn, center) {
    when (card.shape) {
        FlatShape.CIRCLE -> drawFeltCircle(card.color, r, center)
        FlatShape.SQUARE -> drawFeltRoundRect(card.color, Offset(center.x - r * 0.85f, center.y - r * 0.85f), Size(r * 1.7f, r * 1.7f), r * 0.08f)
        FlatShape.RECTANGLE -> drawFeltRoundRect(card.color, Offset(center.x - r, center.y - r * 0.55f), Size(r * 2f, r * 1.1f), r * 0.08f)
        FlatShape.OVAL -> drawFeltPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r * 0.62f, center.x + r, center.y + r * 0.62f)) }, card.color)
        FlatShape.TRIANGLE -> drawFeltPath(
            Path().apply {
                moveTo(center.x, center.y - r * card.stretch)
                lineTo(center.x + r, center.y + r * 0.75f)
                lineTo(center.x - r, center.y + r * 0.75f)
                close()
            },
            card.color,
        )
        FlatShape.STAR -> drawFeltPath(
            Path().apply {
                (0 until 10).forEach { i ->
                    val a = -PI / 2 + i * PI / 5
                    val rr = if (i % 2 == 0) r else r * 0.45f
                    val p = Offset(center.x + (cos(a) * rr).toFloat(), center.y + (sin(a) * rr).toFloat())
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            },
            card.color,
        )
        FlatShape.HEART -> drawFeltPath(
            Path().apply {
                moveTo(center.x, center.y + r * 0.85f)
                cubicTo(center.x - r * 1.3f, center.y + r * 0.05f, center.x - r * 0.75f, center.y - r * 1.05f, center.x, center.y - r * 0.4f)
                cubicTo(center.x + r * 0.75f, center.y - r * 1.05f, center.x + r * 1.3f, center.y + r * 0.05f, center.x, center.y + r * 0.85f)
                close()
            },
            card.color,
        )
    }
}

@Composable
fun FindShapeBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("findshape", top = 3) { if (it == Age.SCHOOL) 2 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val task = remember(round) { shapeRound(ladder.level, Random) }
    var solved by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) { delay(350); toys.sayLine("shape_q", "shape_${task.first.id}") }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 20.dp)) {
        task.second.chunked(if (task.second.size == 4) 2 else 1).forEach { pair ->
            androidx.compose.foundation.layout.Row(Modifier.weight(1f).fillMaxWidth()) {
                pair.forEach { card ->
                    Box(
                        Modifier.weight(1f).fillMaxSize().padding(8.dp).onEachDown(round) {
                                if (solved) return@onEachDown
                                if (card.shape == task.first) {
                                    solved = true
                                    ladder.endRound()
                                    toys.cheer()
                                    scope.launch { delay(NEXT_ROUND_MS + 300); round++ }
                                } else {
                                    ladder.miss()
                                    toys.notQuite()
                                    toys.sounds.say("shape_${card.shape.id}", interrupt = true)
                                    Prompt.later(scope, 900) { toys.sayLine("shape_hint_${task.first.id}", "shape_q", "shape_${task.first.id}") }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val glow = solved && card.shape == task.first
                            drawFeltRoundRect(if (glow) Color(0xFFFFF1B8) else Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.16f)
                            drawFlatShape(card, center, size.minDimension * 0.36f)
                        }
                    }
                }
            }
        }
    }
}
