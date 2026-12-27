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
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.ui.Scene
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch
import kotlin.random.Random

data class Face(
    val smile: Float,
    val open: Float,
    val eyes: Float,
    val brows: Float,
    val browLift: Float,
    val tongue: Float,
    val wink: Float,
    val tear: Float,
) {
    fun lerp(to: Face, t: Float) = Face(
        smile + (to.smile - smile) * t,
        open + (to.open - open) * t,
        eyes + (to.eyes - eyes) * t,
        brows + (to.brows - brows) * t,
        browLift + (to.browLift - browLift) * t,
        tongue + (to.tongue - tongue) * t,
        wink + (to.wink - wink) * t,
        tear + (to.tear - tear) * t,
    )
}

enum class Feeling(val id: String, val face: Face, val feel: Feel) {
    HAPPY("happy", Face(1f, 0.35f, 1f, 0f, 0f, 0f, 0f, 0f), Feel.HAPPY),
    SAD("sad", Face(-0.8f, 0f, 0.85f, -1f, 0.2f, 0f, 0f, 1f), Feel.SAD),
    GRUMPY("grumpy", Face(-0.55f, 0f, 0.75f, 1f, 0f, 0f, 0f, 0f), Feel.GRUMPY),
    SURPRISED("surprised", Face(0f, 1f, 1.3f, 0f, 1f, 0f, 0f, 0f), Feel.SURPRISED),
    SLEEPY("sleepy", Face(0.15f, 0.12f, 0f, 0f, 0f, 0f, 0f, 0f), Feel.SLEEPY),
    SILLY("silly", Face(0.9f, 0.5f, 1f, 0f, 0.3f, 1f, 1f, 0f), Feel.SILLY),
    CALM("calm", Face(0.5f, 0f, 0.8f, 0f, 0f, 0f, 0f, 0f), Feel.SLEEPY),
    EXCITED("excited", Face(1f, 1f, 1.3f, 0f, 1f, 0f, 0f, 0f), Feel.HAPPY),
    WORRIED("worried", Face(-0.4f, 0f, 1.15f, -1f, 0.7f, 0f, 0f, 0f), Feel.SAD),
}

internal val firstFeelings = Feeling.entries.take(6)

private val inkBrown = Color(0xFF3E2A22)

internal enum class FeelGame { TOUCH, MOVING, COPY, BUILD }

internal fun feelGame(level: Int) = when (level) {
    1, 4 -> FeelGame.TOUCH
    2 -> FeelGame.MOVING
    3 -> FeelGame.COPY
    else -> FeelGame.BUILD
}

internal fun facesFor(level: Int) = if (level == 4) Feeling.entries.toList() else firstFeelings

private val copyOrder = listOf(Feeling.HAPPY, Feeling.SAD, Feeling.SURPRISED, Feeling.SLEEPY, Feeling.SILLY, Feeling.GRUMPY)

internal fun copyChoices(roundsPlayed: Int) = copyOrder.take((2 + roundsPlayed / 2).coerceAtMost(copyOrder.size))

internal fun copyTarget(choices: List<Feeling>, previous: Feeling?, rng: Random) = choices.filter { it != previous }.random(rng)

internal fun feelOutcome(misses: Int) = when (misses) {
    0, 1 -> Outcome.GOOD
    2, 3 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private const val NEXT_FACE_MS = 1_900L

fun DrawScope.drawFeelingFace(feeling: Feeling, center: Offset, d: Float, t: Float) =
    drawFace(feeling.face, center, d)

fun DrawScope.drawFace(f: Face, c: Offset, d: Float) {
    drawEyes(f, c, d)
    drawMouth(f, c, d)
}

internal fun DrawScope.drawEyes(f: Face, c: Offset, d: Float) {
    val stroke = d * 0.036f
    listOf(-1f, 1f).forEach { side ->
        val e = Offset(c.x + side * d * 0.17f, c.y - d * 0.07f)
        val r = d * 0.048f * (0.8f + 0.2f * f.eyes.coerceAtMost(1.3f))
        val openness = if (side > 0) f.eyes * (1f - f.wink) else f.eyes
        if (openness < 0.3f) {
            val arc = Path().apply {
                moveTo(e.x - r * 1.3f, e.y)
                quadraticTo(e.x, e.y + r * 1.3f, e.x + r * 1.3f, e.y)
            }
            drawPath(arc, inkBrown, style = Stroke(stroke, cap = StrokeCap.Round))
        } else {
            drawOval(inkBrown, Offset(e.x - r, e.y - r * openness), Size(r * 2, r * 2 * openness))
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.3f, Offset(e.x - r * 0.35f, e.y - r * 0.4f * openness))
        }
        if (kotlin.math.abs(f.brows) > 0.05f || f.browLift > 0.05f) {
            val y = e.y - d * (0.1f + 0.05f * f.browLift)
            val tilt = f.brows * d * 0.035f
            val inner = Offset(e.x - side * d * 0.06f, y + tilt)
            val outer = Offset(e.x + side * d * 0.06f, y - tilt)
            val alpha = (kotlin.math.abs(f.brows) + f.browLift).coerceAtMost(1f)
            drawLine(inkBrown.copy(alpha = alpha), inner, outer, stroke, StrokeCap.Round)
        }
    }
    if (f.tear > 0.05f) {
        val tc = Offset(c.x + d * 0.2f, c.y + d * 0.02f)
        val drop = Path().apply {
            moveTo(tc.x, tc.y - d * 0.04f)
            quadraticTo(tc.x + d * 0.03f, tc.y + d * 0.01f, tc.x, tc.y + d * 0.02f)
            quadraticTo(tc.x - d * 0.03f, tc.y + d * 0.01f, tc.x, tc.y - d * 0.04f)
        }
        drawPath(drop, Color(0xFF7FB6E6).copy(alpha = f.tear * 0.9f))
    }
}

internal fun DrawScope.drawMouth(f: Face, c: Offset, d: Float) {
    val stroke = d * 0.036f
    if (f.smile > 0f) {
        listOf(-1f, 1f).forEach { side ->
            drawOval(
                Color(0xFFF08A8A).copy(alpha = 0.38f * f.smile),
                Offset(c.x + side * d * 0.27f - d * 0.06f, c.y + d * 0.05f),
                Size(d * 0.12f, d * 0.07f),
            )
        }
    }
    val m = Offset(c.x, c.y + d * 0.15f)
    val w = d * 0.13f * (1f - 0.45f * f.open * (1f - kotlin.math.abs(f.smile)))
    if (f.open < 0.18f) {
        val mouth = Path().apply {
            moveTo(m.x - w, m.y - f.smile * d * 0.02f)
            quadraticTo(m.x, m.y + f.smile * d * 0.1f, m.x + w, m.y - f.smile * d * 0.02f)
        }
        drawPath(mouth, inkBrown, style = Stroke(stroke, cap = StrokeCap.Round))
    } else {
        val top = m.y - f.smile * d * 0.015f - f.open * d * 0.045f * (1f - f.smile.coerceAtLeast(0f))
        val bottom = m.y + f.smile.coerceAtLeast(0f) * d * 0.1f + f.open * d * 0.11f
        val mouth = Path().apply {
            moveTo(m.x - w, m.y - f.smile * d * 0.02f)
            quadraticTo(m.x, top - f.open * d * 0.03f, m.x + w, m.y - f.smile * d * 0.02f)
            quadraticTo(m.x, bottom + d * 0.03f, m.x - w, m.y - f.smile * d * 0.02f)
            close()
        }
        drawPath(mouth, Color(0xFF6B2C25))
        if (f.tongue > 0f) {
            drawOval(
                Color(0xFFF08080).copy(alpha = f.tongue),
                Offset(m.x - w * 0.45f, (m.y + bottom) / 2f - d * 0.015f),
                Size(w * 0.9f, d * 0.09f * f.tongue),
            )
        }
    }
}

@Composable
fun FeelingsBoard() {
    val climber = rememberClimber(Climb.FEELINGS)
    var level by remember { mutableIntStateOf(climber.level) }
    var played by remember { mutableIntStateOf(0) }

    fun next(outcome: Outcome) {
        climber.finish(outcome)
        if (climber.level != level) {
            level = climber.level
            played++
        }
    }
    Scene("peek_forest") {
        key(played) {
            when (feelGame(level)) {
                FeelGame.TOUCH, FeelGame.MOVING, FeelGame.COPY -> FaceGrid(feelGame(level), facesFor(level), ::next)
                FeelGame.BUILD -> FaceBuilder(::next)
            }
        }
    }
}

@Composable
private fun FaceGrid(game: FeelGame, faces: List<Feeling>, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var from by remember { mutableStateOf(Feeling.HAPPY.face) }
    var to by remember { mutableStateOf(Feeling.HAPPY) }
    val morph = remember { Animatable(1f) }
    val bounce = remember { Animatable(0f) }
    val wiggles = remember { faces.map { Animatable(0f) } }
    val glide = remember { faces.map { Animatable(Offset.Zero, Offset.VectorConverter) } }
    var order by remember { mutableStateOf(faces.indices.toList()) }
    var cell by remember { mutableStateOf(IntSize.Zero) }
    val touched = remember { mutableStateListOf<Int>() }
    var copied by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var resting by remember { mutableStateOf(false) }
    val copying = game == FeelGame.COPY
    val choices = if (copying) copyChoices(copied) else faces

    fun morphTo(feeling: Feeling) {
        from = from.lerp(to.face, morph.value)
        to = feeling
        scope.launch { morph.snapTo(0f); morph.animateTo(1f, tween(420)) }
    }

    LaunchedEffect(Unit) { if (copying) morphTo(copyTarget(choices, to, Random)) }

    fun tradePlaces(justTouched: Int) {
        val (first, second) = order.indices.filter { order[it] != justTouched }.shuffled().take(2)
        val step = Offset(((second % FACE_COLUMNS) - (first % FACE_COLUMNS)) * cell.width.toFloat(), ((second / FACE_COLUMNS) - (first / FACE_COLUMNS)) * cell.height.toFloat())
        val (a, b) = order[first] to order[second]
        order = swappedPair(order, first, second)
        toys.sounds.play("whoosh", volume = 0.4f)
        scope.launch { glide[a].snapTo(-step); glide[a].animateTo(Offset.Zero, tween(700)) }
        scope.launch { glide[b].snapTo(step); glide[b].animateTo(Offset.Zero, tween(700)) }
    }

    fun judgeCopy(feeling: Feeling) {
        if (resting) return
        if (feeling != to) {
            misses++
            return
        }
        resting = true
        toys.sounds.play("chime", volume = 0.6f)
        scope.launch {
            delay(700)
            repeat(3) { scope.hop(bounce); delay(260) }
            delay(NEXT_FACE_MS)
            val missed = misses
            misses = 0
            copied++
            resting = false
            morphTo(copyTarget(copyChoices(copied), to, Random))
            onDone(feelOutcome(missed))
        }
    }

    fun touch(i: Int) {
        val feeling = faces[i]
        scope.wiggle(wiggles[i])
        toys.sounds.say("feel_${feeling.id}", interrupt = true)
        toys.buzz.play(feeling.feel)
        if (copying) {
            judgeCopy(feeling)
            return
        }
        morphTo(feeling)
        scope.hop(bounce)
        if (game == FeelGame.MOVING) scope.launch { delay(700); tradePlaces(i) }
        if (i !in touched) touched.add(i)
        if (touched.size < faces.size) return
        touched.clear()
        scope.launch { delay(NEXT_FACE_MS); onDone(Outcome.GOOD) }
    }

    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Box(
            Modifier.fillMaxWidth().weight(if (faces.size > 6) 1f else 1.25f).onEachDown {
                scope.hop(bounce)
                toys.sounds.say("word_${to.id}")
                toys.buzz.play(to.feel)
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val base = Art["facebase"] ?: return@Canvas
                val d = size.minDimension * 0.86f
                drawSprite(base, center, d, lift = bounce.value * 0.5f)
                val lifted = Offset(center.x, center.y - bounce.value * 0.5f * d * 0.25f)
                drawFace(from.lerp(to.face, morph.value), lifted, d * 0.82f)
            }
        }
        val places = if (copying) choices.map { faces.indexOf(it) } else order
        places.chunked(if (places.size <= 4) 2 else FACE_COLUMNS).forEach { line ->
            Row(Modifier.fillMaxWidth().weight(0.5f), horizontalArrangement = Arrangement.SpaceEvenly) {
                line.forEach { i ->
                    Box(Modifier.weight(1f).fillMaxSize().onSizeChanged { cell = it }.onEachDown(i) { touch(i) }) {
                        Canvas(Modifier.fillMaxSize()) {
                            val base = Art["facebase"] ?: return@Canvas
                            val d = size.minDimension * 0.88f * (1f + wiggles[i].value * 0.14f)
                            val at = center + glide[i].value
                            rotate(wiggles[i].value * 10f, at) {
                                drawSprite(base, at, d, shadow = true)
                                drawFace(faces[i].face, at, d * 0.82f)
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val FACE_COLUMNS = 3
