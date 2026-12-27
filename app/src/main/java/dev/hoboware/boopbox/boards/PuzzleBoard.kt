package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.rememberFloaters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val GUIDE = 0.22f
private const val FAINTER_GUIDE = 0.17f
private const val FAINT_GUIDE = 0.1f

internal class PuzzleLevel(val rows: Int, val cols: Int, val guide: Float = GUIDE)

internal fun puzzleLevel(level: Int) = when (level) {
    1 -> PuzzleLevel(1, 2)
    2 -> PuzzleLevel(2, 2)
    3 -> PuzzleLevel(2, 3)
    4 -> PuzzleLevel(3, 3)
    5 -> PuzzleLevel(3, 4)
    6 -> PuzzleLevel(3, 4, FAINTER_GUIDE)
    7 -> PuzzleLevel(4, 4)
    else -> PuzzleLevel(4, 4, FAINT_GUIDE)
}

internal class TraySlots(area: IntSize, frame: Rect, count: Int, cell: Size) {
    private val cols = when {
        count <= 4 -> 2
        count <= 12 -> 3
        else -> 4
    }
    private val rows = (count + cols - 1) / cols
    private val tray = Rect(area.width * 0.04f, frame.bottom + area.height * 0.03f, area.width * 0.96f, area.height * 0.985f)
    private val slot = Size(tray.width / cols, tray.height / rows)
    val pieceScale = minOf(MAX_TRAY_SCALE, slot.width * 0.97f / (cell.width + knobMargin(cell)), slot.height * 0.97f / (cell.height + knobMargin(cell)))

    fun at(i: Int) = Offset(tray.left + slot.width * (i % cols + 0.5f), tray.top + slot.height * (i / cols + 0.5f))

    private companion object {
        const val MAX_TRAY_SCALE = 0.86f
    }
}

private class PuzzlePiece(val cell: Pair<Int, Int>, val home: Offset, start: Offset, trayScale: Float) {
    val at = Animatable(start, Offset.VectorConverter)
    val scale = Animatable(1f)
    val glow = Animatable(0f)
    val restScale = trayScale
    var placed by mutableStateOf(false)
    var heldBy by mutableStateOf<PointerId?>(null)
    var grab = Offset.Zero
    var moved = 0f
    var tries = 0
    var lastHeld by mutableIntStateOf(0)
}

private enum class Show { DEALING, PLAYING, ALIVE, LEAVING }

private const val PEEK_MS = 900L
private const val DEAL_GAP_MS = 55L
private const val ALIVE_AT_LEAST_MS = 5_500L
private const val ALIVE_AFTER_TOUCH_MS = 3_800L
private const val ALIVE_AT_MOST_MS = 24_000L
private const val HOP_MS = 640
private const val HOP_HEIGHT = 0.34f
private const val LOWEST_DROP = 0.45f

@Composable
fun PuzzleBoard() {
    val prefs = LocalToys.current.prefs
    val climber = rememberClimber(Climb.PUZZLE)
    var played by remember { mutableIntStateOf(0) }
    var turn by remember { mutableIntStateOf(prefs.nextTurn(Climb.PUZZLE.key)) }
    key(played) {
        PuzzleRound(puzzleScenes[turn % puzzleScenes.size], puzzleScenes[(turn + 1) % puzzleScenes.size].place, puzzleLevel(climber.level)) { outcome ->
            climber.finish(outcome)
            turn = prefs.nextTurn(Climb.PUZZLE.key)
            played++
        }
    }
}

@Composable
private fun PuzzleRound(scene: PuzzleScene, nextPlace: String, level: PuzzleLevel, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val context = LocalContext.current
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val rows = level.rows
    val cols = level.cols
    val cut = remember { PuzzleCut(rows, cols, Random) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var show by remember { mutableStateOf(Show.DEALING) }
    var misses by remember { mutableIntStateOf(0) }
    val enter = remember { Animatable(0f) }
    val whole = remember { Animatable(1f) }
    val grow = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    val hops = remember { scene.cast.map { Animatable(1f) } }
    var clock by remember { mutableLongStateOf(0L) }
    var lastTouch by remember { mutableLongStateOf(0L) }
    var holds by remember { mutableIntStateOf(0) }

    val place = rememberPlace(scene.place, look.id)
    val frame = remember(area) {
        val width = area.width * 0.88f
        Rect(Offset((area.width - width) / 2f, area.height * 0.045f), Size(width, width * 0.8f))
    }
    val bigFrame = remember(area) {
        val width = area.width * 0.92f
        Rect(Offset((area.width - width) / 2f, area.height * 0.47f - width * 0.4f), Size(width, width * 0.8f))
    }
    val castReady = scene.cast.all { Art[it.picture] != null }
    val star = Art[scene.star]
    val puzzle by produceState<CutPuzzle?>(null, place, frame, castReady, star) {
        val backdrop = place ?: return@produceState
        if (frame.isEmpty) return@produceState
        value = withContext(Dispatchers.Default) { cutPuzzle(paintScene(scene, backdrop, frame.size), cut, frame.size, level.guide) }
    }
    val cellSize = Size(frame.width / cols, frame.height / rows)
    fun cellCenter(cell: Pair<Int, Int>) = Offset(frame.left + cellSize.width * (cell.second + 0.5f), frame.top + cellSize.height * (cell.first + 0.5f))

    val pieces = remember(area) {
        if (area.width == 0) return@remember emptyList()
        val ordered = (0 until rows).flatMap { r -> (0 until cols).map { c -> r to c } }
        val slots = TraySlots(area, frame, ordered.size, cellSize)
        var mixed = ordered.shuffled()
        while (mixed == ordered) mixed = ordered.shuffled()
        mixed.mapIndexed { i, cell -> PuzzlePiece(cell, slots.at(i), cellCenter(cell), slots.pieceScale) }
    }

    LaunchedEffect(nextPlace, look) { Places.load(context, nextPlace, look.id) }

    LaunchedEffect(puzzle != null, pieces) {
        if (puzzle == null || pieces.isEmpty() || show != Show.DEALING) return@LaunchedEffect
        enter.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        delay(PEEK_MS)
        toys.sounds.play("whoosh", rate = 1.1f, volume = 0.4f)
        show = Show.PLAYING
        whole.snapTo(0f)
        pieces.forEachIndexed { i, piece ->
            launch {
                delay(i * DEAL_GAP_MS)
                if (piece.heldBy == null && !piece.placed) {
                    launch { piece.scale.animateTo(piece.restScale, tween(420, easing = FastOutSlowInEasing)) }
                    piece.at.animateTo(piece.home, spring(dampingRatio = 0.78f, stiffness = 170f))
                }
            }
        }
    }

    LaunchedEffect(show) {
        if (show != Show.ALIVE) return@LaunchedEffect
        val start = withFrameMillis { it }
        lastTouch = start
        while (true) {
            val now = withFrameMillis { it }
            clock = now
            val quiet = now - start > ALIVE_AT_LEAST_MS && now - lastTouch > ALIVE_AFTER_TOUCH_MS
            if (quiet || now - start > ALIVE_AT_MOST_MS) break
        }
        show = Show.LEAVING
        toys.sounds.play("whoosh", volume = 0.45f)
        leave.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        onDone(if (misses > rows * cols) Outcome.ROUGH else Outcome.GOOD)
    }

    fun hop(i: Int, afterMs: Long = 0L) = scope.launch {
        delay(afterMs)
        hops[i].snapTo(0f)
        hops[i].animateTo(1f, tween(HOP_MS, easing = LinearEasing))
    }

    fun comeAlive() {
        scope.launch {
            delay(260)
            show = Show.ALIVE
            toys.sounds.play("chime", volume = 0.5f)
            whole.animateTo(1f, tween(360))
            launch { grow.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 120f)) }
            toys.sayName(scene.star)
            toys.buzz.play(Feel.animal(scene.star))
            scene.cast.indices.sortedBy { scene.cast[it].x }.forEachIndexed { turn, i -> hop(i, turn * 110L) }
            floaters.burst(bigFrame.center, Color(0xFFE88AA0), FloaterKind.HEART, count = 5)
        }
    }

    val handler = remember(pieces) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                if (show == Show.ALIVE) return greet(at)
                val piece = pieces.filter { !it.placed && it.heldBy == null && pieceRect(it).inflate(20f).contains(at) }
                    .minByOrNull { (it.at.value - at).getDistance() }
                if (piece == null || show == Show.LEAVING) {
                    toys.buzz.play(Feel.SOFT)
                    return
                }
                piece.heldBy = id
                piece.lastHeld = ++holds
                piece.grab = (at - piece.at.value) / piece.scale.value
                piece.moved = 0f
                scope.launch { piece.scale.animateTo(1.05f, spring(dampingRatio = 0.7f, stiffness = 700f)) }
                if (piece.tries >= 2) scope.launch { piece.glow.animateTo(1f, tween(400)) }
                toys.buzz.play(Feel.TAP)
                toys.sounds.play("tok", volume = 0.4f)
            }

            override fun move(id: PointerId, at: Offset) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                val target = (at - piece.grab).keptInside(area, cellSize.width / 2, cellSize.height / 2)
                piece.moved += (target - piece.at.value).getDistance()
                scope.launch { piece.at.snapTo(target) }
            }

            override fun up(id: PointerId) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                piece.heldBy = null
                scope.launch { piece.glow.animateTo(0f, tween(250)) }
                val target = cellCenter(piece.cell)
                if ((piece.at.value - target).getDistance() < cellSize.width * LOWEST_DROP) return settle(piece, target)
                if (piece.moved > area.width * 0.04f) {
                    misses++
                    piece.tries++
                }
                toys.sounds.play("slide", volume = 0.5f)
                toys.buzz.play(Feel.SOFT)
                scope.launch { piece.scale.animateTo(piece.restScale, spring(dampingRatio = 0.75f, stiffness = 500f)) }
                if (piece.at.value.y < frame.bottom || covers(piece)) scope.launch { piece.at.animateTo(piece.home, spring(dampingRatio = 0.8f, stiffness = 220f)) }
            }

            private fun covers(piece: PuzzlePiece) = pieces.any {
                it !== piece && !it.placed && (it.at.value - piece.at.value).getDistance() < cellSize.minDimension * it.restScale
            }

            private fun settle(piece: PuzzlePiece, target: Offset) {
                piece.placed = true
                scope.launch { piece.at.animateTo(target, spring(dampingRatio = 0.6f, stiffness = 700f)) }
                scope.launch { piece.scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 600f)) }
                floaters.burst(target, Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
                toys.sounds.play("fit")
                toys.buzz.play(Feel.SETTLE)
                if (pieces.all { it.placed }) comeAlive()
            }

            private fun greet(at: Offset) {
                lastTouch = clock
                val near = scene.cast.indices.minByOrNull { i -> (middleOf(i) - at).getDistance() } ?: return
                if ((middleOf(near) - at).getDistance() > bigFrame.width * GREET_REACH) {
                    floaters.burst(at, Color(0xFFF2C14B), FloaterKind.STAR, count = 1)
                    toys.buzz.play(Feel.SOFT)
                    return
                }
                val picture = scene.cast[near].picture
                hop(near)
                floaters.burst(middleOf(near), Color(0xFFE88AA0), FloaterKind.HEART, count = 2)
                toys.sayName(picture)
                toys.buzz.play(Feel.animal(picture))
            }

            private fun middleOf(i: Int): Offset {
                val actor = scene.cast[i]
                return actor.footIn(bigFrame) - Offset(0f, actor.size * bigFrame.width * 0.42f)
            }

            private fun pieceRect(p: PuzzlePiece): Rect {
                val size = cellSize * p.scale.value
                return Rect(p.at.value - Offset(size.width / 2, size.height / 2), size)
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        val cutUp = puzzle ?: return@Canvas
        val growing = Rect(
            lerp(frame.topLeft, bigFrame.topLeft, grow.value),
            lerp(frame.size, bigFrame.size, grow.value),
        )
        val away = (1f - enter.value) * -0.12f - leave.value * 0.12f
        val shown = growing.translate(0f, away * size.height)
        val seen = enter.value * (1f - leave.value)
        drawMount(shown, seen)
        if (whole.value < 1f) {
            translate(frame.left, frame.top) { drawImage(cutUp.guide) }
            pieces.filter { it.glow.value > 0f }.forEach { drawTarget(cellCenter(it.cell), cellSize, cut.knobs(it.cell.first, it.cell.second), it.glow.value) }
            pieces.filter { it.placed }.forEach { drawPiece(cutUp.pieces.getValue(it.cell), it, raised = false) }
        }
        if (whole.value > 0f) {
            val rounded = Path().apply { addRoundRect(RoundRect(shown, CornerRadius(FRAME_CORNER))) }
            clipPath(rounded) {
                if (show == Show.DEALING) {
                    drawImage(cutUp.picture, shown.topLeft, alpha = whole.value * seen)
                } else {
                    drawScene(scene, place ?: cutUp.picture, shown, whole.value * seen) { i ->
                        val hop = hopPose(hops[i].value, HOP_HEIGHT)
                        val breath = sin(clock / 1000f * 2f * PI.toFloat() * 0.45f + i * 1.7f)
                        val floating = scene.cast[i].stance == Stance.FLOATS
                        if (floating) Pose(lift = hop.lift + breath * 0.045f, tilt = breath * 2.5f) else Pose(hop.lift, hop.squash + breath * 0.012f)
                    }
                }
            }
        }
        if (whole.value < 1f) {
            pieces.filter { !it.placed && it.heldBy == null }.sortedBy { it.lastHeld }.forEach { drawPiece(cutUp.pieces.getValue(it.cell), it, raised = false) }
            pieces.filter { it.heldBy != null }.forEach { drawPiece(cutUp.pieces.getValue(it.cell), it, raised = true) }
        }
        drawFloaters(floaters, frame.width * 0.12f)
    }
}

private const val FRAME_CORNER = 22f
private const val GREET_REACH = 0.17f
private val shade = ColorFilter.tint(Color(0xFF2B1B10))

private fun DrawScope.drawMount(frame: Rect, alpha: Float) {
    val rim = frame.width * 0.02f
    drawFeltRoundRect(Color(0xFFF7EBD7).copy(alpha = alpha), frame.topLeft - Offset(rim, rim), Size(frame.width + rim * 2, frame.height + rim * 2), FRAME_CORNER + rim, 0.5f)
}

private fun DrawScope.drawTarget(center: Offset, cell: Size, knobs: Knobs, glow: Float) {
    val outline = piecePath(Rect(center - Offset(cell.width / 2, cell.height / 2), cell), knobs)
    drawPath(outline, Color(0xFFFFE07A), alpha = glow * 0.35f)
    drawPath(outline, Color(0xFFF2B53A), alpha = glow * 0.9f, style = Stroke(cell.width * 0.04f))
}

private fun DrawScope.drawPiece(image: ImageBitmap, piece: PuzzlePiece, raised: Boolean) {
    val scale = piece.scale.value
    val size = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt())
    val corner = piece.at.value - Offset(size.width / 2f, size.height / 2f)
    fun stamp(shift: Offset, alpha: Float, filter: ColorFilter?) = drawImage(
        image,
        dstOffset = IntOffset((corner.x + shift.x).roundToInt(), (corner.y + shift.y).roundToInt()),
        dstSize = size,
        alpha = alpha,
        colorFilter = filter,
        filterQuality = FilterQuality.Medium,
    )
    if (!piece.placed) {
        val drop = if (raised) image.height * 0.075f else image.height * 0.025f
        stamp(Offset(drop * 0.3f, drop), if (raised) 0.12f else 0.16f, shade)
        stamp(Offset(drop * 0.15f, drop * 0.5f), if (raised) 0.12f else 0.14f, shade)
    }
    stamp(Offset.Zero, 1f, null)
}
