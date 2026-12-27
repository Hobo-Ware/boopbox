package dev.hoboware.boopbox.boards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.BAR_SPACE
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawBackdrop
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.underTheBar
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val COVER_WIDTH = 0.43f
private const val ANIMAL_BOX = 0.33f
private const val LEAP_MS = 760
private const val HOP_MS = 620
private const val REACH = 0.24f
private const val ALL_FOUND_MS = 1_500L
private const val WAVE_GAP_MS = 130L
private const val GLIMPSE = 0.42f
private const val SUNK = 0.24f

private class Spot(val foot: Offset, val cover: Cover, val animal: String?, roundSize: Float) {
    val size = nearness(foot.y) * roundSize
    val tilt = hidingTilt(Random)
    val arrive = Animatable(0f)
    val shake = Animatable(0f)
    val leap = Animatable(0f)
    val hop = Animatable(1f)
    val glimpse = Animatable(0f)
    var found by mutableStateOf(false)
}

internal fun peekOutcome(round: PeekRound, misses: Int) = when {
    round.hiding == round.spots || misses <= 2 -> Outcome.GOOD
    misses <= 4 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

@Composable
fun PeekabooBoard() {
    val prefs = LocalToys.current.prefs
    val climber = rememberClimber(Climb.PEEKABOO)
    var played by remember { mutableIntStateOf(prefs.nextTurn(Climb.PEEKABOO.key)) }
    var level by remember { mutableIntStateOf(climber.level) }
    AnimatedContent(
        played to level,
        transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) using SizeTransform(clip = false) },
        modifier = Modifier.underTheBar(),
        label = "peekaboo place",
    ) { (turn, shownLevel) ->
        PeekScene(peekPlaces[turn % peekPlaces.size], peekPlaces[(turn + 1) % peekPlaces.size].id, peekRound(shownLevel)) { outcome ->
            climber.finish(outcome)
            level = climber.level
            played = prefs.nextTurn(Climb.PEEKABOO.key)
        }
    }
}

@Composable
private fun PeekScene(here: PeekPlace, nextPlace: String, round: PeekRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val context = LocalContext.current
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val place = rememberPlace(here.id, look.id)
    var area by remember { mutableStateOf(IntSize.Zero) }
    var misses by remember { mutableIntStateOf(0) }
    var over by remember { mutableStateOf(false) }
    val spots = remember { peekSpots(round.spots).zip(hideAnimals(here, round, Random)) { foot, (cover, animal) -> Spot(foot, cover, animal, round.size) } }

    LaunchedEffect(nextPlace, look) { Places.load(context, nextPlace, look.id) }
    LaunchedEffect(place != null) {
        if (place == null) return@LaunchedEffect
        spots.forEachIndexed { i, spot ->
            launch {
                delay(420L + i * 80L)
                spot.arrive.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 240f))
            }
        }
    }

    fun footOf(spot: Spot) = Offset(spot.foot.x * area.width, spot.foot.y * area.height)
    fun middleOf(spot: Spot) = footOf(spot) - Offset(0f, area.width * COVER_WIDTH * 0.42f)

    fun hop(spot: Spot, afterMs: Long = 0L) = scope.launch {
        delay(afterMs)
        spot.hop.snapTo(0f)
        spot.hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
    }

    fun finish() {
        over = true
        scope.launch {
            delay(ALL_FOUND_MS)
            toys.sounds.play("chime", volume = 0.5f)
            toys.buzz.play(Feel.HAPPY)
            val friends = spots.filter { it.found }
            repeat(2) {
                friends.forEachIndexed { i, spot -> hop(spot, i * WAVE_GAP_MS) }
                friends.forEach { floaters.burst(middleOf(it), Color(0xFFE88AA0), FloaterKind.HEART, count = 1) }
                delay(HOP_MS + friends.size * WAVE_GAP_MS + 250L)
            }
            friends.forEachIndexed { i, spot -> launch { delay(i * 60L); spot.leap.animateTo(0f, tween(LEAP_MS - 200, easing = LinearEasing)) } }
            toys.sounds.play("whoosh", rate = 0.9f, volume = 0.5f)
            delay(LEAP_MS + friends.size * 60L)
            onDone(peekOutcome(round, misses))
        }
    }

    fun glimpse() {
        spots.filter { it.animal != null && !it.found }.forEach { spot ->
            scope.launch {
                spot.glimpse.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 420f))
                delay(450)
                spot.glimpse.animateTo(0f, tween(260))
            }
        }
    }

    fun find(spot: Spot, animal: String) {
        spot.found = true
        scope.wiggle(spot.shake)
        scope.launch { spot.leap.animateTo(1f, tween(LEAP_MS, easing = LinearEasing)) }
        toys.sounds.play("whoosh", volume = 0.5f)
        if (toys.sounds.has("call_$animal")) toys.sounds.call("call_$animal", volume = 0.8f)
        toys.sounds.say("peekaboo", afterMs = toys.sounds.lengthOf("call_$animal") + 120)
        toys.buzz.play(Feel.animal(animal))
        scope.launch {
            delay(LEAP_MS * 7L / 10)
            floaters.burst(middleOf(spot), Color(0xFFE88AA0), FloaterKind.HEART)
        }
        if (spots.none { it.animal != null && !it.found }) finish()
    }

    fun touched(at: Offset) {
        val spot = spots.minBy { (middleOf(it) - at).getDistance() }
        val animal = spot.animal
        when {
            (middleOf(spot) - at).getDistance() > area.width * REACH -> {
                floaters.burst(at, Color(0xFFF2C14B), FloaterKind.STAR, count = 1)
                toys.buzz.play(Feel.SOFT)
                if (!over) glimpse()
            }
            animal != null && !spot.found -> find(spot, animal)
            animal != null && over -> toys.buzz.play(Feel.TAP)
            animal != null -> {
                hop(spot)
                toys.sayName(animal)
                toys.buzz.play(Feel.animal(animal))
            }
            else -> {
                misses++
                scope.wiggle(spot.shake)
                toys.sounds.play("swish", volume = 0.5f)
                toys.buzz.play(Feel.SOFT)
                if (!over) glimpse()
            }
        }
    }

    Canvas(Modifier.fillMaxSize().padding(bottom = BAR_SPACE).onSizeChanged { area = it }.onEachDown { touched(it) }) {
        val backdrop = place ?: return@Canvas
        drawBackdrop(backdrop)
        spots.sortedBy { it.foot.y }.forEach { spot ->
            drawHidden(spot, round.showing)
            drawCover(spot)
            if (spot.leap.value >= OVER_THE_TOP) drawLeaping(spot)
        }
        drawFloaters(floaters, size.width * 0.09f)
    }
}

private const val OVER_THE_TOP = 0.42f

private fun DrawScope.boxOf(spot: Spot) = size.width * COVER_WIDTH * spot.size * spot.cover.size

private fun DrawScope.footOf(spot: Spot) = Offset(spot.foot.x * size.width, spot.foot.y * size.height)

private fun DrawScope.drawCover(spot: Spot) {
    val image = Art[spot.cover.picture] ?: return
    val arrive = spot.arrive.value
    if (arrive <= 0f) return
    val shake = spot.shake.value
    val pose = Pose(squash = shake * 0.09f * sin(shake * 14f), tilt = shake * 5f * sin(shake * 18f))
    drawStanding(image, footOf(spot), boxOf(spot) * arrive, pose, shadow = 0.5f * arrive.coerceIn(0f, 1f))
}

private fun DrawScope.coverTop(spot: Spot): Float {
    val image = Art[spot.cover.picture] ?: return footOf(spot).y
    return footOf(spot).y - spriteSize(image, boxOf(spot)).height
}

private fun DrawScope.drawHidden(spot: Spot, showing: Float) {
    val image = spot.animal?.let { Art[it] } ?: return
    if (spot.leap.value >= OVER_THE_TOP || spot.arrive.value < 0.6f) return
    val box = size.width * ANIMAL_BOX * spot.size
    val tall = spriteSize(image, box).height
    val rise = (spot.leap.value / OVER_THE_TOP).coerceIn(0f, 1f)
    val out = maxOf(showing * ((spot.arrive.value - 0.6f) / 0.4f), GLIMPSE * spot.glimpse.value)
    val sunk = if (showing == 0f) SUNK * (1f - out / GLIMPSE).coerceIn(0f, 1f) * (1f - rise) else 0f
    val lifted = sin(rise * PI.toFloat() / 2)
    val top = coverTop(spot)
    val coverTall = footOf(spot).y - top
    val foot = Offset(footOf(spot).x, top + tall * (1f - out + sunk) - lifted * tall * (LEAP_HEIGHT - out))
    clipRect(bottom = top + coverTall * spot.cover.solidDownTo) {
        drawStanding(image, foot, box, Pose(tilt = spot.tilt * (1f - rise)), shadow = 0f)
    }
}

private const val LEAP_HEIGHT = 1.12f

private fun DrawScope.drawLeaping(spot: Spot) {
    val image = spot.animal?.let { Art[it] } ?: return
    val box = size.width * ANIMAL_BOX * spot.size
    val tall = spriteSize(image, box).height
    val fall = ((spot.leap.value - OVER_THE_TOP) / (0.82f - OVER_THE_TOP)).coerceIn(0f, 1f)
    val rest = ((spot.leap.value - 0.82f) / 0.18f).coerceIn(0f, 1f)
    val apex = coverTop(spot) - tall * (LEAP_HEIGHT - 1f)
    val ground = footOf(spot).y + size.width * 0.035f
    val lift = (ground - apex) * (1f - fall * fall) / tall
    val landing = if (fall < 1f) -0.05f * (1f - fall) else 0.15f * (1f - rest) * sin(rest * 2.5f * PI.toFloat() + 0.9f)
    val hop = hopPose(spot.hop.value, 0.3f)
    drawStanding(image, Offset(footOf(spot).x, ground), box, Pose(lift = lift + hop.lift, squash = landing + hop.squash), shadow = 0.5f)
}
