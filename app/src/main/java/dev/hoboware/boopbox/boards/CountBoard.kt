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

internal const val COUNT_LEVELS = 4

private const val SETTLE_MS = 900L

internal fun countTaskRange(level: Int) = when (level) {
    1 -> 1..3
    2 -> 2..5
    3 -> 4..7
    else -> 6..10
}

internal fun countTarget(level: Int, previous: Int?, rng: Random): Int = countTaskRange(level).filter { it != previous }.random(rng)

internal fun countJudged(count: Int, target: Int): Boolean? = when {
    count == target -> true
    count > target -> false
    else -> null
}

private class Counted(val at: Offset) {
    val pop = Animatable(0f)
    val wiggle = Animatable(0f)
    val fly = Animatable(0f)
}

@Composable
fun CountBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val items = remember { mutableStateListOf<Counted>() }
    var round by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    val numberPop = remember { Animatable(1f) }
    val density = LocalDensity.current
    val box = with(density) { 122.dp.toPx() }
    val top = with(density) { 150.dp.toPx() }
    val kind = countKinds[round % countKinds.size]
    var area by remember { mutableStateOf(IntSize.Zero) }
    val floaters = rememberFloaters()
    var target by remember { mutableStateOf<Int?>(null) }
    var lastTarget by remember { mutableStateOf<Int?>(null) }
    var settle by remember { mutableStateOf<Job?>(null) }

    suspend fun sweepAway() {
        leaving = true
        coroutineScope {
            items.forEachIndexed { i, bit -> launch { delay(i * 60L); bit.fly.animateTo(1f, tween(1100)) } }
        }
        items.clear()
        leaving = false
    }

    val challenges = rememberChallenges("count", COUNT_LEVELS) { level ->
        scope.launch {
            target = null
            while (leaving) delay(100L)
            if (items.isNotEmpty()) sweepAway()
            val n = countTarget(level, lastTarget, Random)
            lastTarget = n
            target = n
            toys.sayLine("count_to_$n")
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown { p ->
                if (leaving) return@onEachDown
                if (p.y < top) {
                    if (items.isNotEmpty()) {
                        scope.launch { numberPop.snapTo(1.25f); numberPop.animateTo(1f, Bouncy) }
                        toys.sounds.say("n${items.size}")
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
                        toys.sounds.play("plink_${hit + 1}", volume = 0.6f)
                        toys.buzz.count(hit + 1)
                    }
                    items.size < 10 -> {
                        val spot = freeSpot(p, items.map { it.at }, box, top, area.width.toFloat(), area.height.toFloat())
                        val bit = Counted(spot)
                        items.add(bit)
                        val n = items.size
                        scope.launch { bit.pop.animateTo(1f, Bouncy) }
                        floaters.burst(spot, Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
                        scope.launch { numberPop.snapTo(1.25f); numberPop.animateTo(1f, Bouncy) }
                        toys.sounds.play("plink_$n", volume = 0.7f)
                        toys.sounds.say("n$n", interrupt = true)
                        toys.buzz.count(n)
                        val goal = target
                        settle?.cancel()
                        if (challenges.asking && goal != null) {
                            when (countJudged(n, goal)) {
                                true -> settle = scope.launch { delay(SETTLE_MS); challenges.right() }
                                false -> {
                                    challenges.wrong()
                                    scope.launch {
                                        delay(SETTLE_MS)
                                        sweepAway()
                                        delay(400L)
                                        toys.sayLine("count_to_$goal")
                                    }
                                }
                                null -> Unit
                            }
                        }
                    }
                    else -> {
                        leaving = true
                        toys.sounds.say("all_gone", interrupt = true)
                        toys.sounds.play("chime", volume = 0.6f)
                        toys.buzz.play(Feel.WIPE)
                        scope.launch {
                            items.forEachIndexed { i, bit ->
                                launch { delay(i * 60L); bit.fly.animateTo(1f, tween(1100)) }
                            }
                            delay(items.size * 60L + 1150)
                            items.clear()
                            round++
                            leaving = false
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
        if (challenges.asking) {
            target?.let { goal ->
                BasicText(
                    goal.toString(),
                    style = rounded(64.sp, Palette.ink.copy(alpha = 0.3f)),
                    modifier = Modifier.align(Alignment.TopStart).padding(top = 14.dp, start = 24.dp),
                )
            }
        }
        if (items.isNotEmpty()) {
            BasicText(
                items.size.toString(),
                style = rounded(110.sp, Palette.ink.copy(alpha = 0.82f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .graphicsLayer { scaleX = numberPop.value; scaleY = numberPop.value },
            )
        }
    }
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
