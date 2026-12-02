package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val ribbonColors = listOf(Color(0xFFE2553F), Color(0xFF5B9BD5), Color(0xFF8CC269), Color(0xFFB36BB3))

internal fun ribbons(level: Int, rng: Random): List<Int> =
    if (level == 1) (3..9).shuffled(rng).take(3) else listOf(rng.nextInt(2, if (level == 2) 7 else 11))

@Composable
fun MeasureBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("measure", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val lengths = remember(round) { ribbons(level, Random) }
    val ordering = level == 1
    val order = remember(round) { lengths.indices.sortedBy { lengths[it] } }
    val tapped = remember(round) { mutableStateListOf<Int>() }
    var solved by remember(round) { mutableStateOf(false) }
    val wobble = remember(round) { List(lengths.size) { Animatable(0f) } }
    val options = remember(round) { if (ordering) emptyList() else numberChoices(lengths[0], 1, 12, Random) }
    var area by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(round) { delay(350); toys.sayLine(if (ordering) "measure_order_q" else "measure_count_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Canvas(
            Modifier.weight(1f).fillMaxWidth().onSizeChanged { area = it }.onEachDown(round) { p ->
                if (!ordering || solved) return@onEachDown
                val row = (p.y / (area.height / lengths.size.toFloat())).toInt().coerceIn(0, lengths.lastIndex)
                if (row in tapped) return@onEachDown
                if (row == order[tapped.size]) {
                    tapped += row
                    toys.sounds.play("plink_${tapped.size}", volume = 0.5f)
                    if (tapped.size == lengths.size) {
                        solved = true
                        ladder.endRound()
                        toys.cheer()
                        scope.launch { delay(NEXT_ROUND_MS + 300); round++ }
                    }
                } else {
                    ladder.miss()
                    toys.notQuite()
                    scope.launch { wobble[row].snapTo(1f); wobble[row].animateTo(0f, tween(400)) }
                    toys.sayLine("measure_order_hint")
                }
            },
        ) {
            val unit = size.width * 0.85f / 11f
            val left = size.width * 0.06f
            val rowH = size.height / lengths.size
            lengths.forEachIndexed { i, len ->
                val y = rowH * i + rowH * 0.3f
                val shake = wobble[i].value * 10f
                val glow = i in tapped
                drawFeltRoundRect(if (glow) Color(0xFFFFE07A) else ribbonColors[i % ribbonColors.size], Offset(left + shake, y), Size(unit * len, rowH * 0.22f), rowH * 0.08f)
                if (!ordering) {
                    (0 until 11).forEach { k ->
                        drawFeltRoundRect(if (k % 2 == 0) Color(0xFFF2C14B) else Color(0xFFF08A3C), Offset(left + k * unit, y + rowH * 0.3f), Size(unit - 3f, unit - 3f), unit * 0.15f)
                    }
                }
            }
        }
        if (!ordering) {
            AnswerRow(
                options, lengths[0], solved,
                modifier = Modifier.padding(bottom = 18.dp),
                onRight = {
                    solved = true
                    ladder.endRound()
                    toys.sayNumber(lengths[0])
                    toys.cheer(afterMs = 800)
                    scope.launch { delay(NEXT_ROUND_MS + 400); round++ }
                },
                onWrong = {
                    ladder.miss()
                    toys.notQuite()
                    Prompt.later(scope, 400) { toys.sayLine("measure_hint") }
                },
            )
        }
    }
}

enum class Step(val dx: Int, val dy: Int, val glyph: String) { UP(0, -1, "↑"), DOWN(0, 1, "↓"), LEFT(-1, 0, "←"), RIGHT(1, 0, "→") }

class BugLevel(val size: Int, val start: Pair<Int, Int>, val leaf: Pair<Int, Int>, val rocks: Set<Pair<Int, Int>>)

internal fun shortestSteps(level: BugLevel): Int? {
    val seen = mutableMapOf(level.start to 0)
    val queue = ArrayDeque(listOf(level.start))
    while (queue.isNotEmpty()) {
        val at = queue.removeFirst()
        if (at == level.leaf) return seen[at]
        Step.entries.forEach { s ->
            val next = at.first + s.dx to at.second + s.dy
            if (next.first in 0 until level.size && next.second in 0 until level.size && next !in level.rocks && next !in seen) {
                seen[next] = seen.getValue(at) + 1
                queue.addLast(next)
            }
        }
    }
    return null
}

internal fun bugLevel(level: Int, rng: Random): BugLevel {
    val size = if (level == 1) 3 else 4
    val rocks = if (level >= 3) 2 else 0
    while (true) {
        val cells = (0 until size).flatMap { x -> (0 until size).map { y -> x to y } }.shuffled(rng)
        val start = cells[0]
        val leaf = cells[1]
        val candidate = BugLevel(size, start, leaf, cells.drop(2).take(rocks).toSet())
        val steps = shortestSteps(candidate) ?: continue
        if (steps in 2..(if (level == 1) 3 else 5)) return candidate
    }
}

internal fun runSteps(level: BugLevel, steps: List<Step>): List<Pair<Int, Int>> {
    val path = mutableListOf(level.start)
    for (s in steps) {
        val at = path.last()
        val next = at.first + s.dx to at.second + s.dy
        if (next.first !in 0 until level.size || next.second !in 0 until level.size || next in level.rocks) break
        path += next
    }
    return path
}

@Composable
fun BugCoderBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("bug", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val grid = remember(round) { bugLevel(ladder.level, Random) }
    val program = remember(round) { mutableStateListOf<Step>() }
    var bug by remember(round) { mutableStateOf(grid.start) }
    var running by remember(round) { mutableStateOf(false) }
    val bugArt = Art["ladybug"]
    val leafArt = Art["leaf"] ?: Art["bush"]

    LaunchedEffect(round) { delay(350); toys.sayLine("bug_q") }

    fun run() {
        if (running || program.isEmpty()) return
        running = true
        scope.launch {
            val path = runSteps(grid, program)
            for (cell in path.drop(1)) {
                bug = cell
                toys.sounds.play("pop_${(path.indexOf(cell) % 4) + 1}", volume = 0.5f)
                toys.buzz.play(Feel.TAP)
                delay(420)
            }
            if (bug == grid.leaf) {
                ladder.endRound()
                toys.cheer()
                delay(NEXT_ROUND_MS + 400)
                round++
            } else {
                ladder.miss()
                toys.notQuite()
                toys.sayLine(if (path.size < program.size + 1) "bug_hint_bump" else "bug_hint")
                delay(1400)
                bug = grid.start
                running = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val cell = minOf(size.width, size.height) / grid.size
            val left = (size.width - cell * grid.size) / 2
            val top = (size.height - cell * grid.size) / 2
            for (x in 0 until grid.size) for (y in 0 until grid.size) {
                drawFeltRoundRect(if ((x + y) % 2 == 0) Color(0xFFB8DE8F) else Color(0xFF9ED17A), Offset(left + x * cell + 3f, top + y * cell + 3f), Size(cell - 6f, cell - 6f), cell * 0.14f)
                if (x to y in grid.rocks) drawFeltCircle(Color(0xFF9A8F86), cell * 0.32f, Offset(left + (x + 0.5f) * cell, top + (y + 0.5f) * cell))
            }
            fun center(c: Pair<Int, Int>) = Offset(left + (c.first + 0.5f) * cell, top + (c.second + 0.5f) * cell)
            leafArt?.let { drawSprite(it, center(grid.leaf), cell * 0.8f) }
            bugArt?.let { drawSprite(it, center(bug), cell * 0.7f) }
        }
        Row(Modifier.fillMaxWidth().height(52.dp).padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
            program.forEach { BasicText(it.glyph, style = rounded(32.sp, Palette.ink), modifier = Modifier.padding(horizontal = 4.dp)) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Step.entries.forEach { s ->
                StepKey(s.glyph, Color(0xFF8CC5E8), "bug_${s.name.lowercase()}") {
                    if (!running && program.size < 8) { program += s; toys.buzz.play(Feel.TAP) }
                }
            }
            StepKey("⌫", Color(0xFFF29B9B), "bug_back") { if (!running && program.isNotEmpty()) program.removeAt(program.lastIndex) }
            StepKey("▶", Color(0xFFA8D58A), "bug_go") { run() }
        }
    }
}

@Composable
private fun StepKey(label: String, color: Color, tag: String, onTap: () -> Unit) {
    Box(Modifier.size(56.dp).testTag(tag).onEachDown { onTap() }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawFeltRoundRect(color, Offset.Zero, size, size.minDimension * 0.28f) }
        BasicText(label, style = rounded(28.sp, Palette.ink))
    }
}

internal fun tanFits(kind: Int, turn: Int, slot: Pair<Int, Int>): Boolean {
    val symmetry = when (kind) { 0 -> 90; 2 -> 180; else -> 360 }
    return kind == slot.first && (turn - slot.second + 360) % symmetry == 0
}

class TanPuzzle(val name: String, val pieces: List<Pair<Int, Int>>)

internal val tanPuzzles = listOf(
    TanPuzzle("house", listOf(0 to 0, 3 to 0)),
    TanPuzzle("square", listOf(1 to 0, 1 to 180)),
    TanPuzzle("boat", listOf(1 to 180, 0 to 0, 1 to 90)),
    TanPuzzle("bighouse", listOf(0 to 0, 1 to 270, 1 to 0)),
)

internal fun tanSlotAt(p: Offset, outlines: List<List<Offset>>, slack: Float): Int? {
    outlines.indices.firstOrNull { inside(outlines[it], p) }?.let { return it }
    val around = listOf(Offset(slack, 0f), Offset(-slack, 0f), Offset(0f, slack), Offset(0f, -slack))
    return outlines.indices.firstOrNull { i -> around.any { inside(outlines[i], p + it) } }
}

private fun inside(polygon: List<Offset>, p: Offset): Boolean {
    var hit = false
    polygon.indices.forEach { i ->
        val a = polygon[i]
        val b = polygon[(i + 1) % polygon.size]
        if ((a.y > p.y) != (b.y > p.y) && p.x < a.x + (p.y - a.y) / (b.y - a.y) * (b.x - a.x)) hit = !hit
    }
    return hit
}

internal fun tanPoints(kind: Int, c: Offset, s: Float, turn: Int): List<Offset> {
    val pts = when (kind) {
        0 -> listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)
        1 -> listOf(-1f to 1f, 1f to 1f, -1f to -1f)
        3 -> listOf(-1f to 1f, 1f to 1f, 0f to -0.6f)
        else -> listOf(-0.35f to -1f, 0.35f to -1f, 0.35f to 1f, -0.35f to 1f)
    }
    val rad = Math.toRadians(turn.toDouble())
    return pts.map { (x, y) ->
        val rx = (x * kotlin.math.cos(rad) - y * kotlin.math.sin(rad)).toFloat()
        val ry = (x * kotlin.math.sin(rad) + y * kotlin.math.cos(rad)).toFloat()
        Offset(c.x + rx * s, c.y + ry * s)
    }
}

private fun Path.tanShape(kind: Int, c: Offset, s: Float, turn: Int) {
    tanPoints(kind, c, s, turn).forEachIndexed { i, pt -> if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
    close()
}

@Composable
fun TangramBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("tangram", top = 2) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val puzzle = remember(round) { tanPuzzles.filter { ladder.level >= 2 || it.pieces.size == 2 }.random(Random) }
    val turns = remember(round) { mutableStateListOf(*Array(puzzle.pieces.size) { listOf(0, 90, 180, 270).random(Random) }) }
    val filled = remember(round) { mutableStateListOf(*Array(puzzle.pieces.size) { false }) }
    val used = remember(round) { mutableStateListOf(*Array(puzzle.pieces.size) { false }) }
    var picked by remember(round) { mutableIntStateOf(-1) }
    val colors = listOf(Color(0xFFE2553F), Color(0xFF5B9BD5), Color(0xFF8CC269))

    LaunchedEffect(round) { delay(350); toys.sayLine("tangram_q") }

    fun slotCenter(i: Int, area: Size): Offset {
        val s = area.minDimension * 0.14f
        val c = Offset(area.width / 2, area.height * 0.3f)
        return when (puzzle.name) {
            "house" -> if (i == 0) Offset(c.x, c.y + s) else Offset(c.x, c.y - s)
            "square" -> c
            "boat" -> Offset(c.x + (i - 1) * s * 2, c.y)
            else -> when (i) { 0 -> Offset(c.x, c.y + s); 1 -> Offset(c.x - s, c.y - s); else -> Offset(c.x + s, c.y - s) }
        }
    }

    Box(Modifier.fillMaxSize().padding(14.dp)) {
        var area by remember { mutableStateOf(IntSize.Zero) }
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown(round) { p ->
                val size = Size(area.width.toFloat(), area.height.toFloat())
                val s = size.minDimension * 0.14f
                val trayY = size.height * 0.78f
                val inTray = puzzle.pieces.indices.firstOrNull { i ->
                    !used[i] && (Offset(size.width * (i + 1) / (puzzle.pieces.size + 1), trayY) - p).getDistance() < s * 1.3f
                }
                if (inTray != null) {
                    if (picked == inTray) turns[inTray] = (turns[inTray] + 90) % 360 else picked = inTray
                    toys.buzz.play(Feel.TAP)
                    toys.sounds.play("pop_2", volume = 0.5f)
                    return@onEachDown
                }
                if (picked < 0) return@onEachDown
                val outlines = puzzle.pieces.mapIndexed { i, (kind, turn) -> tanPoints(kind, slotCenter(i, size), s, turn) }
                val slot = tanSlotAt(p, outlines, s * 0.2f) ?: return@onEachDown
                if (filled[slot]) return@onEachDown
                if (tanFits(puzzle.pieces[picked].first, turns[picked], puzzle.pieces[slot])) {
                    filled[slot] = true
                    used[picked] = true
                    picked = -1
                    toys.sounds.play("chime", volume = 0.4f)
                    if (filled.all { it }) {
                        ladder.endRound()
                        toys.cheer()
                        scope.launch { delay(NEXT_ROUND_MS + 500); round++ }
                    }
                } else {
                    ladder.miss()
                    toys.notQuite()
                    toys.sayLine("tangram_hint")
                }
            },
        ) {
            val s = size.minDimension * 0.14f
            puzzle.pieces.forEachIndexed { i, (kind, turn) ->
                val path = Path().apply { tanShape(kind, slotCenter(i, size), s, turn) }
                if (filled[i]) drawFeltPath(path, colors[i % colors.size]) else drawPath(path, Color(0xFF3E2A22).copy(alpha = 0.18f))
            }
            puzzle.pieces.forEachIndexed { i, (kind, _) ->
                if (used[i]) return@forEachIndexed
                val c = Offset(size.width * (i + 1) / (puzzle.pieces.size + 1), size.height * 0.78f)
                if (picked == i) drawCircle(Color(0xFFFFE07A), s * 1.35f, c)
                drawFeltPath(Path().apply { tanShape(kind, c, s * 0.9f, turns[i]) }, colors[i % colors.size])
            }
        }
    }
}
