package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.FloaterKind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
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
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class ShapeToy(val shape: String, val color: String, val picture: String = shape, val symmetry: Int = 360, val widthScale: Float = 1f)

internal val classicShapes = listOf(
    ShapeToy("circle", "red", symmetry = 90),
    ShapeToy("square", "blue", symmetry = 90),
    ShapeToy("triangle", "green"),
    ShapeToy("star", "yellow"),
    ShapeToy("heart", "pink"),
    ShapeToy("oval", "purple", symmetry = 180),
)

internal val extraShapes = listOf(
    ShapeToy("diamond", "orange", "shape_diamond", symmetry = 180, widthScale = 0.7f),
    ShapeToy("rectangle", "brown", "shape_rectangle", symmetry = 180),
    ShapeToy("moon", "white", "shape_moon"),
    ShapeToy("hexagon", "black", "shape_hexagon", symmetry = 180),
)

internal class ShapeRound(val count: Int, val turned: Boolean, val outlines: Boolean, val twoSizes: Boolean = false, val spares: Int = 0)

internal fun shapeRound(level: Int) = when (level) {
    1 -> ShapeRound(6, turned = false, outlines = false)
    2 -> ShapeRound(8, turned = false, outlines = false)
    3 -> ShapeRound(8, turned = true, outlines = false)
    4 -> ShapeRound(10, turned = true, outlines = false)
    5 -> ShapeRound(10, turned = true, outlines = true)
    6 -> ShapeRound(10, turned = false, outlines = false, twoSizes = true)
    7 -> ShapeRound(12, turned = true, outlines = false, twoSizes = true)
    else -> ShapeRound(10, turned = true, outlines = false, twoSizes = true, spares = 2)
}

internal data class ShapePick(val toy: ShapeToy, val small: Boolean = false, val hasHole: Boolean = true)

private val lookalikes = listOf("circle", "oval")

internal fun shapePicks(round: ShapeRound, rng: Random): List<ShapePick> {
    if (!round.twoSizes) return shapesFor(round.count).shuffled(rng).map { ShapePick(it) }
    val lookalike = lookalikes.random(rng)
    val shapes = (classicShapes + extraShapes).filter { it.shape != lookalike }.shuffled(rng)
    val paired = shapes.take(round.count / 2)
    val spares = shapes.drop(paired.size).take(round.spares)
    return paired.flatMap { listOf(ShapePick(it), ShapePick(it, small = true)) }.shuffled(rng) +
        spares.mapIndexed { i, toy -> ShapePick(toy, small = i % 2 == 1, hasHole = false) }
}

internal fun shapesFor(count: Int): List<ShapeToy> = (classicShapes + extraShapes).take(count)

internal fun shapeSlots(n: Int): List<Pair<Float, Float>> {
    val cols = if (n <= 6) 3 else 4
    val rows = ceil(n / cols.toFloat()).toInt()
    return (0 until n).map { i ->
        val row = i / cols
        val inRow = if (row == rows - 1) n - row * cols else cols
        val col = i % cols
        ((col + 0.5f + (cols - inRow) / 2f) / cols) to ((row + 0.5f) / rows)
    }
}

internal fun turnToFit(toy: ShapeToy, pieceAngle: Int, holeAngle: Int): Int {
    val turn = Math.floorMod(holeAngle - pieceAngle, toy.symmetry)
    return if (turn * 2 > toy.symmetry) turn - toy.symmetry else turn
}

private class Piece(val toy: ShapeToy, val scale: Float, val home: Offset, val hole: Offset?, val holeAngle: Int, val angle: Int) {
    val at = Animatable(home, Offset.VectorConverter)
    val lift = Animatable(0f)
    val wiggle = Animatable(0f)
    val turn = Animatable(angle.toFloat())
    var placed by mutableStateOf(false)
    var heldBy: PointerId? = null
    var grabOffset = Offset.Zero
    var moved = 0f
}

@Composable
fun ShapesBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    var round by remember { mutableIntStateOf(0) }
    val climber = rememberClimber(Climb.SHAPES)
    var solved by remember(round) { mutableStateOf(false) }
    var misses by remember(round) { mutableIntStateOf(0) }
    val level = remember(round) { shapeRound(climber.level) }
    val boxShare = if (level.count <= 6) 0.27f else 0.2f
    val pieces = remember(area, round) {
        if (area == IntSize.Zero) return@remember emptyList()
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        val picks = shapePicks(level, Random)
        val holes = shapeSlots(level.count)
        val slots = shapeSlots(picks.size)
        val homes = slots.indices.shuffled().let { order -> if (order == slots.indices.toList()) order.reversed() else order }
        val turnable = picks.filter { it.toy.symmetry > 90 }.shuffled().take(if (level.turned) level.count / 2 + 1 else 0).toSet()
        picks.mapIndexed { i, pick ->
            val toy = pick.toy
            val jitter = if (level.outlines) Offset((Random.nextFloat() - 0.5f) * w * 0.06f, (Random.nextFloat() - 0.5f) * h * 0.03f) else Offset.Zero
            val hole = holes.getOrNull(i)?.takeIf { pick.hasHole }?.let { (hx, hy) -> Offset(w * (0.04f + 0.92f * hx), h * (0.04f + 0.4f * hy)) + jitter }
            val (sx, sy) = slots[homes[i]]
            val holeAngle = if (pick in turnable) listOf(90, 180, 270).filter { turnToFit(toy, 0, it) != 0 }.randomOrNull() ?: 0 else 0
            val angle = if (pick in turnable) listOf(0, 90, 180, 270).filter { turnToFit(toy, it, holeAngle) != 0 }.randomOrNull() ?: 0 else 0
            Piece(toy, if (pick.small) SMALL_SHAPE else 1f, Offset(w * (0.04f + 0.92f * sx), h * (0.52f + 0.4f * sy)), hole, holeAngle, angle)
        }
    }

    fun finish() {
        solved = true
        scope.launch {
            delay(350)
            toys.sounds.play("chime", volume = 0.7f)
            pieces.mapNotNull { it.hole }.forEach { floaters.burst(it, Color(0xFFF2C14B), FloaterKind.STAR, count = 2) }
            pieces.filter { it.hole == null }.forEach { scope.wiggle(it.wiggle) }
            toys.cheer(afterMs = 500)
            delay(NEXT_ROUND_MS + 900)
            climber.finish(if (misses > level.count) Outcome.ROUGH else Outcome.GOOD)
            round++
        }
    }

    val handler = remember(pieces) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                if (solved) return
                val box = area.width * boxShare
                val piece = pieces.filter { it.heldBy == null && !it.placed }.minByOrNull { (it.at.value - at).getDistance() } ?: return
                if ((piece.at.value - at).getDistance() > box * 0.6f) return
                piece.heldBy = id
                piece.grabOffset = piece.at.value - at
                piece.moved = 0f
                scope.launch { piece.lift.animateTo(1f, spring(stiffness = 600f)) }
                toys.sounds.say("color_${piece.toy.color}", "shape_${piece.toy.shape}", gapMs = 40)
                toys.buzz.play(Feel.TAP)
            }

            override fun move(id: PointerId, at: Offset) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                val target = (at + piece.grabOffset).keptInside(area, area.width * boxShare * 0.5f)
                piece.moved += (target - piece.at.value).getDistance()
                scope.launch { piece.at.snapTo(target) }
            }

            override fun up(id: PointerId) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                piece.heldBy = null
                scope.launch { piece.lift.animateTo(0f, spring(stiffness = 500f)) }
                val box = area.width * boxShare
                val hole = piece.hole?.takeIf { (piece.at.value - it).getDistance() < box * if (level.outlines) 0.4f else 0.6f }
                when {
                    hole != null -> {
                        piece.placed = true
                        scope.launch { piece.at.animateTo(hole, spring(dampingRatio = 0.6f, stiffness = 700f)) }
                        val spin = turnToFit(piece.toy, piece.angle, piece.holeAngle)
                        scope.launch { piece.turn.animateTo(piece.angle + spin.toFloat(), spring(dampingRatio = 0.6f, stiffness = 500f)) }
                        scope.wiggle(piece.wiggle)
                        floaters.burst(hole, Color(0xFFF2C14B), FloaterKind.STAR)
                        toys.sounds.play("fit")
                        toys.buzz.play(Feel.SETTLE)
                        if (pieces.all { it.placed || it.hole == null }) finish()
                    }
                    piece.moved > area.width * 0.04f -> {
                        misses++
                        scope.launch { piece.at.animateTo(piece.home, spring(dampingRatio = 0.7f, stiffness = 180f)) }
                        toys.sounds.play("slide", volume = 0.7f)
                        toys.buzz.play(Feel.SLIDE)
                    }
                    else -> {
                        scope.wiggle(piece.wiggle)
                        toys.buzz.play(Feel.SOFT)
                    }
                }
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(pieces, handler)) {
        val box = size.width * boxShare
        val tray = Color(0xFF9DBBD8)
        drawFeltRoundRect(tray, Offset(size.width * 0.02f, size.height * 0.01f), Size(size.width * 0.96f, size.height * 0.46f), size.width * 0.08f, 0.6f)
        pieces.forEach { piece ->
            val image = Art[piece.toy.picture] ?: return@forEach
            val hole = piece.hole ?: return@forEach
            val holeBox = box * piece.scale
            rotate(piece.holeAngle.toFloat(), hole) {
                scale(piece.toy.widthScale, 1f, hole) {
                    if (level.outlines) {
                        drawOutlineHole(image, hole, holeBox, Color(0xFF3D5A78).copy(alpha = 0.75f).compositeOver(tray), tray)
                    } else {
                        drawHole(image, hole, holeBox, Color(0xFF3D5A78), 0.55f)
                    }
                }
            }
        }
        pieces.sortedBy { it.lift.value }.forEach { piece ->
            val image = Art[piece.toy.picture] ?: return@forEach
            val p = piece.at.value
            rotate(piece.turn.value + piece.wiggle.value * 12f, p) {
                scale(piece.toy.widthScale, 1f, p) {
                    drawSprite(image, p, box * piece.scale * (1f + piece.lift.value * 0.12f), lift = piece.lift.value * 0.4f, shadow = !piece.placed || piece.lift.value > 0f)
                }
            }
        }
        drawFloaters(floaters, box * 0.45f)
    }
}

private const val OUTLINE_STEPS = 16
private const val SMALL_SHAPE = 0.6f

private fun DrawScope.drawOutlineHole(image: ImageBitmap, at: Offset, box: Float, ink: Color, fill: Color) {
    val width = box * 0.045f
    repeat(OUTLINE_STEPS) { i ->
        val angle = i * 2.0 * Math.PI / OUTLINE_STEPS
        drawHole(image, at + Offset((cos(angle) * width).toFloat(), (sin(angle) * width).toFloat()), box * 0.96f, ink, 1f)
    }
    drawHole(image, at, box * 0.96f, fill, 1f)
}

private fun DrawScope.drawHole(image: ImageBitmap, at: Offset, box: Float, tint: Color, alpha: Float) {
    val scale = min(box / image.width, box / image.height)
    val w = image.width * scale
    val h = image.height * scale
    drawImage(
        image,
        dstOffset = IntOffset((at.x - w / 2).roundToInt(), (at.y - h / 2).roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
        colorFilter = ColorFilter.tint(tint),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}
