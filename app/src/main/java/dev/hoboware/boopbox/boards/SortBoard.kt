package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.BAR_SPACE
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawBackdrop
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSoftShadow
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.underTheBar
import dev.hoboware.boopbox.ui.wiggle
import dev.hoboware.boopbox.ui.wobbleOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val wicker = lit(Color(0xFFE9C58F))
private val patch = Color(0xFFFFF6E6)
private val outlineInk = Color(0xFF6D5549)

private const val PLACE = "tidy_floor"
private const val BASKET_HEIGHT = 0.95f
private const val IN_BASKET = 0.6f
private const val BEHIND_THE_RIM = 0.62f
private const val INTO_MS = 430
private const val HOP_MS = 620
private const val WAVE_GAP_MS = 110L
private const val WIDEST_BASKET = 0.42f
private const val WIDEST_OF_TWO_ROWS = 0.27f
private const val WIDEST_ROUND = 6

private val settle = spring<Offset>(dampingRatio = 0.55f, stiffness = 420f)

internal class ToyFloor(val columns: Int, val rows: Int, val size: Float)

internal fun toyFloor(toys: Int): ToyFloor = when {
    toys <= 4 -> ToyFloor(columns = 2, rows = 2, size = 0.32f)
    toys <= 6 -> ToyFloor(columns = 3, rows = 2, size = 0.28f)
    toys <= 8 -> ToyFloor(columns = 4, rows = 2, size = 0.235f)
    toys <= 9 -> ToyFloor(columns = 3, rows = 3, size = 0.23f)
    else -> ToyFloor(columns = 4, rows = 3, size = 0.215f)
}

private const val FAR_ROW = 0.40f
private const val FAR_ROW_BY_TWO_SHELVES = 0.36f
private const val NEAR_ROW = 0.72f
private const val NEAR_ROW_BY_TWO_SHELVES = 0.61f
private const val BASKETS_IN_ROW = 4

internal fun basketRows(baskets: Int): List<Int> =
    if (baskets <= BASKETS_IN_ROW) listOf(baskets) else listOf(baskets / 2, baskets - baskets / 2)

internal fun nearRow(baskets: Int): Float = if (baskets <= BASKETS_IN_ROW) NEAR_ROW else NEAR_ROW_BY_TWO_SHELVES

internal fun farRow(baskets: Int): Float = if (baskets <= BASKETS_IN_ROW) FAR_ROW else FAR_ROW_BY_TWO_SHELVES

internal fun toyHomes(toys: Int, far: Float, near: Float, rng: Random): List<Offset> {
    val floor = toyFloor(toys)
    val across = 1f / floor.columns
    return List(toys) { i ->
        val row = i / floor.columns
        val inRow = min(floor.columns, toys - row * floor.columns)
        val lean = if (floor.columns < 4) (row % 2 - 0.5f) * 0.08f else 0f
        val x = 0.5f + (i % floor.columns - (inRow - 1) / 2f) * across + lean + (rng.nextFloat() - 0.5f) * 0.03f
        val half = floor.size / 2 + 0.01f
        Offset(x.coerceIn(half, 1f - half), lerp(far, near, row / (floor.rows - 1f)) + (rng.nextFloat() - 0.5f) * 0.016f)
    }
}

private const val ROW_GAP = 0.36f
private const val OPENING = 0.35f

internal fun basketPlaces(baskets: Int, w: Float, h: Float): List<Rect> {
    val rows = basketRows(baskets)
    return List(baskets) { k ->
        val row = if (k < rows.first()) 0 else 1
        val slot = w / rows[row]
        val wide = min(slot * 0.95f, w * if (rows.size == 1) WIDEST_BASKET else WIDEST_OF_TWO_ROWS)
        val tall = wide * BASKET_HEIGHT
        val left = slot * (k - row * rows.first()) + (slot - wide) / 2
        val bottom = h * 0.985f - (rows.lastIndex - row) * tall * (1f + ROW_GAP)
        Rect(left, bottom - tall, left + wide, bottom)
    }
}

internal fun basketAt(at: Offset, baskets: List<Rect>, reach: Float): Int? =
    baskets.indices.filter { baskets[it].inflate(reach).contains(at) }
        .minByOrNull { k -> (baskets[k].let { Offset(it.center.x, it.top + it.height * OPENING) } - at).getDistance() }

private class Toy(val thing: Thing, val home: Offset) {
    val bin get() = thing.bin
    val at = Animatable(home, Offset.VectorConverter)
    val fall = Animatable(1f)
    val into = Animatable(0f)
    val hop = Animatable(0f)
    var heldBy by mutableStateOf<PointerId?>(null)
    var grab = Offset.Zero
    var place by mutableIntStateOf(-1)
    val sorted get() = place >= 0
}

private class Basket {
    val shake = Animatable(0f)
    val hop = Animatable(0f)
}

private fun unitStar() = Path().apply {
    repeat(10) { i ->
        val reach = if (i % 2 == 0) 1.12f else 0.56f
        val angle = Math.PI / 5 * i - Math.PI / 2
        val x = (cos(angle) * reach).toFloat()
        val y = (sin(angle) * reach).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun unitHeart() = Path().apply {
    moveTo(0f, 0.95f)
    cubicTo(-1.5f, -0.05f, -0.85f, -1.15f, 0f, -0.45f)
    cubicTo(0.85f, -1.15f, 1.5f, -0.05f, 0f, 0.95f)
    close()
}

private val star = unitStar()
private val heart = unitHeart()

private fun DrawScope.drawShape(shape: SortShape, color: Color, at: Offset, radius: Float) {
    when (shape) {
        SortShape.CIRCLE -> drawFeltCircle(color, radius, at)
        SortShape.SQUARE -> drawFeltRoundRect(color, at - Offset(radius * 0.88f, radius * 0.88f), Size(radius * 1.76f, radius * 1.76f), radius * 0.24f)
        SortShape.STAR, SortShape.HEART -> {
            val unit = if (shape == SortShape.STAR) star else heart
            withTransform({ translate(at.x, at.y); scale(radius, radius, Offset.Zero) }) { drawPath(unit, color) }
        }
    }
}

private fun DrawScope.drawMark(mark: Mark, foot: Offset, box: Float, pose: Pose = Pose(), shadow: Float = 0.42f) {
    when (mark) {
        is Mark.Toy -> Art[mark.kind]?.let { drawStanding(it, foot, box, pose, light = mark.paint.tint, shadow = shadow) }
        is Mark.Picture -> Art[mark.name]?.let { drawStanding(it, foot, box, pose, shadow = shadow) }
        is Mark.Blob, is Mark.Outline -> {
            val radius = box * 0.42f
            val middle = foot + Offset(pose.slide * box, -radius - pose.lift * box)
            if (shadow > 0f) drawSoftShadow(foot, box * 0.95f, box * 0.26f, shadow)
            if (mark is Mark.Blob) drawShape(mark.shape, mark.paint.color, middle, radius) else if (mark is Mark.Outline) drawShape(mark.shape, outlineInk, middle, radius)
        }
    }
}

private fun tallness(mark: Mark): Float = when (mark) {
    is Mark.Toy -> Art[mark.kind]?.let { spriteSize(it, 1f).height } ?: 1f
    is Mark.Picture -> Art[mark.name]?.let { spriteSize(it, 1f).height } ?: 1f
    is Mark.Blob, is Mark.Outline -> 0.84f
}

private fun spotIn(basket: Rect, toy: Toy): Offset {
    val (across, deepest) = when (toy.place) {
        0 -> -0.16f to 0.70f
        1 -> 0.16f to 0.74f
        else -> 0f to 0.56f
    }
    val tall = tallness(toy.thing.mark) * IN_BASKET / BASKET_HEIGHT
    return Offset(basket.center.x + basket.width * across, basket.top + basket.height * (tall + deepest - 0.78f).coerceIn(0.40f, deepest))
}

private fun DrawScope.drawSorted(toy: Toy, basket: Rect, box: Float, pose: Pose, shadow: Float = 0f) {
    val t = toy.into.value
    val foot = lerp(toy.at.value, spotIn(basket, toy), FastOutSlowInEasing.transform(t))
    val rise = sin(t * PI.toFloat()) * basket.height * 0.55f
    drawMark(toy.thing.mark, foot - Offset(0f, rise), lerp(box, min(box, basket.width * IN_BASKET), t), pose, shadow)
}

private fun DrawScope.drawBasket(bin: Bin, basket: Rect, toys: List<Toy>, box: Float, pose: Pose) {
    val back = Art["tidy_basket"] ?: return
    val front = Art["tidy_basket_front"] ?: return
    val light: ColorFilter? = bin.paint?.tint ?: wicker
    drawStanding(back, basket.bottomCenter, basket.width, pose, light = light)
    drawSoftShadow(Offset(basket.center.x, basket.top + basket.height * (0.42f - pose.lift)), basket.width * 0.84f, basket.height * 0.5f, 0.5f)
    val inside = toys.filter { it.into.value > BEHIND_THE_RIM }
    inside.sortedBy { spotIn(basket, it).y }.forEach {
        drawSorted(it, basket, box, Pose(lift = pose.lift * 1.5f, squash = pose.squash, tilt = pose.tilt + (it.place % 2 - 0.5f) * 14f), shadow = 0.5f)
    }
    drawStanding(front, basket.bottomCenter, basket.width, pose, light = light, shadow = 0f)
    bin.mark?.let {
        val at = Offset(basket.center.x, basket.top + basket.height * (0.80f - pose.lift))
        val badge = basket.width * 0.185f
        drawFeltCircle(patch, badge, at)
        drawMark(it, at + Offset(0f, badge * 0.72f), badge * 1.55f, shadow = 0f)
    }
    toys.filter { it.into.value <= BEHIND_THE_RIM }.forEach { drawSorted(it, basket, box, Pose()) }
}

@Composable
fun SortBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val climber = rememberClimber(Climb.SORT)
    val place = rememberPlace(PLACE, LocalLook.current.id)
    var round by remember { mutableIntStateOf(0) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val lastRule = remember { mutableStateOf<SortRule?>(null) }
    val sorting = remember(round) { sortRound(climber.level, lastRule.value, Random).also { lastRule.value = it.rule } }
    val bins = sorting.bins
    val baskets = remember(round) { bins.map { Basket() } }
    val away = remember { Animatable(1f) }
    var hovered by remember(round) { mutableStateOf(emptySet<Int>()) }
    var misses by remember(round) { mutableIntStateOf(0) }
    val floaters = rememberFloaters()
    val w = area.width.toFloat()
    val h = area.height.toFloat()
    val box = w * toyFloor(sorting.things.size).size
    val things = remember(round, area) {
        if (area == IntSize.Zero) emptyList()
        else toyHomes(sorting.things.size, farRow(bins.size), nearRow(bins.size), Random).mapIndexed { i, home -> Toy(sorting.things[i], Offset(home.x * w, home.y * h)) }
    }

    LaunchedEffect(things, place != null) {
        if (things.isEmpty() || place == null) return@LaunchedEffect
        launch { away.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 260f)) }
        things.forEachIndexed { i, toy ->
            launch {
                delay(40L + i * 45L)
                toy.fall.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 260f))
            }
        }
    }

    val places = remember(bins.size, area) { basketPlaces(bins.size, w, h) }

    fun basket(k: Int): Rect = places[k]

    fun middleOf(toy: Toy) = toy.at.value - Offset(0f, box / 2)

    fun basketUnder(toy: Toy) = basketAt(middleOf(toy), places, reach = box * 0.4f)

    fun hop(toy: Toy) = scope.launch {
        toy.hop.snapTo(0f)
        toy.hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
    }

    fun celebrate() = scope.launch {
        delay(INTO_MS + 120L)
        toys.cheer()
        repeat(2) {
            baskets.forEachIndexed { k, basket ->
                launch {
                    delay(k * WAVE_GAP_MS)
                    floaters.burst(basket(k).topCenter, Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
                    basket.hop.snapTo(0f)
                    basket.hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
                }
            }
            delay(HOP_MS + baskets.size * WAVE_GAP_MS + 140L)
        }
        delay(350)
        away.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        round++
    }

    fun putAway(toy: Toy) {
        toy.place = things.count { it.sorted && it.bin == toy.bin }
        scope.launch { toy.into.animateTo(1f, tween(INTO_MS, easing = LinearEasing)) }
        scope.launch {
            delay(INTO_MS * 7L / 10)
            scope.wiggle(baskets[toy.bin].shake)
            floaters.burst(basket(toy.bin).topCenter, bins[toy.bin].paint?.color ?: Color(0xFFE88AA0), FloaterKind.HEART, count = 2)
        }
        toys.sounds.play("plink_${things.count { it.sorted }.coerceIn(1, 10)}", volume = 0.6f)
        toys.buzz.play(Feel.POP)
        if (things.all { it.sorted }) {
            climber.finish(if (misses <= 1) Outcome.GOOD else if (misses > things.size / 2) Outcome.ROUGH else Outcome.OKAY)
            celebrate()
        }
    }

    fun missed(toy: Toy, target: Int) {
        misses++
        toys.notQuite()
        scope.wiggle(baskets[target].shake)
        scope.launch { toy.at.animateTo(toy.home, settle) }
        scope.launch {
            delay(420)
            baskets[toy.bin].hop.snapTo(0f)
            baskets[toy.bin].hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
        }
    }

    fun touchedRoom(at: Offset) {
        val k = bins.indices.firstOrNull { basket(it).contains(at) }
        if (k != null) {
            scope.wiggle(baskets[k].shake)
            bins[k].paint?.let { toys.sounds.say("color_${it.name}", interrupt = true) }
            toys.sounds.play("tok", volume = 0.4f)
            toys.buzz.play(Feel.TAP)
            return
        }
        toys.buzz.play(Feel.SOFT)
        floaters.burst(at, Color(0xFFF2C14B), FloaterKind.STAR, count = 1)
        things.filter { !it.sorted && it.heldBy == null }.minByOrNull { (middleOf(it) - at).getDistance() }?.let(::hop)
    }

    val handler = object : Fingers {
        override fun down(id: PointerId, at: Offset) {
            val toy = things.filter { !it.sorted && it.heldBy == null }.minByOrNull { (middleOf(it) - at).getDistance() }
            if (toy == null || (middleOf(toy) - at).getDistance() > box * 0.75f) return touchedRoom(at)
            toy.heldBy = id
            toy.grab = middleOf(toy) - at
            toys.sounds.say(*toy.thing.words.toTypedArray(), gapMs = 40, interrupt = true)
            toys.buzz.play(Feel.TAP)
        }

        override fun move(id: PointerId, at: Offset) {
            val toy = things.firstOrNull { it.heldBy == id } ?: return
            val middle = (at + toy.grab).keptInside(area, box * 0.45f)
            scope.launch { toy.at.snapTo(middle + Offset(0f, box / 2)) }
            hovered = things.filter { it.heldBy != null }.mapNotNull(::basketUnder).toSet()
        }

        override fun up(id: PointerId) {
            val toy = things.firstOrNull { it.heldBy == id } ?: return
            toy.heldBy = null
            hovered = emptySet()
            when (val target = basketUnder(toy)) {
                toy.bin -> putAway(toy)
                null -> {
                    val moved = (toy.at.value - toy.home).getDistance() > box * 0.1f
                    val floor = toy.at.value.y.coerceIn(h * (farRow(bins.size) - 0.03f), h * (nearRow(bins.size) + 0.02f))
                    if (moved) scope.launch { toy.at.animateTo(Offset(toy.at.value.x, floor), settle) } else hop(toy)
                }
                else -> missed(toy, target)
            }
        }
    }

    val growth = List(WIDEST_ROUND) { animateFloatAsState(if (it in hovered) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "basket") }

    Box(Modifier.underTheBar()) {
        Canvas(Modifier.fillMaxSize().padding(bottom = BAR_SPACE).onSizeChanged { area = it }.fingers(things, handler)) {
            drawBackdrop(place ?: return@Canvas)
            things.filter { !it.sorted && it.heldBy == null }.sortedBy { it.at.value.y }.forEach { toy ->
                val hop = hopPose(toy.hop.value, 0.35f)
                val fall = toy.fall.value.coerceAtLeast(0f)
                drawMark(toy.thing.mark, toy.at.value, box, Pose(lift = hop.lift + fall * h * 0.8f / box, squash = hop.squash - toy.fall.value.coerceAtMost(0f) * 0.8f))
            }
            bins.forEachIndexed { k, bin ->
                val home = basket(k)
                val grown = home.width * 0.07f * growth[k].value
                val shown = Rect(home.left - grown / 2, home.top - grown, home.right + grown / 2, home.bottom).translate(0f, away.value * home.height * 1.6f)
                val hop = hopPose(baskets[k].hop.value, 0.16f)
                val pose = Pose(lift = hop.lift, squash = hop.squash, tilt = wobbleOffset(baskets[k].shake.value, 7f, 18f))
                drawBasket(bin, shown, things.filter { it.sorted && it.bin == k }, box, pose)
            }
            things.filter { it.heldBy != null }.forEach { drawMark(it.thing.mark, it.at.value + Offset(0f, box * 0.06f), box * 1.14f, Pose(lift = 0.08f)) }
            drawFloaters(floaters, w * 0.13f)
        }
    }
}
