package dev.hoboware.boopbox.boards

import androidx.compose.ui.graphics.Color

import dev.hoboware.boopbox.ui.rememberFloaters

import dev.hoboware.boopbox.ui.drawFloaters

import dev.hoboware.boopbox.ui.FloaterKind

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val countKinds = listOf("ladybug", "strawberry", "daisy", "fish")

internal enum class CountGame { FREE, TOUCH, LEAF, SPOTS, NUMBER, DOWN }

internal data class CountRound(val game: CountGame, val goal: Int)

private fun goalIn(range: IntRange, previous: Int?, rng: Random) = range.filter { it != previous }.random(rng)

internal fun countRound(level: Int, previous: Int?, rng: Random) = when (level) {
    1 -> CountRound(CountGame.FREE, 10)
    2 -> CountRound(CountGame.TOUCH, goalIn(3..5, previous, rng))
    3 -> CountRound(CountGame.LEAF, goalIn(3..5, previous, rng))
    4 -> CountRound(CountGame.FREE, 15)
    5 -> CountRound(CountGame.FREE, 20)
    6 -> CountRound(CountGame.SPOTS, goalIn(4..9, previous, rng))
    7 -> CountRound(CountGame.NUMBER, goalIn(3..8, previous, rng))
    else -> CountRound(CountGame.DOWN, 10)
}

private val leafSpots = listOf(Offset(0.5f, 0.2f), Offset(0.33f, 0.44f), Offset(0.67f, 0.44f), Offset(0.37f, 0.7f), Offset(0.63f, 0.7f))

internal fun countSpots(round: CountRound, rng: Random): List<Offset> {
    if (round.game == CountGame.LEAF) return leafSpots.take(round.goal)
    val columns = if (round.goal <= 4) 2 else 3
    val rows = (round.goal + columns - 1) / columns
    return List(round.goal) { i ->
        val row = i / columns
        val inRow = minOf(columns, round.goal - row * columns)
        val jitter = Offset((rng.nextFloat() - 0.5f) * 0.06f, (rng.nextFloat() - 0.5f) * 0.06f)
        Offset((i % columns + 0.5f + (columns - inRow) / 2f) / columns, (row + 0.5f) / rows) + jitter
    }
}

internal fun countOutcome(round: CountRound, extra: Int) = when (round.game) {
    CountGame.FREE, CountGame.DOWN, CountGame.SPOTS -> Outcome.GOOD
    CountGame.TOUCH, CountGame.LEAF -> if (extra <= round.goal) Outcome.GOOD else Outcome.OKAY
    CountGame.NUMBER -> when (extra) {
        0 -> Outcome.GOOD
        1, 2 -> Outcome.OKAY
        else -> Outcome.ROUGH
    }
}

private const val SETTLE_MS = 1_300L
private const val TOP_PLINK = 10
private const val MAX_BUZZES = 10
private val goalInk = Color(0xFFC23A26)
private val leafGreen = Color(0xFF7DB36A)
private val leafVein = Color(0xFF4F8446)

private fun Toys.countAloud(n: Int) {
    sounds.play("plink_${n.coerceIn(1, TOP_PLINK)}", rate = 1f + 0.04f * (n - TOP_PLINK).coerceAtLeast(0), volume = 0.7f)
    sounds.say("n$n", interrupt = true)
    buzz.count(n.coerceIn(1, MAX_BUZZES))
}

private class Counted(val at: Offset) {
    val pop = Animatable(0f)
    val wiggle = Animatable(0f)
    val fly = Animatable(0f)
}

private fun freeSpot(p: Offset, taken: List<Offset>, box: Float, top: Float, width: Float, height: Float): Offset {
    val margin = box * 0.6f
    fun clamp(o: Offset) = Offset(o.x.coerceIn(margin, width - margin), o.y.coerceIn(top + margin * 0.6f, height - margin))
    val start = clamp(p)
    if (taken.none { (it - start).getDistance() < box * 0.8f }) return start
    for (ring in 1..8) {
        for (step in 0 until 12) {
            val a = step * (Math.PI * 2 / 12)
            val c = clamp(Offset(start.x + cos(a).toFloat() * ring * box * 0.45f, start.y + sin(a).toFloat() * ring * box * 0.45f))
            if (taken.none { (it - c).getDistance() < box * 0.8f }) return c
        }
    }
    return start
}

@Composable
private fun FreeCount(kind: String, round: CountRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val items = remember { mutableStateListOf<Counted>() }
    var leaving by remember { mutableStateOf(false) }
    val numberPop = remember { Animatable(1f) }
    val density = LocalDensity.current
    val box = with(density) { (if (round.goal > 10) 88.dp else 122.dp).toPx() }
    val top = with(density) { 150.dp.toPx() }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val floaters = rememberFloaters()
    val numbered = round.game == CountGame.NUMBER
    var extra by remember { mutableIntStateOf(0) }
    var settle by remember { mutableStateOf<Job?>(null) }

    suspend fun sweepAway() {
        coroutineScope {
            items.forEachIndexed { i, bit -> launch { delay(i * 60L); bit.fly.animateTo(1f, tween(1100)) } }
        }
        items.clear()
    }

    fun numberMade() {
        leaving = true
        toys.sounds.play("chime", volume = 0.6f)
        toys.cheer(afterMs = 300)
        scope.launch {
            delay(1200)
            sweepAway()
            onDone(countOutcome(round, extra))
        }
    }

    fun sendOffExtra(bit: Counted) {
        extra++
        scope.launch {
            delay(350)
            toys.sounds.play("whoosh", volume = 0.6f)
            toys.buzz.play(Feel.SLIDE)
            bit.fly.animateTo(1f, tween(700))
            items.remove(bit)
            settle?.cancel()
            settle = scope.launch { delay(SETTLE_MS); if (items.size == round.goal) numberMade() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown { p ->
                if (leaving) return@onEachDown
                if (p.y < top) {
                    val shown = if (numbered) round.goal else items.size
                    if (shown > 0) {
                        scope.launch { numberPop.snapTo(1.25f); numberPop.animateTo(1f, Bouncy) }
                        toys.sounds.say("n$shown")
                    }
                    toys.buzz.play(Feel.TAP)
                    return@onEachDown
                }
                val hit = items.indexOfLast { (it.at - p).getDistance() < box * 0.5f }
                when {
                    hit >= 0 -> {
                        scope.wiggle(items[hit].wiggle)
                        floaters.burst(items[hit].at, Color(0xFFE88AA0), FloaterKind.HEART, count = 1)
                        toys.sounds.say("n${hit + 1}")
                        toys.sounds.play("plink_${(hit + 1).coerceAtMost(TOP_PLINK)}", volume = 0.6f)
                        toys.buzz.count((hit + 1).coerceAtMost(MAX_BUZZES))
                    }
                    numbered && items.size > round.goal -> toys.buzz.play(Feel.SOFT)
                    items.size < (if (numbered) round.goal + 1 else round.goal) -> {
                        val spot = freeSpot(p, items.map { it.at }, box, top, area.width.toFloat(), area.height.toFloat())
                        val bit = Counted(spot)
                        items.add(bit)
                        val n = items.size
                        scope.launch { bit.pop.animateTo(1f, Bouncy) }
                        floaters.burst(spot, Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
                        scope.launch { numberPop.snapTo(1.25f); numberPop.animateTo(1f, Bouncy) }
                        toys.countAloud(n)
                        settle?.cancel()
                        when {
                            !numbered -> Unit
                            n > round.goal -> sendOffExtra(bit)
                            n == round.goal -> settle = scope.launch { delay(SETTLE_MS); numberMade() }
                        }
                    }
                    else -> {
                        leaving = true
                        toys.sounds.say("all_gone", interrupt = true)
                        toys.sounds.play("chime", volume = 0.6f)
                        toys.buzz.play(Feel.WIPE)
                        scope.launch {
                            sweepAway()
                            onDone(countOutcome(round, extra))
                        }
                    }
                }
            },
        ) {
            val image = Art[kind] ?: return@Canvas
            if (items.isEmpty() && !leaving) drawSprite(image, center, box * 1.6f, alpha = 0.22f, shadow = false)
            items.forEach { bit ->
                val f = bit.fly.value
                val center = Offset(
                    bit.at.x + sin(f * 6f + bit.at.y) * 40f * f,
                    bit.at.y - f * (bit.at.y + box),
                )
                rotate(bit.wiggle.value * 14f + f * 20f * cos(bit.at.x), center) {
                    drawSprite(image, center, box * bit.pop.value, alpha = 1f - f * 0.3f, lift = f)
                }
            }
            drawFloaters(floaters, box * 0.4f)
        }
        if (numbered || items.isNotEmpty()) {
            BasicText(
                (if (numbered) round.goal else items.size).toString(),
                style = rounded(110.sp, if (numbered) goalInk else Palette.ink.copy(alpha = 0.82f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .graphicsLayer { scaleX = numberPop.value; scaleY = numberPop.value },
            )
        }
    }
}

private class Place(val spot: Offset) {
    val pop = Animatable(0f)
    val wiggle = Animatable(0f)
    val fly = Animatable(0f)
    var order by mutableIntStateOf(0)
}

private fun leafPath(topLeft: Offset, size: Size) = Path().apply {
    val middle = topLeft.x + size.width / 2
    val bottom = topLeft.y + size.height
    moveTo(middle, topLeft.y)
    cubicTo(topLeft.x + size.width * 1.1f, topLeft.y + size.height * 0.15f, topLeft.x + size.width * 1.1f, topLeft.y + size.height * 0.8f, middle, bottom)
    cubicTo(topLeft.x - size.width * 0.1f, topLeft.y + size.height * 0.8f, topLeft.x - size.width * 0.1f, topLeft.y + size.height * 0.15f, middle, topLeft.y)
}

@Composable
private fun PlacedCount(kind: String, round: CountRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val density = LocalDensity.current
    val top = with(density) { 150.dp.toPx() }
    val box = with(density) { (if (round.goal > 5) 96.dp else 112.dp).toPx() }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val places = remember { countSpots(round, Random).map { Place(it) } }
    val ghosts = round.game == CountGame.LEAF || round.game == CountGame.SPOTS
    val done by remember { derivedStateOf { places.count { it.order > 0 } } }
    var extra by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    val numberPop = remember { Animatable(1f) }
    val leaf = remember(area) { leafPath(Offset(area.width * 0.04f, top * 0.95f), Size(area.width * 0.92f, (area.height - top) * 1.02f)) }

    fun at(place: Place) = Offset(
        x = (place.spot.x * area.width).coerceIn(box * 0.5f, (area.width - box * 0.5f).coerceAtLeast(box * 0.5f)),
        y = top + place.spot.y * (area.height - top),
    )

    LaunchedEffect(Unit) {
        if (!ghosts) places.forEachIndexed { i, place -> launch { delay(i * 50L); place.pop.animateTo(1f, Bouncy) } }
    }

    fun finish() {
        leaving = true
        scope.launch {
            delay(700)
            toys.sounds.play("chime", volume = 0.6f)
            if (round.game == CountGame.DOWN) {
                toys.sounds.say("all_gone")
                delay(1200)
            } else {
                toys.cheer(afterMs = 300)
                delay(1300)
                coroutineScope { places.forEachIndexed { i, place -> launch { delay(i * 60L); place.fly.animateTo(1f, tween(1100)) } } }
            }
            onDone(countOutcome(round, extra))
        }
    }

    fun take(place: Place) {
        place.order = done + 1
        val n = places.count { it.order > 0 }
        val goingDown = round.game == CountGame.DOWN
        when {
            goingDown -> scope.launch { place.fly.animateTo(1f, tween(900)) }
            ghosts -> scope.launch { place.pop.animateTo(1f, Bouncy) }
            else -> scope.wiggle(place.wiggle)
        }
        floaters.burst(at(place), Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
        scope.launch { numberPop.snapTo(1.25f); numberPop.animateTo(1f, Bouncy) }
        val said = if (goingDown) round.goal - n else n
        if (said > 0) toys.countAloud(said) else toys.buzz.play(Feel.SETTLE)
        if (n == places.size) finish()
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown { p ->
                val near = places.minBy { (at(it) - p).getDistance() }
                val free = places.filter { it.order == 0 }.minByOrNull { (at(it) - p).getDistance() }
                val reach = if (round.game == CountGame.SPOTS && p.y > top) Float.MAX_VALUE else box * 0.65f
                when {
                    leaving -> toys.buzz.play(Feel.SOFT)
                    free != null && (at(free) - p).getDistance() < reach -> take(free)
                    near.order > 0 && round.game != CountGame.DOWN && (at(near) - p).getDistance() < box * 0.6f -> {
                        extra++
                        scope.wiggle(near.wiggle)
                        toys.sounds.say("n${near.order}")
                        toys.buzz.play(Feel.TAP)
                    }
                    p.y < top -> {
                        val shown = when (round.game) {
                            CountGame.SPOTS, CountGame.NUMBER -> round.goal
                            CountGame.DOWN -> round.goal - done
                            CountGame.FREE, CountGame.TOUCH, CountGame.LEAF -> done
                        }
                        if (shown > 0) toys.sounds.say("n$shown")
                        toys.buzz.play(Feel.TAP)
                    }
                    else -> {
                        extra++
                        floaters.burst(p, Color(0xFFF2C14B), FloaterKind.STAR, count = 1)
                        toys.buzz.play(Feel.SOFT)
                    }
                }
            },
        ) {
            val image = Art[kind] ?: return@Canvas
            if (round.game == CountGame.LEAF) {
                drawFeltPath(leaf, leafGreen)
                drawLine(leafVein, Offset(size.width / 2, top * 1.1f), Offset(size.width / 2, size.height), 6.dp.toPx(), StrokeCap.Round)
            }
            places.forEach { place ->
                val spot = at(place)
                val f = place.fly.value
                val taken = place.order > 0
                if (ghosts && !taken) drawSprite(image, spot, box * 0.9f, alpha = 0.3f, shadow = false)
                if (round.game == CountGame.TOUCH && taken && f == 0f) drawCircle(Color(0xFFFFE07A).copy(alpha = 0.75f), box * 0.56f, spot)
                val center = Offset(spot.x + sin(f * 6f + spot.y) * 40f * f, spot.y - f * (spot.y + box))
                if (f < 1f && place.pop.value > 0f) {
                    rotate(place.wiggle.value * 14f, center) { drawSprite(image, center, box * 0.9f * place.pop.value, lift = f) }
                }
            }
            drawFloaters(floaters, box * 0.4f)
        }
        val goalFirst = round.game == CountGame.SPOTS
        val shown = when {
            goalFirst -> round.goal
            round.game == CountGame.DOWN -> round.goal - done
            else -> done
        }
        if (shown > 0) {
            BasicText(
                shown.toString(),
                style = rounded(110.sp, if (goalFirst) goalInk else Palette.ink.copy(alpha = 0.82f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .graphicsLayer { scaleX = numberPop.value; scaleY = numberPop.value },
            )
        }
    }
}

@Composable
fun CountBoard() {
    val climber = rememberClimber(Climb.COUNT)
    var played by remember { mutableIntStateOf(0) }
    var round by remember { mutableStateOf(countRound(climber.level, null, Random)) }
    val kind = countKinds[played % countKinds.size]

    fun next(outcome: Outcome) {
        climber.finish(outcome)
        round = countRound(climber.level, round.goal, Random)
        played++
    }
    key(played) {
        when (round.game) {
            CountGame.FREE, CountGame.NUMBER -> FreeCount(kind, round, ::next)
            CountGame.TOUCH, CountGame.LEAF, CountGame.SPOTS, CountGame.DOWN -> PlacedCount(kind, round, ::next)
        }
    }
}
