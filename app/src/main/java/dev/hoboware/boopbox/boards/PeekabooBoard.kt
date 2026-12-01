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

internal fun peekabooCount(level: Int) = if (level >= 3) 5 else 3

internal fun peekabooShuffle(count: Int, rng: Random): List<Int> {
    val slots = List(count) { it }
    while (true) {
        val moved = slots.shuffled(rng)
        if (slots.none { moved[it] == it }) return moved
    }
}

internal fun peekabooTarget(count: Int, previous: Int?, rng: Random) = (0 until count).filter { it != previous }.random(rng)

@Composable
fun PeekabooBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val open = remember { mutableStateListOf(false, false, false, false, false) }
    val lift = remember { hides.map { Animatable(0f) } }
    val wiggles = remember { hides.map { Animatable(0f) } }
    var target by remember { mutableStateOf<Int?>(null) }
    var arranging by remember { mutableStateOf(false) }
    var moves by remember { mutableStateOf<List<Int>?>(null) }
    var travel by remember { mutableFloatStateOf(0f) }
    var order by remember { mutableStateOf(hides.indices.toList()) }

    fun close(h: Int) {
        open[h] = false
        scope.launch { lift[h].animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 260f)) }
    }

    val challenges = rememberChallenges("peekaboo", top = 3) { asked ->
        val seen = peekabooCount(asked)
        val next = peekabooTarget(seen, target, Random)
        target = null
        arranging = true
        scope.launch {
            if (open.any { it }) {
                toys.sounds.hush()
                toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
                open.indices.filter { open[it] }.forEach { close(it) }
                delay(700)
            }
            if (asked >= 2) repeat(2) {
                val to = peekabooShuffle(seen, Random)
                moves = to
                toys.sounds.play("whoosh", volume = 0.5f)
                animate(0f, 1f, animationSpec = tween(650)) { value, _ -> travel = value }
                val before = order.filter { it < seen }
                order = List(seen) { slot -> before[to.indexOf(slot)] } + order.filter { it >= seen }
                moves = null
                travel = 0f
                delay(150)
            }
            target = next
            arranging = false
            toys.sayLine("who_says", "call_${hides[next].animal}")
        }
    }
    val shown = order.filter { it < peekabooCount(challenges.level) }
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
                    val to = moves?.get(slot) ?: slot
                    if (to != slot) {
                        translationY = (to - slot) * size.height * travel
                        translationX = (if (to > slot) 1f else -1f) * size.width * 0.2f * kotlin.math.sin(travel * Math.PI.toFloat())
                    }
                }.onSizeChanged { rowSize = it }.onEachDown(h) {
                    if (arranging) return@onEachDown
                    open[h] = !open[h]
                    scope.launch {
                        lift[h].animateTo(if (open[h]) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
                    }
                    if (open[h]) {
                        toys.sounds.play("whoosh", volume = 0.7f)
                        toys.sounds.call("call_${hide.animal}", volume = 0.8f)
                        toys.sounds.say("peekaboo", afterMs = toys.sounds.lengthOf("call_${hide.animal}") + 150)
                        scope.wiggle(wiggles[h])
                        floaters.burst(Offset(rowSize.width / 2f, rowSize.height * 0.45f), Color(0xFFE88AA0), FloaterKind.HEART)
                        toys.buzz.play(Feel.animal(hide.animal))
                        val asked = target
                        if (challenges.asking && asked != null) {
                            if (h == asked) {
                                challenges.right()
                            } else {
                                challenges.wrong()
                                scope.launch { delay(1100); if (open[h]) close(h) }
                            }
                        }
                    } else {
                        toys.sounds.hush()
                        toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
                        toys.buzz.play(Feel.SLIDE)
                    }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val animal = Art[hide.animal] ?: return@Canvas
                    val cover = Art[hide.cover] ?: return@Canvas
                    val box = size.minDimension * 0.95f
                    val spot = Offset(size.width * 0.5f, size.height * 0.52f)
                    val l = lift[h].value
                    val away = if (hide.side < 0) -1f else 1f
                    rotate(wiggles[h].value * 10f, spot) {
                        drawSprite(animal, spot, box * 0.8f * (0.85f + 0.15f * l.coerceIn(0f, 1f)))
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
