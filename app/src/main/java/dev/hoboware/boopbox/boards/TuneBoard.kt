package dev.hoboware.boopbox.boards

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun tuneFor(level: Int, rng: Random): List<Int> {
    val length = level + 1
    val bars = if (level == 1) listOf(1, 4, 7) else barColors.indices.toList()
    val tune = mutableListOf(bars.random(rng))
    while (tune.size < length) tune += bars.filter { it != tune.last() }.random(rng)
    return tune
}

@Composable
fun TuneBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("tune", top = 4) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val tune = remember(round) { tuneFor(ladder.level, Random) }
    var heard by remember(round) { mutableIntStateOf(0) }
    var listening by remember(round) { mutableStateOf(true) }
    val wiggles = remember { barColors.map { Animatable(0f) } }
    val glow = remember { barColors.map { Animatable(0f) } }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }

    fun ring(bar: Int) {
        toys.sounds.play("xylo_${bar + 1}")
        scope.wiggle(wiggles[bar])
        scope.launch { glow[bar].snapTo(1f); glow[bar].animateTo(0f, tween(500)) }
    }

    var replay by remember { mutableStateOf<Job?>(null) }

    fun play(intro: String, afterMs: Long) {
        listening = true
        heard = 0
        replay?.cancel()
        replay = scope.launch {
            delay(afterMs)
            toys.sayLine(intro)
            delay(1300)
            tune.forEach { ring(it); delay(650) }
            delay(250)
            toys.sayLine("tune_your_turn")
            Prompt.again = { play("tune_listen", 0L) }
            listening = false
        }
    }

    LaunchedEffect(round) { play("tune_listen", 350L) }

    Canvas(
        Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp).onSizeChanged { area = it }.onEachDown(round) { p ->
            if (area.height == 0) return@onEachDown
            val bar = barColors.size - 1 - (p.y / area.height * barColors.size).toInt().coerceIn(0, barColors.size - 1)
            ring(bar)
            if (listening) return@onEachDown
            if (bar == tune[heard]) {
                heard++
                if (heard == tune.size) {
                    listening = true
                    ladder.endRound()
                    toys.cheer(afterMs = 500)
                    floaters.burst(Offset(area.width / 2f, area.height / 2f), Color(0xFFF2C14B), FloaterKind.NOTE, count = 5)
                    scope.launch { delay(NEXT_ROUND_MS + 600); round++ }
                }
            } else {
                ladder.miss()
                toys.notQuite()
                play("tune_hint", 500L)
            }
        },
    ) {
        drawXylophone(wiggles.map { it.value }, glow.map { it.value })
        drawFloaters(floaters, size.height / barColors.size * 1.1f)
    }
}

@Composable
fun ComposerBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val wiggles = remember { barColors.map { Animatable(0f) } }
    val glow = remember { barColors.map { Animatable(0f) } }
    val notes = remember { mutableStateListOf<Pair<Int, Long>>() }
    var recordingSince by remember { mutableStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var area by remember { mutableStateOf(IntSize.Zero) }

    fun ring(bar: Int) {
        toys.sounds.play("xylo_${bar + 1}")
        scope.wiggle(wiggles[bar])
        scope.launch { glow[bar].snapTo(1f); glow[bar].animateTo(0f, tween(500)) }
    }

    LaunchedEffect(Unit) { delay(350); toys.sayLine("compose_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(end = 84.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ComposerKey(if (recordingSince > 0) "■" else "●", Color(0xFFF29B9B), "compose_record") {
                if (playing) return@ComposerKey
                if (recordingSince > 0) recordingSince = 0L else { notes.clear(); recordingSince = SystemClock.uptimeMillis() }
                toys.buzz.play(Feel.TAP)
            }
            ComposerKey("▶", Color(0xFFA8D58A), "compose_play") {
                if (playing || notes.isEmpty()) return@ComposerKey
                recordingSince = 0L
                playing = true
                scope.launch {
                    var last = 0L
                    for ((bar, at) in notes) {
                        delay((at - last).coerceIn(0L, 1500L))
                        last = at
                        ring(bar)
                    }
                    delay(400)
                    playing = false
                }
            }
        }
        Canvas(
            Modifier.weight(1f).fillMaxWidth().onSizeChanged { area = it }.onEachDown { p ->
                if (area.height == 0 || playing) return@onEachDown
                val bar = barColors.size - 1 - (p.y / area.height * barColors.size).toInt().coerceIn(0, barColors.size - 1)
                ring(bar)
                if (recordingSince > 0 && notes.size < 32) notes += bar to (SystemClock.uptimeMillis() - recordingSince)
            },
        ) {
            drawXylophone(wiggles.map { it.value }, glow.map { it.value })
        }
    }
}

@Composable
private fun ComposerKey(label: String, color: Color, tag: String, onTap: () -> Unit) {
    Box(
        Modifier.size(72.dp).testTag(tag).onEachDown { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawFeltRoundRect(color, Offset.Zero, size, size.minDimension * 0.3f) }
        BasicText(label, style = rounded(34.sp, Palette.ink))
    }
}
