package dev.hoboware.boopbox.boards

import androidx.compose.ui.unit.IntSize

import androidx.compose.ui.layout.onSizeChanged

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.ui.graphics.Color

import dev.hoboware.boopbox.ui.rememberFloaters

import dev.hoboware.boopbox.ui.drawFloaters

import dev.hoboware.boopbox.ui.FloaterKind

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.random.Random
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch

internal data class Hide(val cover: String, val animal: String, val side: Float)

internal val hides = listOf(
    Hide("blanket", "cat", -0.18f),
    Hide("bush", "frog", 0.18f),
    Hide("box", "chick", -0.18f),
    Hide("basket", "duck", 0.18f),
    Hide("sack", "pig", -0.18f),
)

internal class PeekRound(val covers: Int, val movesHouse: Boolean = false, val swaps: Int = 0, val swapMs: Int = 700)

internal fun peekRound(level: Int) = when (level) {
    1 -> PeekRound(covers = 3)
    2 -> PeekRound(covers = 3, movesHouse = true)
    3 -> PeekRound(covers = 5, movesHouse = true)
    4 -> PeekRound(covers = 3, swaps = 1)
    else -> PeekRound(covers = 5, swaps = 3, swapMs = 480)
}

internal fun hidingPlaces(round: PeekRound, before: List<String?>, rng: Random): List<String?> {
    val animals = hides.take(round.covers).map { it.animal }
    if (round.swaps > 0) {
        val last = before.indexOfFirst { it != null }.takeIf { before.count { animal -> animal != null } == 1 }
        val home = animals.indices.filter { it != last }.random(rng)
        return animals.indices.map { if (it == home) animals.random(rng) else null }
    }
    if (!round.movesHouse) return animals
    while (true) {
        val moved = animals.shuffled(rng)
        if (moved.indices.none { moved[it] == before.getOrNull(it) }) return moved
    }
}

internal fun slotSwaps(round: PeekRound, start: Int, rng: Random): List<Pair<Int, Int>> {
    val first = start to (0 until round.covers).filter { it != start }.random(rng)
    return generateSequence(first) { last ->
        val pairs = (0 until round.covers).flatMap { a -> (a + 1 until round.covers).map { a to it } }
        pairs.filter { it.toList().toSet() != last.toList().toSet() }.random(rng)
    }.take(round.swaps).toList()
}

internal fun peekOutcome(round: PeekRound, misses: Int) = when {
    round.swaps == 0 || misses == 0 -> Outcome.GOOD
    misses == 1 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private const val ALL_FOUND_MS = 2_200L
private const val EMPTY_OPEN_MS = 1_100L

@Composable
fun PeekabooBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val climber = rememberClimber(Climb.PEEKABOO)
    var round by remember { mutableStateOf(peekRound(climber.level)) }
    var played by remember { mutableIntStateOf(0) }
    val open = remember { mutableStateListOf(false, false, false, false, false) }
    val lift = remember { hides.map { Animatable(0f) } }
    val wiggles = remember { hides.map { Animatable(0f) } }
    val seen = remember { mutableStateListOf<Int>() }
    var hiding by remember { mutableStateOf(hidingPlaces(round, hides.map { it.animal }, Random)) }
    var misses by remember { mutableIntStateOf(0) }
    var resting by remember { mutableStateOf(false) }
    var arranging by remember { mutableStateOf(round.swaps > 0) }
    var moves by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var travel by remember { mutableFloatStateOf(0f) }
    var order by remember { mutableStateOf(hides.indices.toList()) }

    fun close(h: Int) {
        open[h] = false
        scope.launch { lift[h].animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 260f)) }
    }

    suspend fun closeAll() {
        if (open.none { it }) return
        toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
        open.indices.filter { open[it] }.forEach { close(it) }
        delay(600)
    }

    fun nextRound(outcome: Outcome) {
        resting = true
        scope.launch {
            delay(ALL_FOUND_MS)
            val before = climber.level
            climber.finish(outcome)
            val sameFreePlay = climber.level == before && !round.movesHouse && round.swaps == 0
            if (!sameFreePlay) {
                arranging = true
                closeAll()
                round = peekRound(climber.level)
                order = hides.indices.toList()
                hiding = hidingPlaces(round, hiding, Random)
                arranging = round.swaps > 0
                played++
            }
            misses = 0
            seen.clear()
            resting = false
        }
    }

    LaunchedEffect(played) {
        if (round.swaps == 0) return@LaunchedEffect
        val home = hiding.indexOfFirst { it != null }
        delay(700)
        toys.sounds.play("whoosh", volume = 0.6f)
        toys.sounds.call("call_${hiding[home]}", volume = 0.8f)
        lift[home].animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f))
        delay(1100)
        lift[home].animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 260f))
        delay(350)
        slotSwaps(round, order.indexOf(home), Random).forEach { (from, to) ->
            moves = from to to
            toys.sounds.play("whoosh", volume = 0.5f)
            animate(0f, 1f, animationSpec = tween(round.swapMs)) { value, _ -> travel = value }
            order = swappedPair(order, from, to)
            moves = null
            travel = 0f
            delay(120)
        }
        arranging = false
    }
    val shown = order.filter { it < round.covers }
    Column(
        Modifier.fillMaxSize().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        shown.forEachIndexed { slot, h ->
            val hide = hides[h]
            val floaters = rememberFloaters()
            var rowSize by remember { mutableStateOf(IntSize.Zero) }
            Box(
                Modifier.fillMaxWidth().weight(1f).graphicsLayer {
                    val to = moves?.let { (a, b) -> when (slot) { a -> b; b -> a; else -> slot } } ?: slot
                    if (to != slot) {
                        translationY = (to - slot) * size.height * travel
                        translationX = (if (to > slot) 1f else -1f) * size.width * 0.2f * kotlin.math.sin(travel * Math.PI.toFloat())
                    }
                }.onSizeChanged { rowSize = it }.onEachDown(h) {
                    if (arranging) {
                        scope.wiggle(wiggles[h])
                        toys.buzz.play(Feel.SOFT)
                        return@onEachDown
                    }
                    open[h] = !open[h]
                    scope.launch {
                        lift[h].animateTo(if (open[h]) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
                    }
                    val animal = hiding.getOrNull(h)
                    if (open[h] && animal == null) {
                        toys.sounds.play("whoosh", volume = 0.7f)
                        toys.buzz.play(Feel.SLIDE)
                        if (!resting && h !in seen) {
                            seen.add(h)
                            misses++
                        }
                        scope.launch { delay(EMPTY_OPEN_MS); if (open[h]) close(h) }
                    } else if (open[h] && animal != null) {
                        toys.sounds.play("whoosh", volume = 0.7f)
                        toys.sounds.call("call_$animal", volume = 0.8f)
                        toys.sounds.say("peekaboo", afterMs = toys.sounds.lengthOf("call_$animal") + 150)
                        scope.wiggle(wiggles[h])
                        floaters.burst(Offset(rowSize.width / 2f, rowSize.height * 0.45f), Color(0xFFE88AA0), FloaterKind.HEART)
                        toys.buzz.play(Feel.animal(animal))
                        if (h !in seen) seen.add(h)
                        if (!resting && (round.swaps > 0 || seen.size == round.covers)) nextRound(peekOutcome(round, misses))
                    } else {
                        toys.sounds.hush()
                        toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
                        toys.buzz.play(Feel.SLIDE)
                    }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val animal = hiding.getOrNull(h)?.let { Art[it] }
                    val cover = Art[hide.cover] ?: return@Canvas
                    val box = size.minDimension * 0.95f
                    val spot = Offset(size.width * 0.5f, size.height * 0.52f)
                    val l = lift[h].value
                    val away = if (hide.side < 0) -1f else 1f
                    rotate(wiggles[h].value * 10f, spot) {
                        if (animal != null) drawSprite(animal, spot, box * 0.8f * (0.85f + 0.15f * l.coerceIn(0f, 1f)))
                    }
                    val coverAt = Offset(
                        spot.x + away * l * size.width * 0.39f,
                        spot.y + l * size.height * 0.1f - kotlin.math.sin(l.coerceIn(0f, 1f) * Math.PI.toFloat()) * size.height * 0.22f,
                    )
                    rotate(l * 24f * away, coverAt) {
                        drawSprite(cover, coverAt, box * (1f - 0.42f * l.coerceIn(0f, 1f)), lift = kotlin.math.sin(l.coerceIn(0f, 1f) * Math.PI.toFloat()) * 0.6f)
                    }
                    drawFloaters(floaters, size.minDimension * 0.22f)
                }
            }
        }
    }
}
