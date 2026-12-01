package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.FloaterKind
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random
import kotlin.math.roundToInt

private data class ShapeToy(val shape: String, val color: String)

private val shapeToys = listOf(
    ShapeToy("circle", "red"),
    ShapeToy("square", "blue"),
    ShapeToy("triangle", "green"),
    ShapeToy("star", "yellow"),
    ShapeToy("heart", "pink"),
    ShapeToy("oval", "purple"),
)

private val lookAlikes = setOf("circle", "oval")

internal fun shapeCount(round: Int) = listOf(2, 3, 4, 6)[round.coerceAtMost(3)]

internal fun shapeSlots(n: Int): List<Pair<Float, Float>> = when (n) {
    2 -> listOf(0.3f to 0.5f, 0.7f to 0.5f)
    3 -> listOf(0.2f to 0.5f, 0.5f to 0.5f, 0.8f to 0.5f)
    4 -> listOf(0.3f to 0.25f, 0.7f to 0.25f, 0.3f to 0.75f, 0.7f to 0.75f)
    else -> listOf(0.2f, 0.5f, 0.8f).let { xs -> xs.map { it to 0.25f } + xs.map { it to 0.75f } }
}

private fun pickToys(n: Int, rng: Random): List<ShapeToy> {
    while (true) {
        val pick = shapeToys.shuffled(rng).take(n)
        if (n >= 4 || pick.count { it.shape in lookAlikes } < 2) return pick
    }
}

private class Piece(val toy: ShapeToy, val home: Offset, val hole: Offset) {
    val at = Animatable(home, Offset.VectorConverter)
    val lift = Animatable(0f)
    val wiggle = Animatable(0f)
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
    var solved by remember(round) { mutableStateOf(false) }
    val scattered = round >= 4
    val count = shapeCount(round)
    val boxShare = when (count) { 2 -> 0.3f; 3 -> 0.26f; 4 -> 0.28f; else -> 0.27f }
    val pieces = remember(area, round) {
        if (area == IntSize.Zero) return@remember emptyList()
        val w = area.width.toFloat()
        val h = area.height.toFloat()
        val slots = shapeSlots(count)
        val homes = slots.indices.shuffled().let { order -> if (count > 1 && order == slots.indices.toList()) order.reversed() else order }
        pickToys(count, Random).mapIndexed { i, toy ->
            val (hx, hy) = slots[i]
            val jitter = if (scattered) Offset((Random.nextFloat() - 0.5f) * w * 0.08f, (Random.nextFloat() - 0.5f) * h * 0.05f) else Offset.Zero
            val hole = Offset(w * hx, h * (0.04f + 0.36f * hy)) + jitter
            val (sx, sy) = slots[homes[i]]
            Piece(toy, Offset(w * sx, h * (0.56f + 0.34f * sy)), hole)
        }
    }

    fun finish() {
        solved = true
        scope.launch {
            delay(350)
            toys.sounds.play("chime", volume = 0.7f)
            pieces.forEach { floaters.burst(it.hole, Color(0xFFF2C14B), FloaterKind.STAR, count = 2) }
            toys.cheer(afterMs = 500)
            delay(NEXT_ROUND_MS + 900)
            round++
        }
    }

    val handler = remember(pieces) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                if (solved) return
                val box = area.width * boxShare
                val piece = pieces.filter { it.heldBy == null }.minByOrNull { (it.at.value - at).getDistance() } ?: return
                if ((piece.at.value - at).getDistance() > box * 0.6f) return
                piece.heldBy = id
                piece.grabOffset = piece.at.value - at
                piece.moved = 0f
                if (piece.placed) piece.placed = false
                scope.launch { piece.lift.animateTo(1f, spring(stiffness = 600f)) }
                toys.sounds.say("color_${piece.toy.color}", "shape_${piece.toy.shape}", gapMs = 40)
                toys.buzz.play(Feel.TAP)
            }

            override fun move(id: PointerId, at: Offset) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                val target = at + piece.grabOffset
                piece.moved += (target - piece.at.value).getDistance()
                scope.launch { piece.at.snapTo(target) }
            }

            override fun up(id: PointerId) {
                val piece = pieces.firstOrNull { it.heldBy == id } ?: return
                piece.heldBy = null
                scope.launch { piece.lift.animateTo(0f, spring(stiffness = 500f)) }
                val near = (piece.at.value - piece.hole).getDistance() < area.width * if (scattered) 0.11f else 0.16f
                when {
                    near -> {
                        piece.placed = true
                        scope.launch { piece.at.animateTo(piece.hole, spring(dampingRatio = 0.6f, stiffness = 700f)) }
                        scope.wiggle(piece.wiggle)
                        floaters.burst(piece.hole, Color(0xFFF2C14B), FloaterKind.STAR)
                        toys.sounds.play("fit")
                        toys.buzz.play(Feel.SETTLE)
                        if (pieces.all { it.placed }) finish()
                    }
                    piece.moved > area.width * 0.04f -> {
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
        val trayTop = size.height * 0.02f
        val trayHeight = size.height * 0.44f
        drawFeltRoundRect(Color(0xFF9DBBD8), Offset(size.width * 0.04f, trayTop), Size(size.width * 0.92f, trayHeight), size.width * 0.08f, 0.6f)
        pieces.forEach { piece ->
            val image = Art[piece.toy.shape] ?: return@forEach
            val scale = min(box / image.width, box / image.height)
            val w = image.width * scale
            val h = image.height * scale
            drawImage(
                image,
                dstOffset = IntOffset((piece.hole.x - w / 2).roundToInt(), (piece.hole.y - h / 2).roundToInt()),
                dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                colorFilter = ColorFilter.tint(Color(0xFF3D5A78)),
                alpha = 0.55f,
                filterQuality = FilterQuality.Medium,
            )
        }
        pieces.sortedBy { it.lift.value }.forEach { piece ->
            val image = Art[piece.toy.shape] ?: return@forEach
            val p = piece.at.value
            rotate(piece.wiggle.value * 12f, p) {
                drawSprite(image, p, box * (1f + piece.lift.value * 0.12f), lift = piece.lift.value * 0.4f, shadow = !piece.placed || piece.lift.value > 0f)
            }
        }
        drawFloaters(floaters, box * 0.45f)
    }
}
