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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.rememberClimber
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
private const val GUIDE = 0.22f
private const val FAINT_GUIDE = 0.1f

internal class PuzzleLevel(val rows: Int, val cols: Int, val scene: Boolean = false, val guide: Float = GUIDE)

internal fun puzzleLevel(level: Int) = when (level) {
    1 -> PuzzleLevel(1, 2)
    2 -> PuzzleLevel(2, 2)
    3 -> PuzzleLevel(2, 3)
    4 -> PuzzleLevel(3, 3)
    5 -> PuzzleLevel(3, 4)
    6 -> PuzzleLevel(3, 4, scene = true)
    7 -> PuzzleLevel(4, 4, scene = true)
    else -> PuzzleLevel(4, 4, scene = true, guide = FAINT_GUIDE)
}

private const val SAMPLES_PER_CELL = 24
private const val BLANK_BELOW = 0.03f

internal fun blankCells(rows: Int, cols: Int, inked: (x: Float, y: Float) -> Boolean): Set<Pair<Int, Int>> =
    (0 until rows).flatMap { r -> (0 until cols).map { c -> r to c } }.filter { (r, c) ->
        val hits = (0 until SAMPLES_PER_CELL * SAMPLES_PER_CELL).count { i ->
            val x = (c + (i % SAMPLES_PER_CELL + 0.5f) / SAMPLES_PER_CELL) / cols
            val y = (r + (i / SAMPLES_PER_CELL + 0.5f) / SAMPLES_PER_CELL) / rows
            inked(x, y)
        }
        hits < SAMPLES_PER_CELL * SAMPLES_PER_CELL * BLANK_BELOW
    }.toSet()

private class PuzzlePiece(row: Int, col: Int, start: Offset) {
    var cell by mutableStateOf(row to col)
    val at = Animatable(start, Offset.VectorConverter)
    var placed = false
    var heldBy: PointerId? = null
    var grab = Offset.Zero
    var moved = 0f
}

private fun puzzleTrayCols(pieces: Int) = when {
    pieces <= 4 -> 2
    pieces <= 12 -> 3
    else -> 4
}

@Composable
fun PuzzleBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    var round by remember { mutableIntStateOf(0) }
    val climber = rememberClimber(Climb.PUZZLE)
    var misses by remember(round) { mutableIntStateOf(0) }
    val level = remember(round) { puzzleLevel(climber.level) }
    val scene = if (level.scene) puzzleScenes[round % puzzleScenes.size] else null
    val (animal, tint) = scene?.let { it.star to it.sky } ?: puzzleAnimals[round % puzzleAnimals.size]
    val rows = level.rows
    val cols = level.cols
    val cheer = remember { Animatable(0f) }

    val frame = remember(area) {
        val w = area.width * 0.86f
        val h = w * 0.8f
        Rect(Offset((area.width - w) / 2f, area.height * 0.05f), Size(w, h))
    }
    fun cellRect(cell: Pair<Int, Int>) = Rect(
        Offset(frame.left + frame.width / cols * cell.second, frame.top + frame.height / rows * cell.first),
        Size(frame.width / cols, frame.height / rows),
    )
    val picture = Art[animal]
    val blanks = remember(round, picture, area) {
        if (scene != null || picture == null || area.width == 0) return@remember emptySet()
        val pixels = picture.toPixelMap()
        val local = Rect(Offset.Zero, frame.size)
        val shown = pictureRect(picture, local)
        blankCells(rows, cols) { x, y ->
            val px = ((x * frame.width - shown.left) / shown.width * picture.width).toInt()
            val py = ((y * frame.height - shown.top) / shown.height * picture.height).toInt()
            px in 0 until picture.width && py in 0 until picture.height && pixels[px, py].alpha > 0.3f
        }
    }
    val painted = remember(scene, frame, scene?.let { Art[it.star] }) {
        if (scene == null || frame.width <= 0f) null else paintScene(scene, frame.size)
    }
    val pieces = remember(area, round) {
        if (area.width == 0) return@remember emptyList()
        val tray = Rect(Offset(area.width * 0.08f, frame.bottom + area.height * 0.06f), Size(area.width * 0.84f, area.height - frame.bottom - area.height * 0.12f))
        val ordered = (0 until rows).flatMap { r -> (0 until cols).map { c -> r to c } }
        var list = ordered.shuffled()
        while (list == ordered) list = ordered.shuffled()
        list.mapIndexed { i, (r, c) ->
            val n = list.size
            val trayCols = puzzleTrayCols(n)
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
            climber.finish(if (misses > rows * cols) Outcome.ROUGH else Outcome.GOOD)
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
                val cell = cellRect(piece.cell)
                val target = (at - piece.grab).keptInside(area, cell.width / 2, cell.height / 2)
                piece.moved += (target - piece.at.value).getDistance()
                scope.launch { piece.at.snapTo(target) }
            }
            override fun up(id: PointerId) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                piece.heldBy = null
                val swap = pieces.filter { it === piece || !it.placed && it.cell in blanks && piece.cell in blanks }
                    .minBy { (cellRect(it.cell).center - piece.at.value).getDistance() }
                val target = cellRect(swap.cell).center
                if ((piece.at.value - target).getDistance() < frame.width / cols * 0.45f) {
                    val free = piece.cell
                    piece.cell = swap.cell
                    if (swap !== piece) swap.cell = free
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
                val cell = cellRect(p.cell)
                return Rect(p.at.value - Offset(cell.width / 2, cell.height / 2), cell.size)
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        val image = picture ?: return@Canvas
        drawFeltRoundRect(Color(0xFFEDE1CC), frame.topLeft - Offset(12f, 12f), Size(frame.width + 24f, frame.height + 24f), 28f, 0.5f)
        drawFeltRoundRect(tint, frame.topLeft, frame.size, 20f, 0.4f)
        painted?.let { drawImage(it, frame.topLeft, alpha = level.guide) } ?: drawPicture(image, frame, alpha = level.guide, lift = 0f)
        (0 until rows).forEach { r ->
            (0 until cols).forEach { c ->
                val cell = cellRect(r to c)
                drawRect(Color.White.copy(alpha = 0.5f), cell.topLeft, cell.size, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            }
        }
        val done = pieces.isNotEmpty() && pieces.all { it.placed }
        val trayCols = puzzleTrayCols(pieces.size)
        val trayRows = (pieces.size + trayCols - 1) / trayCols
        val trayHeight = size.height - frame.bottom - size.height * 0.12f
        val cellW = frame.width / cols
        val cellH = frame.height / rows
        val trayScale = minOf(0.82f, size.width * 0.84f / trayCols * 0.88f / cellW, trayHeight / trayRows * 0.88f / cellH)
        pieces.sortedBy { if (it.heldBy != null) 2 else if (it.placed) 0 else 1 }.forEach { p ->
            val cell = cellRect(p.cell)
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
                val at = frame.topLeft + offset
                painted?.let { drawImage(it, at) } ?: drawPicture(image, Rect(at, frame.size), alpha = 1f, lift = if (done) cheer.value else 0f)
            }
            if (!done) drawRoundRect(Color.White.copy(alpha = 0.6f), box.topLeft, box.size, androidx.compose.ui.geometry.CornerRadius(16f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
            }
        }
        drawFloaters(floaters, frame.width * 0.12f)
    }
}

private fun pictureRect(image: ImageBitmap, frame: Rect): Rect {
    val box = minOf(frame.width, frame.height) * 0.9f
    val scale = minOf(box / image.width, box / image.height)
    val size = Size(image.width * scale, image.height * scale)
    return Rect(Offset(frame.center.x - size.width / 2, frame.center.y - size.height / 2), size)
}

private fun DrawScope.drawPicture(image: ImageBitmap, frame: Rect, alpha: Float, lift: Float) {
    val at = pictureRect(image, frame)
    drawImage(
        image,
        dstOffset = IntOffset(at.left.roundToInt(), (at.top - lift * at.height * 0.08f).roundToInt()),
        dstSize = IntSize(at.width.roundToInt(), at.height.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}
