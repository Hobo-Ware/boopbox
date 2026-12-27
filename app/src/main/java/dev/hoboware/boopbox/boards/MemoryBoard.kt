package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.drawStretched
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

private val memoryAnimals = listOf("cow", "dog", "cat", "pig", "duck", "sheep", "frog", "chick", "horse", "lion", "owl", "bee")

internal fun memoryGrid(level: Int): Pair<Int, Int> = when (level) {
    1 -> 2 to 2
    2 -> 2 to 3
    3 -> 2 to 4
    4 -> 3 to 4
    else -> 4 to 4
}

private val backStar = lit(Color(0xFFE6D8F5))

private class Card(val animal: String) {
    val flip = Animatable(0f)
    val wiggle = Animatable(0f)
    var found by mutableStateOf(false)
    var up by mutableStateOf(false)
}

@Composable
fun MemoryBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("memory", top = 5) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val grid = remember(round) { memoryGrid(ladder.level) }
    val cards = remember(round) {
        val pairs = grid.first * grid.second / 2
        memoryAnimals.shuffled().take(pairs).flatMap { listOf(Card(it), Card(it)) }.shuffled()
    }
    var misses by remember(round) { mutableIntStateOf(0) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val floaters = rememberFloaters()
    val back = Color(0xFFB39BD0)

    LaunchedEffect(round) { delay(350); toys.sayLine("find_pairs") }

    fun cellRect(i: Int): Rect {
        val (cols, rows) = grid
        val w = area.width / cols.toFloat()
        val h = area.height / rows.toFloat()
        val side = min(w, h * 0.8f)
        val cx = (i % cols) * w + w / 2
        val cy = (i / cols) * h + h / 2
        return Rect(cx - side * 0.44f, cy - side * 0.55f, cx + side * 0.44f, cy + side * 0.55f).let {
            if (it.height > h * 0.92f) Rect(cx - h * 0.36f, cy - h * 0.45f, cx + h * 0.36f, cy + h * 0.45f) else it
        }
    }

    fun turn(card: Card, up: Boolean) {
        card.up = up
        scope.launch { card.flip.animateTo(if (up) 1f else 0f, tween(260)) }
    }

    Box(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) { p ->
                val i = cards.indices.firstOrNull { cellRect(it).contains(p) } ?: return@onEachDown
                val card = cards[i]
                if (card.found || card.up) {
                    scope.wiggle(card.wiggle)
                    return@onEachDown
                }
                val open = cards.filter { it.up && !it.found }
                if (open.size >= 2) open.forEach { turn(it, false) }
                turn(card, true)
                toys.sounds.play("swish", volume = 0.4f)
                toys.buzz.play(Feel.TAP)
                val other = cards.firstOrNull { it !== card && it.up && !it.found }
                if (other != null) {
                    if (other.animal == card.animal) {
                        card.found = true
                        other.found = true
                        toys.sounds.call("call_${card.animal}", 0.8f)
                        toys.buzz.play(Feel.animal(card.animal))
                        floaters.burst(cellRect(i).center, Color(0xFFE88AA0), FloaterKind.HEART, count = 2)
                        scope.launch { delay(280); card.wiggle.snapTo(1f); card.wiggle.animateTo(0f) }
                        if (cards.all { it.found }) {
                            if (misses <= cards.size / 2) ladder.right() else if (misses > cards.size) ladder.wrong()
                            scope.launch {
                                delay(900)
                                toys.cheer()
                                cards.forEachIndexed { k, _ -> floaters.burst(cellRect(k).center, Color(0xFFF2C14B), FloaterKind.STAR, count = 1) }
                                delay(NEXT_ROUND_MS + 600)
                                round++
                            }
                        }
                    } else {
                        misses++
                        scope.launch {
                            delay(1000)
                            if (card.up && !card.found) turn(card, false)
                            if (other.up && !other.found) turn(other, false)
                        }
                    }
                }
            },
        ) {
            cards.forEachIndexed { i, card ->
                val r = cellRect(i)
                val f = card.flip.value
                val face = f > 0.5f
                val squeeze = abs(cos(f * Math.PI)).toFloat().coerceAtLeast(0.02f)
                val tilt = card.wiggle.value * 8f
                scale(squeeze, 1f, r.center) {
                    rotate(tilt * kotlin.math.sin(card.wiggle.value * 12f), r.center) {
                        drawFeltRoundRect(
                            if (face) (if (card.found) Color(0xFFFFF4C9) else Color(0xFFFFFAF2)) else back,
                            r.topLeft, Size(r.width, r.height), r.width * 0.16f,
                        )
                        if (face) {
                            Art[card.animal]?.let { drawSprite(it, r.center, r.width * 0.86f) }
                        } else {
                            Art["sw_star"]?.let { drawStretched(it, Rect(r.center, r.width * 0.27f), backStar, shadow = 0.25f) }
                        }
                    }
                }
            }
            drawFloaters(floaters, size.minDimension * 0.12f)
        }
    }
}
