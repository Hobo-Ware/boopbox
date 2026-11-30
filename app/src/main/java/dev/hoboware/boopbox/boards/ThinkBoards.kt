package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Maths
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MoreBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("more", top = 4) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val pair = remember(round) { Maths.compare(ladder.level, Random) }
    val level = remember(round) { ladder.level }
    var solved by remember(round) { mutableStateOf(false) }
    val item = Art[countables[(round + 2) % countables.size]]
    val wobble = remember { listOf(Animatable(0f), Animatable(0f)) }
    val pop = remember { listOf(Animatable(1f), Animatable(1f)) }
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(round) { delay(350); toys.sayLine("which_more") }

    fun plate(side: Int): Rect {
        val w = area.width / 2f
        return Rect(side * w + w * 0.06f, area.height * 0.12f, side * w + w * 0.94f, area.height * 0.88f)
    }

    Box(Modifier.fillMaxSize().padding(12.dp)) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) { p ->
                val side = if (p.x < area.width / 2f) 0 else 1
                val count = if (side == 0) pair.left else pair.right
                val other = if (side == 0) pair.right else pair.left
                when {
                    solved -> Unit
                    count > other -> {
                        solved = true
                        ladder.endRound()
                        scope.launch { pop[side].snapTo(1.12f); pop[side].animateTo(1f, Bouncy) }
                        toys.sayNumber(count)
                        toys.cheer(afterMs = 700)
                        floaters.burst(plate(side).center, Color(0xFFF2C14B), FloaterKind.STAR, count = 4)
                        scope.launch { delay(NEXT_ROUND_MS + 400); round++ }
                    }
                    else -> {
                        ladder.miss()
                        toys.notQuite()
                        scope.wiggle(wobble[side])
                    }
                }
            },
        ) {
            listOf(pair.left, pair.right).forEachIndexed { side, count ->
                val r = plate(side)
                val shake = wobble[side].value * 16f * sin(wobble[side].value * 20f)
                val s = pop[side].value
                val box = Rect(
                    r.center.x - r.width * s / 2 + shake, r.center.y - r.height * s / 2,
                    r.center.x + r.width * s / 2 + shake, r.center.y + r.height * s / 2,
                )
                val glow = solved && count > (if (side == 0) pair.right else pair.left)
                drawFeltRoundRect(if (glow) Color(0xFFFFF1B8) else Color(0xFFFFFAF2), box.topLeft, Size(box.width, box.height), box.width * 0.18f)
                if (level < 4 && item != null) {
                    val inner = Rect(box.left + box.width * 0.08f, box.top + box.height * 0.06f, box.right - box.width * 0.08f, box.bottom - box.height * 0.06f)
                    val (spots, cell) = groupSpots(count, inner, perRow = if (level >= 3) 3 else 2, minRows = if (level >= 3) 4 else 3)
                    drawGroup(item, spots, cell)
                }
            }
            drawFloaters(floaters, size.minDimension * 0.14f)
        }
        if (level >= 4) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                listOf(pair.left, pair.right).forEach { n ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BasicText(n.toString(), style = rounded(110.sp, Palette.ink))
                    }
                }
            }
        }
    }
}

private val segmentColors = listOf(Color(0xFF9ED17A), Color(0xFFB8DE8F))

@Composable
fun MissingBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("missing", top = 4) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val gap = remember(round) { Maths.missing(ladder.level, Random) }
    var solved by remember(round) { mutableStateOf(false) }
    val hops = remember(round) { List(gap.run.size) { Animatable(0f) } }
    val floaters = rememberFloaters()

    LaunchedEffect(round) { delay(350); toys.sayLine("missing") }
    LaunchedEffect(solved) {
        if (!solved) return@LaunchedEffect
        delay(500)
        gap.run.forEachIndexed { i, n ->
            launch { hops[i].animateTo(1f, androidx.compose.animation.core.tween(120)); hops[i].animateTo(0f, Bouncy) }
            toys.sayNumber(n)
            delay(560)
        }
        toys.cheer(afterMs = 100)
        delay(NEXT_ROUND_MS)
        round++
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Canvas(Modifier.size(52.dp)) {
                    Art["caterpillar"]?.let { drawSprite(it, center, size.minDimension * 1.25f, shadow = false) }
                        ?: drawFeltCircle(Color(0xFF7DBF5E), size.minDimension / 2, center)
                }
                gap.run.forEachIndexed { i, n ->
                    val open = i == gap.hole && !solved
                    Box(
                        Modifier
                            .size(54.dp)
                            .graphicsLayer {
                                translationY = sin(i * 1.3f) * 14f - hops[i].value * 30f
                            }
                            .onEachDown(round) {
                                scope.hop(hops[i])
                                if (!open) toys.sayNumber(n) else toys.buzz.play(Feel.TAP)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.size(54.dp)) {
                            drawFeltCircle(if (open) Color(0xFFFFF7E6) else segmentColors[i % 2], size.minDimension / 2, center)
                        }
                        BasicText(if (open) "?" else n.toString(), style = rounded(if (n >= 100) 22.sp else 28.sp, Palette.ink))
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) { drawFloaters(floaters, size.minDimension * 0.14f) }
        }
        AnswerRow(
            gap.choices, gap.run[gap.hole], solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.buzz.play(Feel.HAPPY)
                toys.sounds.play("chime", volume = 0.6f)
                floaters.burst(Offset(360f, 300f), Color(0xFFF2C14B), FloaterKind.STAR, count = 3)
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 500) { toys.sayLine("missing_hint") }
            },
        )
    }
}

private val patternItems = listOf("strawberry", "daisy", "fish", "ladybug", "star", "heart", "moon", "apple", "duck", "car")

@Composable
fun PatternBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("pattern", top = 5) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val kinds = remember(round) { patternItems.shuffled(Random).take(4) }
    val pattern = remember(round) { Maths.pattern(ladder.level, kinds.size, Random) }
    var solved by remember(round) { mutableStateOf(false) }
    val hops = remember(round) { List(pattern.cells.size + 1) { Animatable(0f) } }
    val drop = remember(round) { Animatable(0f) }

    LaunchedEffect(round) { delay(350); toys.sayLine("whats_next") }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                (0 until 2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0 until 4).forEach { col ->
                            val i = row * 4 + col
                            val last = i == pattern.cells.size
                            val name = if (last) kinds[pattern.answer] else kinds[pattern.cells[i]]
                            Box(
                                Modifier
                                    .size(76.dp)
                                    .graphicsLayer { translationY = -hops[i].value * 24f }
                                    .onEachDown(round) {
                                        scope.hop(hops[i])
                                        toys.buzz.play(Feel.TAP)
                                        toys.sounds.play("pop_${(i % 4) + 1}", volume = 0.5f)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.size(76.dp)) {
                                    if (last) {
                                        drawFeltCircle(Color(0xFFFFF7E6), size.minDimension * 0.46f, center)
                                        Art[name]?.let { drawSprite(it, Offset(center.x, center.y - (1f - drop.value) * 120f), size.minDimension * 0.8f, alpha = drop.value, shadow = false) }
                                    } else {
                                        Art[name]?.let { drawSprite(it, center, size.minDimension * 0.86f) }
                                    }
                                }
                                if (last && !solved) BasicText("?", style = rounded(40.sp, Palette.inkSoft))
                            }
                        }
                    }
                }
            }
        }
        ChoiceRow(
            pattern.choices, pattern.answer, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            size = 100.dp,
            onRight = {
                solved = true
                ladder.endRound()
                toys.cheer()
                scope.launch {
                    drop.animateTo(1f, Bouncy)
                    hops.forEachIndexed { i, h -> launch { delay(i * 70L); h.animateTo(1f, androidx.compose.animation.core.tween(120)); h.animateTo(0f, Bouncy) } }
                    delay(NEXT_ROUND_MS + 300)
                    round++
                }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
            },
        ) { k ->
            Canvas(Modifier.size(74.dp)) { Art[kinds[k]]?.let { drawSprite(it, center, size.minDimension, shadow = false) } }
        }
    }
}
