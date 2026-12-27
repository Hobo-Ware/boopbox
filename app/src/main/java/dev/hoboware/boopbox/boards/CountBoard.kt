package dev.hoboware.boopbox.boards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.BAR_SPACE
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawBackdrop
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawHole
import dev.hoboware.boopbox.ui.drawSoftShadow
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.underTheBar
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

internal enum class Exit { FLY, SWIM, DROP, TWINKLE }

internal class CountSet(val picture: String, val place: String, val exit: Exit, val turned: Float = 10f, val light: Color = Color.White)

internal val countSets = listOf(
    CountSet("ladybug", "count_ladybug", Exit.FLY, turned = 24f),
    CountSet("fish", "count_fish", Exit.SWIM),
    CountSet("apple", "count_apple", Exit.DROP),
    CountSet("star", "count_star", Exit.TWINKLE),
    CountSet("strawberry", "count_strawberry", Exit.DROP, turned = 16f),
    CountSet("daisy", "count_daisy", Exit.TWINKLE, turned = 16f),
)

internal fun exitOrder(exit: Exit, spots: List<Offset>): List<Int> = spots.indices.sortedBy { i ->
    when (exit) {
        Exit.FLY -> spots[i].y
        Exit.DROP -> -spots[i].y
        Exit.SWIM -> spots[i].x
        Exit.TWINKLE -> spots[i].x + spots[i].y
    }
}

internal enum class CountGame { FILL, SPOTS, NUMBER, DOWN }

internal data class CountRound(val game: CountGame, val goal: Int, val places: Int = goal)

private fun goalIn(range: IntRange, previous: Int?, rng: Random) = range.filter { it != previous }.random(rng)

internal fun countRound(level: Int, previous: Int?, rng: Random) = when (level) {
    1 -> CountRound(CountGame.FILL, goalIn(3..5, previous, rng))
    2 -> CountRound(CountGame.FILL, goalIn(4..7, previous, rng))
    3 -> CountRound(CountGame.FILL, goalIn(5..10, previous, rng))
    4 -> CountRound(CountGame.FILL, 15)
    5 -> CountRound(CountGame.FILL, 20)
    6 -> CountRound(CountGame.SPOTS, goalIn(4..9, previous, rng))
    7 -> goalIn(3..8, previous, rng).let { CountRound(CountGame.NUMBER, it, places = it + rng.nextInt(2, 5)) }
    else -> CountRound(CountGame.DOWN, 10)
}

private val fewSpots = mapOf(
    3 to listOf(Offset(0.5f, 0.17f), Offset(0.27f, 0.62f), Offset(0.73f, 0.62f)),
    4 to listOf(Offset(0.27f, 0.22f), Offset(0.73f, 0.22f), Offset(0.27f, 0.7f), Offset(0.73f, 0.7f)),
    5 to listOf(Offset(0.27f, 0.15f), Offset(0.73f, 0.15f), Offset(0.5f, 0.44f), Offset(0.27f, 0.74f), Offset(0.73f, 0.74f)),
)

private val rowsOf = mapOf(
    6 to listOf(2, 2, 2), 7 to listOf(2, 3, 2), 8 to listOf(3, 2, 3), 9 to listOf(3, 3, 3), 10 to listOf(3, 2, 3, 2),
    11 to listOf(3, 3, 2, 3), 12 to listOf(3, 3, 3, 3), 15 to listOf(3, 3, 3, 3, 3), 20 to listOf(4, 4, 4, 4, 4),
)

internal fun countSpots(round: CountRound, rng: Random): List<Offset> {
    fun nudge(by: Float) = Offset((rng.nextFloat() - 0.5f) * by, (rng.nextFloat() - 0.5f) * by)
    fewSpots[round.places]?.let { few -> return few.map { it + nudge(0.06f) } }
    val rows = rowsOf.getValue(round.places)
    val columns = rows.max()
    return rows.flatMapIndexed { row, inRow ->
        List(inRow) { i ->
            val x = if (columns == 2) 0.27f + 0.46f * i + (if (row % 2 == 0) -0.02f else 0.03f) else (i + 0.5f + (columns - inRow) / 2f) / columns
            val step = if (inRow == columns && i % 2 == 1) 0.1f else -0.06f
            Offset(x, (row + 0.5f + step) / rows.size) + nudge(0.03f)
        }
    }
}

internal fun countOutcome(round: CountRound, extra: Int) = when (round.game) {
    CountGame.DOWN, CountGame.SPOTS -> Outcome.GOOD
    CountGame.FILL -> if (extra <= round.goal) Outcome.GOOD else Outcome.OKAY
    CountGame.NUMBER -> when (extra) {
        0 -> Outcome.GOOD
        1, 2 -> Outcome.OKAY
        else -> Outcome.ROUGH
    }
}

private const val SETTLE_MS = 1_300L
private const val TOP_PLINK = 10
private const val MAX_BUZZES = 10
private const val HOP_MS = 560
private const val EXIT_MS = 1_150
private const val EXIT_SPREAD_MS = 450L
private const val EMPTY_ALPHA = 0.72f
private const val FADED = 0.42f
private val goalInk = Color(0xFFC23A26)
private val hint = Color(0xFFFFF3CF)
private val faded = (255f * FADED).let { pale ->
    val kept = 1f - FADED
    ColorFilter.colorMatrix(
        ColorMatrix(floatArrayOf(kept, 0f, 0f, 0f, pale, 0f, kept, 0f, 0f, pale * 0.96f, 0f, 0f, kept, 0f, pale * 0.84f, 0f, 0f, 0f, 1f, 0f)),
    )
}

private fun plink(n: Int) = "plink_${n.coerceIn(1, TOP_PLINK)}"

private fun plinkRate(n: Int) = 1f + 0.04f * (n - TOP_PLINK).coerceAtLeast(0)

private fun Toys.countAloud(n: Int) {
    sounds.play(plink(n), rate = plinkRate(n), volume = 0.7f)
    sounds.say("n$n", interrupt = true)
    buzz.count(n.coerceIn(1, MAX_BUZZES))
}

private class Place(val spot: Offset, turned: Float) {
    val turn = (Random.nextFloat() - 0.5f) * 2f * turned
    val ghost = Animatable(0f)
    val pop = Animatable(0f)
    val wiggle = Animatable(0f)
    val hop = Animatable(1f)
    val nudge = Animatable(0f)
    val exit = Animatable(0f)
    var order by mutableIntStateOf(0)
}

private fun exitPose(exit: Exit, t: Float, seed: Float): Pose = when (exit) {
    Exit.FLY -> Pose(lift = 7f * t * t, slide = sin(t * 5f + seed * 9f) * 0.5f * t, tilt = sin(t * 9f + seed * 9f) * 14f * t)
    Exit.SWIM -> Pose(slide = -8f * t * t + 0.16f * sin(t * PI.toFloat()), lift = sin(t * 12f) * 0.05f, tilt = sin(t * 14f) * 5f)
    Exit.DROP -> Pose(lift = -9f * t * t + 0.5f * t, tilt = 70f * (seed - 0.5f) * t)
    Exit.TWINKLE -> Pose(tilt = 160f * t * t)
}

@Composable
private fun CountScene(set: CountSet, nextPlace: String, round: CountRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val context = LocalContext.current
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val density = LocalDensity.current
    val top = with(density) { 146.dp.toPx() }
    val backdrop = rememberPlace(set.place, look.id)
    val places = remember { countSpots(round, Random).map { Place(it, set.turned) } }
    val goingDown = round.game == CountGame.DOWN
    val goalShown = round.game == CountGame.SPOTS || round.game == CountGame.NUMBER
    var area by remember { mutableStateOf(IntSize.Zero) }
    val done by remember { derivedStateOf { places.count { it.order > 0 } } }
    var extra by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    var settle by remember { mutableStateOf<Job?>(null) }
    val numberPop = remember { Animatable(1f) }
    val box = with(density) {
        when {
            round.places <= 5 -> 124.dp
            round.places <= 9 -> 104.dp
            round.places <= 12 -> 96.dp
            else -> 80.dp
        }.toPx()
    }

    fun at(place: Place) = Offset(
        x = (place.spot.x * area.width).coerceIn(box * 0.55f, (area.width - box * 0.55f).coerceAtLeast(box * 0.55f)),
        y = top + place.spot.y * (area.height - top),
    )

    LaunchedEffect(nextPlace, look) { Places.load(context, nextPlace, look.id) }
    LaunchedEffect(backdrop != null) {
        if (backdrop == null) return@LaunchedEffect
        places.forEachIndexed { i, place ->
            launch {
                delay(200L + i * 45L)
                if (goingDown) launch { place.pop.animateTo(1f, Bouncy) }
                place.ghost.animateTo(1f, Bouncy)
            }
        }
    }

    fun bumpNumber() = scope.launch {
        numberPop.snapTo(1.25f)
        numberPop.animateTo(1f, Bouncy)
    }

    suspend fun countAgain(taken: List<Place>) {
        val gap = if (taken.size > TOP_PLINK) 70L else 150L
        taken.forEachIndexed { i, place ->
            scope.launch { place.hop.snapTo(0f); place.hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing)) }
            toys.sounds.play(plink(i + 1), rate = plinkRate(i + 1), volume = 0.5f)
            delay(gap)
        }
        bumpNumber()
        toys.sounds.say("n${taken.size}")
        delay(900)
    }

    fun finish() {
        leaving = true
        scope.launch {
            delay(if (goingDown) 450 else 850)
            if (goingDown) {
                places.forEach { floaters.burst(at(it), Color(0xFFF2C14B), FloaterKind.STAR, count = 1) }
                toys.sounds.play("chime", volume = 0.6f)
                toys.sounds.say("all_gone")
                delay(1100)
            } else {
                val taken = places.filter { it.order > 0 }.sortedBy { it.order }
                countAgain(taken)
                toys.cheer(afterMs = 200)
                delay(1300)
                toys.sounds.play("whoosh", volume = 0.5f)
                coroutineScope {
                    exitOrder(set.exit, taken.map { it.spot }).forEachIndexed { turn, i ->
                        launch { delay(turn * EXIT_SPREAD_MS / taken.size); taken[i].exit.animateTo(1f, tween(EXIT_MS, easing = LinearEasing)) }
                    }
                }
            }
            onDone(countOutcome(round, extra))
        }
    }

    fun sendBack(place: Place) {
        extra++
        scope.launch {
            delay(420)
            toys.sounds.play("whoosh", volume = 0.6f)
            toys.buzz.play(Feel.SLIDE)
            place.pop.animateTo(0f, tween(260))
            place.order = 0
            if (done == round.goal) settle = scope.launch { delay(SETTLE_MS); finish() }
        }
    }

    fun take(place: Place) {
        settle?.cancel()
        place.order = done + 1
        val n = done
        if (goingDown) {
            scope.launch { place.exit.animateTo(1f, tween(EXIT_MS, easing = LinearEasing)) }
        } else {
            scope.launch { place.pop.animateTo(1f, Bouncy) }
        }
        floaters.burst(at(place), Color(0xFFF2C14B), FloaterKind.STAR, count = 2)
        bumpNumber()
        val said = if (goingDown) round.goal - n else n
        if (said > 0) toys.countAloud(said) else toys.buzz.play(Feel.SETTLE)
        when {
            round.game == CountGame.NUMBER && n > round.goal -> sendBack(place)
            round.game == CountGame.NUMBER && n == round.goal -> settle = scope.launch { delay(SETTLE_MS); finish() }
            n == places.size -> finish()
        }
    }

    fun missed(p: Offset) {
        if (round.game != CountGame.NUMBER) extra++
        floaters.burst(p, Color(0xFFF2C14B), FloaterKind.STAR, count = 1)
        toys.buzz.play(Feel.SOFT)
        val next = places.filter { it.order == 0 }.minByOrNull { (at(it) - p).getDistance() } ?: return
        scope.launch { next.nudge.snapTo(1f); next.nudge.animateTo(0f, tween(700)) }
    }

    fun touched(p: Offset) {
        val near = places.minBy { (at(it) - p).getDistance() }
        val distance = (at(near) - p).getDistance()
        val shown = if (goalShown) round.goal else if (goingDown) round.goal - done else done
        when {
            leaving -> toys.buzz.play(Feel.SOFT)
            near.order == 0 && distance < box * 0.68f && (round.game != CountGame.NUMBER || done <= round.goal) -> take(near)
            near.order > 0 && !goingDown && distance < box * 0.62f -> {
                extra += if (round.game == CountGame.NUMBER) 0 else 1
                scope.wiggle(near.wiggle)
                toys.sounds.say("n${near.order}")
                toys.sounds.play(plink(near.order), rate = plinkRate(near.order), volume = 0.5f)
                toys.buzz.play(Feel.TAP)
            }
            p.y < top -> {
                if (shown > 0) toys.sounds.say("n$shown")
                bumpNumber()
                toys.buzz.play(Feel.TAP)
            }
            round.game == CountGame.NUMBER && done >= round.goal -> toys.buzz.play(Feel.SOFT)
            else -> missed(p)
        }
    }

    Box(Modifier.fillMaxSize().padding(bottom = BAR_SPACE)) {
        Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.onEachDown { touched(it) }) {
            drawBackdrop(backdrop ?: return@Canvas)
            val image = Art[set.picture] ?: return@Canvas
            places.forEach { place ->
                val spot = at(place)
                if (!goingDown && place.pop.value < 1f) {
                    val swell = 1f + 0.16f * sin(place.nudge.value * PI.toFloat()) + 0.1f * place.nudge.value
                    drawEmptySpot(image, spot, box * place.ghost.value * swell, place.turn, alpha = 1f - place.pop.value.coerceIn(0f, 1f))
                }
            }
            places.filter { it.pop.value > 0f && it.exit.value < 1f }.forEach { place ->
                val t = place.exit.value
                val gone = exitPose(set.exit, t, place.spot.x)
                val hop = hopPose(place.hop.value, 0.22f)
                val shrink = if (set.exit == Exit.TWINKLE) 1f - t * t else 1f
                drawCounted(image, at(place), box * place.pop.value * shrink, Pose(gone.lift + hop.lift, hop.squash, place.turn + place.wiggle.value * 14f + gone.tilt, gone.slide))
            }
            drawFloaters(floaters, box * 0.4f)
        }
        val shown = if (goalShown) round.goal else if (goingDown) round.goal - done else done
        NumberBadge(
            shown,
            ink = if (goalShown) goalInk else Palette.ink,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).graphicsLayer { scaleX = numberPop.value; scaleY = numberPop.value },
        )
    }
}

private fun DrawScope.drawEmptySpot(image: ImageBitmap, center: Offset, box: Float, turn: Float, alpha: Float) {
    if (box <= 1f) return
    rotate(turn, center) {
        drawHole(image, center, box * 1.1f, hint, 0.62f * alpha)
        drawStanding(image, center + Offset(0f, spriteSize(image, box).height / 2), box, light = faded, shadow = 0f, alpha = EMPTY_ALPHA * alpha, pivotAtMiddle = true)
    }
}

private fun DrawScope.drawCounted(image: ImageBitmap, center: Offset, box: Float, pose: Pose) {
    if (box <= 1f) return
    val size = spriteSize(image, box)
    val raised = pose.lift.coerceIn(0f, 1f)
    val shadowAt = Offset(center.x + pose.slide * box + box * 0.03f, center.y + size.height * (0.1f - pose.lift.coerceAtMost(0f)))
    if (raised < 1f) drawSoftShadow(shadowAt, size.width * 1.16f, size.height * 1.12f, 0.36f * (1f - raised))
    drawStanding(image, center + Offset(0f, size.height / 2), box, pose, shadow = 0f, pivotAtMiddle = true)
}

@Composable
private fun NumberBadge(n: Int, ink: Color, modifier: Modifier) {
    Box(modifier.size(124.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawSoftShadow(center + Offset(0f, size.height * 0.05f), size.width * 1.08f, size.height * 1.08f, 0.4f)
            drawFeltCircle(Color(0xFFFFF6E6), size.minDimension * 0.47f, center, 0.5f)
            drawCircle(
                Palette.inkSoft.copy(alpha = 0.4f),
                size.minDimension * 0.42f,
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())), cap = StrokeCap.Round),
            )
        }
        if (n > 0) BasicText(n.toString(), style = rounded(if (n < 10) 84.sp else 68.sp, ink))
    }
}

@Composable
fun CountBoard() {
    val prefs = LocalToys.current.prefs
    val climber = rememberClimber(Climb.COUNT)
    var turn by remember { mutableIntStateOf(prefs.nextTurn(Climb.COUNT.key)) }
    var round by remember { mutableStateOf(countRound(climber.level, null, Random)) }

    AnimatedContent(
        turn to round,
        transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) using SizeTransform(clip = false) },
        modifier = Modifier.underTheBar(),
        label = "count place",
    ) { (shownTurn, shownRound) ->
        CountScene(countSets[shownTurn % countSets.size], countSets[(shownTurn + 1) % countSets.size].place, shownRound) { outcome ->
            climber.finish(outcome)
            round = countRound(climber.level, shownRound.goal, Random)
            turn = prefs.nextTurn(Climb.COUNT.key)
        }
    }
}
