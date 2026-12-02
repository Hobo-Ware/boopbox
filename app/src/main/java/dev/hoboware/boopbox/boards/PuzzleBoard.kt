package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.rememberFloaters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val puzzleAnimals = listOf(
    "cow" to Color(0xFFDDEBC8), "duck" to Color(0xFFD4E5F3), "pig" to Color(0xFFF7D8DE),
    "sheep" to Color(0xFFE5DCF1), "dog" to Color(0xFFF3E3CD), "horse" to Color(0xFFD5EAD9),
)
private val grids = listOf(1 to 2, 2 to 2, 2 to 3, 3 to 3, 3 to 4)

internal val PUZZLE_STAGES = grids.size

internal fun puzzleGrid(stage: Int) = grids[stage.coerceIn(0, PUZZLE_STAGES - 1)]

internal fun nextPuzzleStage(stage: Int, misses: Int, pieces: Int) =
    if (misses > pieces) (stage - 1).coerceAtLeast(0) else (stage + 1).coerceAtMost(PUZZLE_STAGES - 1)

private class PuzzlePiece(val row: Int, val col: Int, start: Offset) {
    val at = Animatable(start, Offset.VectorConverter)
    var placed = false
    var heldBy: PointerId? = null
    var grab = Offset.Zero
    var moved = 0f
}

@Composable
fun PuzzleBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    val prefs = toys.prefs
    var round by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(((prefs.level("puzzle", prefs.age) ?: 1) - 1).coerceIn(0, PUZZLE_STAGES - 1)) }
    var misses by remember(round) { mutableIntStateOf(0) }
    val (animal, tint) = puzzleAnimals[round % puzzleAnimals.size]
    val (rows, cols) = puzzleGrid(stage)
    val cheer = remember { Animatable(0f) }

    val frame = remember(area) {
        val w = area.width * 0.86f
        val h = w * 0.8f
        Rect(Offset((area.width - w) / 2f, area.height * 0.05f), Size(w, h))
    }
    fun cellRect(r: Int, c: Int) = Rect(
        Offset(frame.left + frame.width / cols * c, frame.top + frame.height / rows * r),
        Size(frame.width / cols, frame.height / rows),
    )
    val pieces = remember(area, round) {
        if (area.width == 0) return@remember emptyList()
        val tray = Rect(Offset(area.width * 0.08f, frame.bottom + area.height * 0.06f), Size(area.width * 0.84f, area.height - frame.bottom - area.height * 0.12f))
        val ordered = (0 until rows).flatMap { r -> (0 until cols).map { c -> r to c } }
        var list = ordered.shuffled()
        while (list == ordered) list = ordered.shuffled()
        list.mapIndexed { i, (r, c) ->
            val n = list.size
            val trayCols = if (n <= 4) 2 else 3
            val trayRows = (n + trayCols - 1) / trayCols
            val x = tray.left + tray.width * ((i % trayCols) + 0.5f) / trayCols
            val y = tray.top + tray.height * ((i / trayCols) + 0.5f) / trayRows
            PuzzlePiece(r, c, Offset(x + Random.nextFloat() * 20f - 10f, y))
        }
    }

    LaunchedEffect(round, pieces.size) {
        if (pieces.isEmpty()) return@LaunchedEffect
        cheer.snapTo(0f)
    }

    fun finish() {
        scope.launch {
            delay(250)
            toys.sounds.call("call_$animal")
            toys.buzz.play(Feel.animal(animal))
            floaters.burst(frame.center, Color(0xFFE88AA0), FloaterKind.HEART, count = 5)
            scope.hop(cheer)
            delay(2600)
            stage = nextPuzzleStage(stage, misses, rows * cols)
            prefs.updateLevel("puzzle", prefs.age, stage + 1)
            round++
        }
    }

    val handler = remember(pieces) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                val piece = pieces.lastOrNull { !it.placed && it.heldBy == null && pieceRect(it).inflate(24f).contains(at) }
                if (piece == null) {
                    toys.buzz.play(Feel.SOFT)
                    return
                }
                piece.heldBy = id
                piece.grab = at - piece.at.value
                piece.moved = 0f
                toys.buzz.play(Feel.TAP)
                toys.sounds.play("tok", volume = 0.4f)
            }
            override fun move(id: PointerId, at: Offset) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                val cell = cellRect(piece.row, piece.col)
                val target = (at - piece.grab).keptInside(area, cell.width / 2, cell.height / 2)
                piece.moved += (target - piece.at.value).getDistance()
                scope.launch { piece.at.snapTo(target) }
            }
            override fun up(id: PointerId) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                piece.heldBy = null
                val target = cellRect(piece.row, piece.col).center
                if ((piece.at.value - target).getDistance() < frame.width / cols * 0.45f) {
                    piece.placed = true
                    scope.launch { piece.at.animateTo(target, spring(dampingRatio = 0.6f, stiffness = 700f)) }
                    floaters.burst(target, Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
                    toys.sounds.play("fit")
                    toys.buzz.play(Feel.SETTLE)
                    if (pieces.all { it.placed }) finish()
                } else {
                    if (piece.moved > area.width * 0.04f) misses++
                    toys.sounds.play("slide", volume = 0.5f)
                    toys.buzz.play(Feel.SOFT)
                }
            }
            fun pieceRect(p: PuzzlePiece): Rect {
                val cell = cellRect(p.row, p.col)
                return Rect(p.at.value - Offset(cell.width / 2, cell.height / 2), cell.size)
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        val image = Art[animal] ?: return@Canvas
        drawFeltRoundRect(Color(0xFFEDE1CC), frame.topLeft - Offset(12f, 12f), Size(frame.width + 24f, frame.height + 24f), 28f, 0.5f)
        drawFeltRoundRect(tint, frame.topLeft, frame.size, 20f, 0.4f)
        drawPicture(image, frame, alpha = 0.22f, lift = 0f)
        (0 until rows).forEach { r ->
            (0 until cols).forEach { c ->
                val cell = cellRect(r, c)
                drawRect(Color.White.copy(alpha = 0.5f), cell.topLeft, cell.size, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            }
        }
        val done = pieces.isNotEmpty() && pieces.all { it.placed }
        val trayCols = if (pieces.size <= 4) 2 else 3
        val trayRows = (pieces.size + trayCols - 1) / trayCols
        val trayHeight = size.height - frame.bottom - size.height * 0.12f
        val cellW = frame.width / cols
        val cellH = frame.height / rows
        val trayScale = minOf(0.82f, size.width * 0.84f / trayCols * 0.88f / cellW, trayHeight / trayRows * 0.88f / cellH)
        pieces.sortedBy { if (it.heldBy != null) 2 else if (it.placed) 0 else 1 }.forEach { p ->
            val cell = cellRect(p.row, p.col)
            val offset = p.at.value - cell.center
            val lifted = p.heldBy != null
            val box = Rect(cell.topLeft + offset, cell.size)
            val shrink = if (p.placed || lifted) 1f else trayScale
            scale(shrink, shrink, p.at.value) {
            if (!p.placed || lifted) {
                drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.18f), box.topLeft + Offset(0f, if (lifted) 14f else 6f), box.size, androidx.compose.ui.geometry.CornerRadius(16f))
            }
            drawFeltRoundRect(tint, box.topLeft, box.size, 16f, 0.4f)
            clipRect(box.left, box.top, box.right, box.bottom) {
                drawPicture(image, Rect(frame.topLeft + offset, frame.size), alpha = 1f, lift = if (done) cheer.value else 0f)
            }
            if (!done) drawRoundRect(Color.White.copy(alpha = 0.6f), box.topLeft, box.size, androidx.compose.ui.geometry.CornerRadius(16f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            }
        }
        drawFloaters(floaters, frame.width * 0.12f)
    }
}

private fun DrawScope.drawPicture(image: ImageBitmap, frame: Rect, alpha: Float, lift: Float) {
    val box = minOf(frame.width, frame.height) * 0.9f
    val scale = minOf(box / image.width, box / image.height)
    val w = image.width * scale
    val h = image.height * scale
    drawImage(
        image,
        dstOffset = IntOffset((frame.center.x - w / 2).roundToInt(), (frame.center.y - h / 2 - lift * h * 0.08f).roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}
