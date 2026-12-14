package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal class FacePuzzle(val target: Feeling, val eyes: List<Feeling>, val mouths: List<Feeling>)

private const val PART_CHOICES = 3
private val alikeMouths = setOf(Feeling.SAD, Feeling.GRUMPY)

internal fun facePuzzle(previous: Feeling?, rng: Random): FacePuzzle {
    val target = firstFeelings.filter { it != previous }.random(rng)
    val others = firstFeelings.filter { it != target }.shuffled(rng)
    val otherMouths = others.filter { target !in alikeMouths || it !in alikeMouths }
    val mouths = otherMouths.filterNot { it == Feeling.GRUMPY && Feeling.SAD in otherMouths }
    return FacePuzzle(
        target = target,
        eyes = (others.take(PART_CHOICES - 1) + target).shuffled(rng),
        mouths = (mouths.take(PART_CHOICES - 1) + target).shuffled(rng),
    )
}

private val plate = Color(0xFFFFF6E8)
private val chosenPlate = Color(0xFFFFE07A)

@Composable
internal fun FaceBuilder(onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var puzzle by remember { mutableStateOf(facePuzzle(null, Random)) }
    var eyes by remember { mutableStateOf<Feeling?>(null) }
    var mouth by remember { mutableStateOf<Feeling?>(null) }
    var misses by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    val bounce = remember { Animatable(0f) }
    val sample = remember { Animatable(0f) }

    fun check() {
        val (e, m) = (eyes ?: return) to (mouth ?: return)
        if (e != puzzle.target || m != puzzle.target) {
            misses++
            scope.wiggle(sample)
            return
        }
        solved = true
        toys.sounds.play("chime", volume = 0.6f)
        toys.sounds.say("feel_${puzzle.target.id}", afterMs = 350)
        scope.launch {
            repeat(3) { scope.hop(bounce); delay(300) }
            toys.cheer(afterMs = 600)
            delay(2600)
            val missed = misses
            puzzle = facePuzzle(puzzle.target, Random)
            eyes = null
            mouth = null
            misses = 0
            solved = false
            onDone(feelOutcome(missed))
        }
    }

    fun pick(part: Feeling, isEyes: Boolean) {
        toys.sounds.play("fit", volume = 0.6f)
        toys.buzz.play(Feel.TAP)
        scope.launch { bounce.snapTo(0.3f); bounce.animateTo(0f, Bouncy) }
        if (solved) return
        if (isEyes) eyes = part else mouth = part
        check()
    }

    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.fillMaxWidth().weight(1.5f).onEachDown {
                scope.hop(bounce)
                toys.sounds.say("word_${puzzle.target.id}")
                toys.buzz.play(Feel.SOFT)
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val base = Art["facebase"] ?: return@Canvas
                val d = size.minDimension * 0.82f
                val at = Offset(center.x, size.height * 0.55f)
                drawSprite(base, at, d, lift = bounce.value * 0.5f)
                val lifted = Offset(at.x, at.y - bounce.value * 0.5f * d * 0.25f)
                eyes?.let { drawEyes(it.face, lifted, d * 0.82f) }
                mouth?.let { drawMouth(it.face, lifted, d * 0.82f) }
            }
            Canvas(Modifier.size(112.dp).align(Alignment.TopEnd)) {
                val base = Art["facebase"] ?: return@Canvas
                drawFeltRoundRect(plate, Offset.Zero, size, 24.dp.toPx())
                rotate(sample.value * 10f) {
                    drawSprite(base, center, size.minDimension * 0.84f, shadow = false)
                    drawFace(puzzle.target.face, center, size.minDimension * 0.69f)
                }
            }
        }
        PartRow(puzzle.eyes, eyes, Modifier.weight(0.55f), isEyes = true) { pick(it, isEyes = true) }
        PartRow(puzzle.mouths, mouth, Modifier.weight(0.55f), isEyes = false) { pick(it, isEyes = false) }
    }
}

@Composable
private fun PartRow(parts: List<Feeling>, chosen: Feeling?, modifier: Modifier, isEyes: Boolean, onPick: (Feeling) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        parts.forEach { part ->
            Canvas(Modifier.weight(1f).fillMaxSize().onEachDown(part) { onPick(part) }) {
                drawFeltRoundRect(if (part == chosen) chosenPlate else plate, Offset.Zero, size, 24.dp.toPx())
                val d = size.minDimension * if (isEyes) 1.7f else 1.4f
                if (isEyes) drawEyes(part.face, Offset(center.x, center.y + d * 0.09f), d) else drawMouth(part.face, Offset(center.x, center.y - d * 0.15f), d)
            }
        }
    }
}
