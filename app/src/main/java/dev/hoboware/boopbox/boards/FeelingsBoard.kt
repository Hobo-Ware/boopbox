package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
}

private val inkBrown = Color(0xFF3E2A22)

internal const val FEELING_LEVELS = 3

internal class FeelTask(val level: Int, val target: Feeling)

internal fun feelTarget(level: Int, previous: Feeling?, shown: Feeling, rng: Random): Feeling =
    Feeling.entries.filter { it != previous && (!feelShowsFace(level) || it != shown) }.random(rng)

internal fun feelGlows(level: Int) = level == 1

internal fun feelShowsFace(level: Int) = level >= 3

fun DrawScope.drawFeelingFace(feeling: Feeling, center: Offset, d: Float, t: Float) =
    drawFace(feeling.face, center, d)

fun DrawScope.drawFace(f: Face, c: Offset, d: Float) {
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
                Offset(m.x - w * 0.45f, bottom - d * 0.02f),
                Size(w * 0.9f, d * 0.09f * f.tongue),
            )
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

@Composable
fun FeelingsBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var from by remember { mutableStateOf(Feeling.HAPPY.face) }
    var to by remember { mutableStateOf(Feeling.HAPPY) }
    val morph = remember { Animatable(1f) }
    val bounce = remember { Animatable(0f) }
    val wiggles = remember { Feeling.entries.map { Animatable(0f) } }
    var task by remember { mutableStateOf<FeelTask?>(null) }

    fun morphTo(feeling: Feeling) {
        from = from.lerp(to.face, morph.value)
        to = feeling
        scope.launch { morph.snapTo(0f); morph.animateTo(1f, tween(420)) }
    }

    val challenges = rememberChallenges("feelings", FEELING_LEVELS) { level ->
        val target = feelTarget(level, task?.target, to, Random)
        task = FeelTask(level, target)
        if (feelShowsFace(level)) {
            morphTo(target)
            toys.sayLine("tune_your_turn")
        } else {
            toys.sayLine("find_feel_${target.id}")
        }
    }
    val question = if (challenges.asking) task else null
    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Box(
            Modifier.fillMaxWidth().weight(1.25f).onEachDown {
                scope.hop(bounce)
                val asked = if (challenges.asking) task else null
                if (asked == null || !feelShowsFace(asked.level)) toys.sounds.say("word_${to.id}")
                toys.buzz.play(to.feel)
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val base = Art["facebase"] ?: return@Canvas
                val d = size.minDimension * 0.86f
                val c = Offset(center.x, center.y)
                drawSprite(base, c, d, lift = bounce.value * 0.5f)
                val lifted = Offset(c.x, c.y - bounce.value * 0.5f * d * 0.25f)
                drawFace(from.lerp(to.face, morph.value), lifted, d * 0.82f)
            }
        }
        Feeling.entries.chunked(3).forEachIndexed { row, three ->
            Row(Modifier.fillMaxWidth().weight(0.5f), horizontalArrangement = Arrangement.SpaceEvenly) {
                three.forEachIndexed { col, feeling ->
                    val i = row * 3 + col
                    Box(
                        Modifier.weight(1f).fillMaxSize().onEachDown {
                            val asked = if (challenges.asking) task else null
                            if (asked == null || !feelShowsFace(asked.level)) morphTo(feeling)
                            scope.hop(bounce)
                            scope.wiggle(wiggles[i])
                            toys.sounds.say("feel_${feeling.id}", interrupt = true)
                            toys.buzz.play(feeling.feel)
                            if (asked != null) {
                                if (feeling == asked.target) {
                                    challenges.right()
                                } else {
                                    challenges.wrong()
                                    Prompt.later(scope, 1100) {
                                        toys.sayLine(if (feelShowsFace(asked.level)) "tune_your_turn" else "find_feel_${asked.target.id}")
                                    }
                                }
                            }
                        },
                    ) {
                        if (question != null && feelGlows(question.level) && question.target == feeling) FeelingGlow()
                        Canvas(Modifier.fillMaxSize()) {
                            val base = Art["facebase"] ?: return@Canvas
                            val d = size.minDimension * 0.88f
                            rotate(wiggles[i].value * 10f, center) {
                                drawSprite(base, center, d, shadow = true)
                                drawFace(feeling.face, center, d * 0.82f)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeelingGlow() {
    val pulse by rememberInfiniteTransition(label = "feelGlow").animateFloat(
        0.3f, 0.85f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "feelGlow",
    )
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(Color(0xFFFFE07A).copy(alpha = pulse), size.minDimension * 0.52f, center)
    }
}
