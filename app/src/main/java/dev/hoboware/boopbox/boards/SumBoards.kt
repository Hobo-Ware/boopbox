package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Maths
import dev.hoboware.boopbox.play.Question
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal val countables = listOf("apple", "strawberry", "ladybug", "fish", "daisy", "star")

private enum class Sign(val text: String, val word: String) { PLUS("+", "plus"), MINUS("−", "take_away") }

@Composable
fun AddBoard() = SumBoard(Sign.PLUS)

@Composable
fun TakeBoard() = SumBoard(Sign.MINUS)

@Composable
private fun SumBoard(sign: Sign) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder(if (sign == Sign.PLUS) "add" else "take", top = 4) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val q: Question = remember(round) {
        if (sign == Sign.PLUS) Maths.addition(ladder.level, Random) else Maths.takeAway(ladder.level, Random)
    }
    val level = remember(round) { ladder.level }
    var solved by remember(round) { mutableStateOf(false) }
    val item = Art[countables[round % countables.size]]
    val total = if (sign == Sign.PLUS) q.a + q.b else q.a
    val hops = remember(round) { List(total) { Animatable(0f) } }
    val gone = remember(round) { Animatable(if (sign == Sign.MINUS && level >= 3) 1f else 0f) }
    val tapped = remember(round) { mutableStateListOf<Int>() }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val pictures = level < 4
    val firstAsNumber = sign == Sign.PLUS && level == 3

    LaunchedEffect(round) {
        delay(350)
        toys.sayLine(Speech.number(q.a), sign.word, Speech.number(q.b))
        if (sign == Sign.MINUS && level < 3) {
            delay(1200)
            gone.animateTo(1f, tween(900))
        }
    }

    fun spots(): Pair<List<Offset>, Float> {
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        return if (sign == Sign.PLUS) {
            val (top, c1) = groupSpots(q.a, Rect(0f, 0f, w, h * 0.44f))
            val (bottom, c2) = groupSpots(q.b, Rect(0f, h * 0.56f, w, h))
            (top + bottom) to minOf(c1, c2)
        } else {
            groupSpots(q.a, Rect(0f, 0f, w, h))
        }
    }

    fun visible(i: Int) = when {
        sign == Sign.PLUS -> !(firstAsNumber && i < q.a)
        else -> i < q.answer
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) { p ->
                    if (!pictures || solved) return@onEachDown
                    val (all, cell) = spots()
                    val hit = all.indices.firstOrNull { visible(it) && (all[it] - p).getDistance() < cell * 0.5f } ?: return@onEachDown
                    scope.hop(hops[hit])
                    if (hit !in tapped) tapped.add(hit)
                    val counted = tapped.size + if (firstAsNumber) q.a else 0
                    toys.sayNumber(counted)
                    toys.sounds.play("plink_${counted.coerceIn(1, 10)}", volume = 0.5f)
                    floaters.burst(all[hit], Color(0xFFE88AA0), FloaterKind.HEART, count = 1)
                },
            ) {
                if (pictures && item != null) {
                    val (all, cell) = spots()
                    drawGroup(
                        item, all, cell,
                        alpha = { i ->
                            when {
                                sign == Sign.PLUS && firstAsNumber && i < q.a -> 0f
                                sign == Sign.MINUS && i >= q.answer -> 1f - gone.value * 0.8f
                                else -> 1f
                            }
                        },
                        scale = { i -> 1f + hops[i].value * 0.18f },
                    )
                    if (sign == Sign.MINUS) {
                        all.forEachIndexed { i, at ->
                            if (i >= q.answer && gone.value > 0.3f) {
                                val r = cell * 0.32f
                                val a = (gone.value - 0.3f) / 0.7f
                                drawLine(Palette.tomato.copy(alpha = a * 0.8f), Offset(at.x - r, at.y - r), Offset(at.x + r, at.y + r), cell * 0.07f, StrokeCap.Round)
                                drawLine(Palette.tomato.copy(alpha = a * 0.8f), Offset(at.x + r, at.y - r), Offset(at.x - r, at.y + r), cell * 0.07f, StrokeCap.Round)
                            }
                        }
                    }
                    if (sign == Sign.PLUS) {
                        val c = Offset(size.width / 2, size.height / 2)
                        val r = size.minDimension * 0.05f
                        drawLine(Palette.ink.copy(alpha = 0.6f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * 0.35f, StrokeCap.Round)
                        drawLine(Palette.ink.copy(alpha = 0.6f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * 0.35f, StrokeCap.Round)
                    }
                }
                drawFloaters(floaters, size.minDimension * 0.12f)
            }
            if (firstAsNumber) {
                BasicText(
                    q.a.toString(),
                    style = rounded(96.sp, Palette.ink.copy(alpha = 0.85f)),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
                )
            }
        }
        BasicText(
            "${q.a} ${sign.text} ${q.b} = ${if (solved) q.answer else "?"}",
            style = rounded(if (pictures) 58.sp else 84.sp, Palette.ink),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
        )
        AnswerRow(
            q.choices, q.answer, solved,
            modifier = Modifier.padding(bottom = 8.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.sayNumber(q.answer)
                toys.cheer(afterMs = 900)
                val w = area.width.toFloat()
                repeat(3) { floaters.burst(Offset(w * (0.25f + it * 0.25f), area.height * 0.5f), Color(0xFFF2C14B), FloaterKind.STAR, count = 2) }
                scope.launch { delay(NEXT_ROUND_MS + 600); round++ }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 500) { toys.sayLine(if (sign == Sign.PLUS) "sum_hint_count_on" else "take_hint") }
            },
        )
    }
}
