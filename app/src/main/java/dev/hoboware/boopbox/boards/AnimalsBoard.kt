package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.FloaterKind
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import kotlin.random.Random
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle

private val farm = listOf("cow", "sheep", "pig", "duck", "horse", "dog")
private val visitors = listOf("cat", "chick", "frog")
private const val BIG_GRID_LEVEL = 4

internal fun animalsFor(level: Int) = if (level >= BIG_GRID_LEVEL) farm + visitors else farm

internal class AnimalTask(val animal: String, val glow: Boolean, val bySound: Boolean)

internal fun animalTask(level: Int, previous: String?, rng: Random) = AnimalTask(
    animalsFor(level).filter { it != previous }.random(rng),
    glow = level == 1,
    bySound = level >= 3,
)

@Composable
fun AnimalsBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val hops = remember { (farm + visitors).map { Animatable(0f) } }
    val wiggles = remember { (farm + visitors).map { Animatable(0f) } }
    var task by remember { mutableStateOf<AnimalTask?>(null) }
    val challenges = rememberChallenges("animals", top = 4) { level ->
        val next = animalTask(level, task?.animal, Random)
        task = next
        if (next.bySound) toys.sayLine("who_says", "call_${next.animal}") else toys.sayLine("where_is", "animal_${next.animal}")
    }
    val animals = animalsFor(challenges.level)
    val columns = if (animals.size > farm.size) 3 else 2
    val glowing = task?.takeIf { challenges.asking && it.glow }?.animal
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(glowing) {
        if (glowing == null) {
            pulse.snapTo(0f)
        } else {
            while (true) {
                pulse.animateTo(1f, tween(900))
                pulse.animateTo(0f, tween(900))
            }
        }
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        animals.chunked(columns).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                pair.forEachIndexed { col, animal ->
                    val i = row * columns + col
                    val floaters = rememberFloaters()
                    var cellSize by remember { mutableStateOf(IntSize.Zero) }
                    Box(
                        Modifier.weight(1f).fillMaxSize().onSizeChanged { cellSize = it }.onEachDown(animal) {
                            floaters.burst(Offset(cellSize.width / 2f, cellSize.height * 0.45f), Color(0xFFE88AA0), FloaterKind.HEART)
                            scope.hop(hops[i])
                            scope.wiggle(wiggles[i])
                            toys.sounds.call("call_$animal")
                            toys.sounds.say("animal_$animal", afterMs = toys.sounds.lengthOf("call_$animal") + 180)
                            toys.buzz.play(Feel.animal(animal))
                            val asked = task
                            if (challenges.asking && asked != null) {
                                if (animal == asked.animal) challenges.right() else challenges.wrong()
                            }
                        },
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val image = Art[animal] ?: return@Canvas
                            val h = hops[i].value
                            if (animal == glowing) {
                                val radius = (size.minDimension * (0.5f + 0.05f * pulse.value)).coerceAtLeast(1f)
                                drawCircle(
                                    Brush.radialGradient(listOf(Color(0xFFFFE07A).copy(alpha = 0.5f + 0.3f * pulse.value), Color.Transparent), center, radius),
                                    radius,
                                    center,
                                )
                            }
                            val squash = 1f + wiggles[i].value * 0.06f
                            scale(1f / squash, squash, Offset(center.x, size.height * 0.9f)) {
                                rotate(wiggles[i].value * 8f, center) {
                                    drawSprite(image, center, size.minDimension * 0.92f, lift = h * 0.9f)
                                }
                            }
                            drawFloaters(floaters, size.minDimension * 0.25f)
                        }
                    }
                }
            }
        }
    }
}
