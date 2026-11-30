package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val dicePips = mapOf(
    1 to listOf(0.5f to 0.5f),
    2 to listOf(0.25f to 0.25f, 0.75f to 0.75f),
    3 to listOf(0.25f to 0.25f, 0.5f to 0.5f, 0.75f to 0.75f),
    4 to listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.25f to 0.75f, 0.75f to 0.75f),
    5 to listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.5f to 0.5f, 0.25f to 0.75f, 0.75f to 0.75f),
    6 to listOf(0.25f to 0.2f, 0.75f to 0.2f, 0.25f to 0.5f, 0.75f to 0.5f, 0.25f to 0.8f, 0.75f to 0.8f),
)

internal fun quickDots(level: Int, rng: Random): Pair<Int, Boolean> {
    val top = when (level) { 1 -> 3; 2 -> 4; else -> 5 }
    return rng.nextInt(1, top + 1) to (level >= 3 && rng.nextBoolean())
}

internal fun quickShowMs(level: Int) = when (level) { 1 -> 2200L; 2 -> 1600L; 3 -> 1200L; else -> 900L }

internal fun scatterSpots(count: Int, rng: Random, minGap: Float = 0.06f): List<Pair<Float, Float>> {
    val spots = mutableListOf<Pair<Float, Float>>()
    var tries = 0
    while (spots.size < count) {
        val p = rng.nextFloat() * 0.8f + 0.1f to rng.nextFloat() * 0.8f + 0.1f
        val gap = if (tries++ > 4000) 0f else minGap
        val underSayAgain = p.first > 0.72f && p.second < 0.2f
        if (!underSayAgain && spots.all { (x, y) -> (x - p.first) * (x - p.first) + (y - p.second) * (y - p.second) > gap }) spots += p
    }
    return spots
}

@Composable
fun QuickDotsBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("quick", top = 4) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val task = remember(round) { quickDots(level, Random) }
    val spots = remember(round) { if (task.second) scatterSpots(task.first, Random) else dicePips.getValue(task.first) }
    val options = remember(round) { numberChoices(task.first, 1, 5, Random) }
    var solved by remember(round) { mutableStateOf(false) }
    val cover = remember(round) { Animatable(0f) }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }

    suspend fun flash() {
        cover.snapTo(0f)
        delay(quickShowMs(level))
        cover.animateTo(1f, tween(260))
    }

    suspend fun ask() {
        flash()
        toys.sayLine("quick_q")
        Prompt.again = { scope.launch { ask() } }
    }

    LaunchedEffect(round) {
        delay(350)
        toys.sayLine("quick_look")
        ask()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) {
                    if (!solved && cover.value > 0.5f) scope.launch { flash() }
                },
            ) {
                val side = size.minDimension * 0.82f
                val card = Rect(center.x - side / 2, center.y - side / 2, center.x + side / 2, center.y + side / 2)
                drawFeltRoundRect(Color(0xFFFFFAF2), card.topLeft, Size(side, side), side * 0.14f)
                spots.forEach { (x, y) ->
                    drawFeltCircle(Color(0xFFE2553F), side * 0.085f, Offset(card.left + x * side, card.top + y * side))
                }
                if (cover.value > 0f) {
                    drawFeltRoundRect(Color(0xFF8CC5E8).copy(alpha = cover.value), card.topLeft, Size(side, side), side * 0.14f)
                }
                drawFloaters(floaters, size.minDimension * 0.14f)
            }
            if (cover.value > 0.9f && !solved) BasicText("?", style = rounded(96.sp, Color.White))
        }
        AnswerRow(
            options, task.first, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.sayNumber(task.first)
                toys.cheer(afterMs = 700)
                scope.launch {
                    cover.animateTo(0f, tween(300))
                    floaters.burst(Offset(area.width / 2f, area.height / 3f), Color(0xFFF2C14B), FloaterKind.STAR, count = 4)
                    delay(NEXT_ROUND_MS + 300)
                    round++
                }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 400) { toys.sayLine(if (task.first >= 4) "quick_hint_groups" else "quick_hint"); ask() }
            },
        )
    }
}

internal fun numberChoices(answer: Int, low: Int, high: Int, rng: Random): List<Int> {
    val near = ((answer - 2)..(answer + 2)).filter { it in low..high && it != answer }.shuffled(rng)
    return (listOf(answer) + near.take(2)).shuffled(rng)
}

internal fun pathLength(level: Int) = when (level) { 1 -> 5; 2 -> 10; else -> 20 }

internal fun pathCell(i: Int, count: Int, area: Size): Rect {
    val perRow = if (count <= 5) 3 else 5
    val rows = (count + perRow - 1) / perRow
    val row = i / perRow
    val inRow = i % perRow
    val col = if (row % 2 == 0) inRow else perRow - 1 - inRow
    val w = area.width / perRow
    val h = (area.height / rows).coerceAtMost(w)
    val top = (area.height - h * rows) / 2
    return Rect(col * w, top + row * h, (col + 1) * w, top + (row + 1) * h)
}

@Composable
fun NumberPathBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("path", top = 3) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val count = pathLength(level)
    val target = remember(round) { Random.nextInt(2, count + 1) }
    var frog by remember(round) { mutableIntStateOf(0) }
    var solved by remember(round) { mutableStateOf(false) }
    val hop = remember { Animatable(0f) }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    LaunchedEffect(round) { delay(350); toys.sayLine("path_q", Speech.number(target)) }

    suspend fun jumpTo(cell: Int) {
        val step = if (cell > frog) 1 else -1
        while (frog != cell) {
            hop.animateTo(1f, tween(120))
            frog += step
            toys.sayNumber(frog + 1)
            hop.animateTo(0f, tween(160))
            delay(160)
        }
    }

    Box(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 18.dp).onSizeChanged { area = it }.onEachDown(round) { p ->
            if (solved) return@onEachDown
            val size = Size(area.width.toFloat(), area.height.toFloat())
            val cell = (0 until count).firstOrNull { pathCell(it, count, size).contains(p) } ?: return@onEachDown
            toys.buzz.play(Feel.TAP)
            if (cell == target - 1) {
                solved = true
                ladder.endRound()
                scope.launch {
                    jumpTo(cell)
                    toys.cheer(afterMs = 300)
                    val r = pathCell(cell, count, size)
                    floaters.burst(r.center, Color(0xFFF2C14B), FloaterKind.STAR, count = 4)
                    delay(NEXT_ROUND_MS + 400)
                    round++
                }
            } else {
                ladder.miss()
                toys.notQuite()
                toys.sayNumber(cell + 1)
                Prompt.later(scope, 700) {
                    toys.sayLine(if (cell > target - 1) "path_hint_far" else "path_hint_short", "path_q", Speech.number(target))
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = with(density) { 4.dp.toPx() }
            (0 until count).forEach { i ->
                val r = pathCell(i, count, size)
                val color = if (solved && i == target - 1) Color(0xFFFFE07A) else if (i % 2 == 0) Color(0xFFB8DE8F) else Color(0xFF9ED17A)
                drawFeltRoundRect(color, Offset(r.left + pad, r.top + pad), Size(r.width - pad * 2, r.height - pad * 2), r.width * 0.2f)
            }
            val r = pathCell(frog, count, size)
            Art["frog"]?.let { drawSprite(it, Offset(r.center.x, r.center.y - hop.value * r.height * 0.5f), r.width * 0.8f) }
            drawFloaters(floaters, size.minDimension * 0.12f)
        }
        val sizeNow = Size(area.width.toFloat(), area.height.toFloat())
        if (area.width > 0) {
            (0 until count).forEach { i ->
                if (i == frog) return@forEach
                val r = pathCell(i, count, sizeNow)
                with(density) {
                    Box(
                        Modifier.padding(start = r.left.toDp(), top = r.top.toDp()).size(r.width.toDp(), r.height.toDp()),
                        contentAlignment = Alignment.Center,
                    ) { BasicText((i + 1).toString(), style = rounded(if (count > 10) 24.sp else 34.sp, Palette.ink)) }
                }
            }
        }
    }
}

internal fun countRange(level: Int) = when (level) { 1 -> 3..5; 2 -> 5..8; else -> 8..10 }

private val countWithMeKinds = listOf("ladybug", "strawberry", "fish", "chick", "star", "apple")

@Composable
fun CountWithMeBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("counting", top = 3) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val total = remember(round) { countRange(level).random(Random) }
    val spots = remember(round) { scatterSpots(total, Random, minGap = 0.035f) }
    val kind = countWithMeKinds[round % countWithMeKinds.size]
    val order = remember(round) { androidx.compose.runtime.mutableStateListOf<Int>() }
    val wobble = remember(round) { List(total) { Animatable(0f) } }
    var asking by remember(round) { mutableStateOf(false) }
    var solved by remember(round) { mutableStateOf(false) }
    val options = remember(round) { numberChoices(total, 1, 20, Random) }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(round) { delay(350); toys.sayLine("count_tap") }

    fun cell(size: Size) = minOf(size.width, size.height) * if (total > 10) 0.13f else 0.18f
    fun at(i: Int, size: Size) = Offset(spots[i].first * size.width, spots[i].second * size.height)

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) { p ->
                    if (asking) return@onEachDown
                    val size = Size(area.width.toFloat(), area.height.toFloat())
                    val hit = (0 until total).minByOrNull { (at(it, size) - p).getDistance() }
                        ?.takeIf { (at(it, size) - p).getDistance() < cell(size) * 0.7f } ?: return@onEachDown
                    if (hit in order) {
                        scope.launch { wobble[hit].snapTo(1f); wobble[hit].animateTo(0f, tween(400)) }
                        toys.notQuite()
                        toys.sayLine("count_hint_twice")
                        return@onEachDown
                    }
                    order += hit
                    toys.buzz.count(order.size)
                    toys.sounds.play("plink_${(order.size - 1) % 10 + 1}", volume = 0.6f)
                    toys.sayNumber(order.size)
                    if (order.size == total) {
                        asking = true
                        Prompt.later(scope, 900) { toys.sayLine("count_q") }
                    }
                },
            ) {
                val c = cell(size)
                val image = Art[kind]
                (0 until total).forEach { i ->
                    val p = at(i, size)
                    val shake = wobble[i].value * 10f * kotlin.math.sin(wobble[i].value * 18f)
                    val done = i in order
                    image?.let { drawSprite(it, Offset(p.x + shake, p.y), c, alpha = if (done) 0.55f else 1f) }
                    if (done) drawFeltCircle(Color(0xFFFFE07A), c * 0.24f, Offset(p.x + c * 0.32f, p.y - c * 0.32f))
                }
                drawFloaters(floaters, c * 0.5f)
            }
            if (area.width > 0) {
                val size = Size(area.width.toFloat(), area.height.toFloat())
                val density = LocalDensity.current
                order.forEachIndexed { n, i ->
                    val p = at(i, size)
                    val c = cell(size)
                    with(density) {
                        Box(
                            Modifier.padding(start = (p.x + c * 0.08f).toDp(), top = (p.y - c * 0.56f).toDp()).size((c * 0.48f).toDp()),
                            contentAlignment = Alignment.Center,
                        ) { BasicText((n + 1).toString(), style = rounded(if (total > 10) 13.sp else 18.sp, Palette.ink)) }
                    }
                }
            }
        }
        if (asking) {
            AnswerRow(
                options, total, solved,
                modifier = Modifier.padding(bottom = 14.dp),
                onRight = {
                    solved = true
                    ladder.endRound()
                    toys.sayNumber(total)
                    toys.cheer(afterMs = 700)
                    floaters.burst(Offset(area.width / 2f, area.height / 2f), Color(0xFFF2C14B), FloaterKind.STAR, count = 5)
                    scope.launch { delay(NEXT_ROUND_MS + 400); round++ }
                },
                onWrong = {
                    ladder.miss()
                    toys.notQuite()
                    Prompt.later(scope, 400) { toys.sayLine("count_hint_last", Speech.number(total)) }
                },
            )
        }
    }
}
