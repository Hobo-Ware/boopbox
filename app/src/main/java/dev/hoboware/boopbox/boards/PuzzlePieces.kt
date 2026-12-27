package dev.hoboware.boopbox.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import kotlin.random.Random

internal const val KNOB = 0.25f
private const val KNOB_REACH = 1.12f

internal data class Knobs(val top: Int, val right: Int, val bottom: Int, val left: Int)

internal class PuzzleCut(val rows: Int, val cols: Int, rng: Random) {
    private val across = List(rows) { List(cols - 1) { if (rng.nextBoolean()) 1 else -1 } }
    private val down = List(rows - 1) { List(cols) { if (rng.nextBoolean()) 1 else -1 } }

    fun knobs(row: Int, col: Int) = Knobs(
        top = -(down.getOrNull(row - 1)?.get(col) ?: 0),
        right = across[row].getOrNull(col) ?: 0,
        bottom = down.getOrNull(row)?.get(col) ?: 0,
        left = -(across[row].getOrNull(col - 1) ?: 0),
    )
}

internal fun knobMargin(cell: Size) = ceil(minOf(cell.width, cell.height) * KNOB * KNOB_REACH) + 4f

private fun Path.side(from: Offset, to: Offset, knob: Int, size: Float) {
    if (knob == 0) return lineTo(to.x, to.y)
    val length = (to - from).getDistance()
    val along = (to - from) / length
    val out = Offset(along.y, -along.x) * knob.toFloat()
    val middle = (from + to) / 2f
    fun at(u: Float, v: Float) = middle + along * (u * size) + out * (v * size)
    fun curve(a: Offset, b: Offset, c: Offset) = cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
    at(-0.95f, 0f).let { lineTo(it.x, it.y) }
    curve(at(-0.5f, 0f), at(-0.1f, 0.26f), at(-0.3f, 0.4f))
    curve(at(-0.6f, 0.61f), at(-0.45f, KNOB_REACH), at(0f, KNOB_REACH))
    curve(at(0.45f, KNOB_REACH), at(0.6f, 0.61f), at(0.3f, 0.4f))
    curve(at(0.1f, 0.26f), at(0.5f, 0f), at(0.95f, 0f))
    lineTo(to.x, to.y)
}

internal fun piecePath(cell: Rect, knobs: Knobs) = Path().apply {
    val size = minOf(cell.width, cell.height) * KNOB
    moveTo(cell.left, cell.top)
    side(cell.topLeft, cell.topRight, knobs.top, size)
    side(cell.topRight, cell.bottomRight, knobs.right, size)
    side(cell.bottomRight, cell.bottomLeft, knobs.bottom, size)
    side(cell.bottomLeft, cell.topLeft, knobs.left, size)
    close()
}

internal fun paint(size: Size, draw: DrawScope.() -> Unit): ImageBitmap {
    val bitmap = ImageBitmap(ceil(size.width).toInt().coerceAtLeast(1), ceil(size.height).toInt().coerceAtLeast(1))
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), size, draw)
    return bitmap
}

internal fun cutPiece(picture: ImageBitmap, cell: Rect, knobs: Knobs): ImageBitmap {
    val margin = knobMargin(cell.size)
    val edge = minOf(cell.width, cell.height) * 0.028f
    val outline = piecePath(Rect(Offset(margin, margin), cell.size), knobs)
    return paint(Size(cell.width + margin * 2, cell.height + margin * 2)) {
        drawPath(outline, Color.Black)
        drawImage(picture, Offset(margin - cell.left, margin - cell.top), blendMode = BlendMode.SrcIn)
        translate(edge * 0.5f, edge * 0.6f) { drawPath(outline, Color.White.copy(alpha = 0.42f), style = Stroke(edge), blendMode = BlendMode.SrcAtop) }
        translate(-edge * 0.5f, -edge * 0.6f) { drawPath(outline, Color(0xFF2B1B10).copy(alpha = 0.3f), style = Stroke(edge), blendMode = BlendMode.SrcAtop) }
    }
}

internal class CutPuzzle(val picture: ImageBitmap, val guide: ImageBitmap, val pieces: Map<Pair<Int, Int>, ImageBitmap>)

internal fun cutPuzzle(picture: ImageBitmap, cut: PuzzleCut, size: Size, guide: Float): CutPuzzle {
    val cell = Size(size.width / cut.cols, size.height / cut.rows)
    val cells = (0 until cut.rows).flatMap { r -> (0 until cut.cols).map { c -> r to c } }
    fun place(at: Pair<Int, Int>) = Rect(Offset(at.second * cell.width, at.first * cell.height), cell)
    val faint = paint(size) {
        drawRect(Color(0xFFF4EBDC))
        drawImage(picture, alpha = guide)
        cells.forEach { at ->
            val outline = piecePath(place(at), cut.knobs(at.first, at.second))
            translate(1.5f, 2f) { drawPath(outline, Color.White.copy(alpha = 0.55f), style = Stroke(2.5f)) }
            drawPath(outline, Color(0xFF6B543E).copy(alpha = 0.2f), style = Stroke(2.5f))
        }
    }
    return CutPuzzle(picture, faint, cells.associateWith { cutPiece(picture, place(it), cut.knobs(it.first, it.second)) })
}
