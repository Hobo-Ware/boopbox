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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import dev.hoboware.boopbox.ui.drawHole
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.Scene
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.wobbleOffset
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle

private val farm = listOf("cow", "sheep", "pig", "duck", "horse", "dog")
private val visitors = listOf("cat", "chick", "frog")
private val wild = listOf("lion", "bee", "owl")

internal enum class AnimalGame { TOUCH, SWAP, SHADOWS, MUMS }

internal class AnimalRound(val game: AnimalGame, val animals: List<String>, val outlined: Boolean = false)

internal fun animalRound(level: Int, rng: Random) = when (level) {
    1 -> AnimalRound(AnimalGame.TOUCH, farm)
    2 -> AnimalRound(AnimalGame.TOUCH, farm + visitors)
    3 -> AnimalRound(AnimalGame.TOUCH, farm + visitors + wild)
    4 -> AnimalRound(AnimalGame.SWAP, farm)
    5 -> AnimalRound(AnimalGame.SHADOWS, (farm + visitors + wild).shuffled(rng).take(farm.size))
    6 -> AnimalRound(AnimalGame.MUMS, families.keys.shuffled(rng).take(3))
    else -> AnimalRound(AnimalGame.MUMS, families.keys.shuffled(rng).take(4), outlined = true)
}

internal fun swappedPair(order: List<Int>, first: Int, second: Int) = order.toMutableList().apply {
    this[first] = order[second]
    this[second] = order[first]
}.toList()

internal const val TOUCHES_PER_SWAP = 4
private const val NEXT_ANIMALS_MS = 1_800L
private const val HOP_MS = 620
private val shadowInk = Color(0xFF4A5A48)

@Composable
fun AnimalsBoard() {
    val climber = rememberClimber(Climb.ANIMALS)
    var played by remember { mutableIntStateOf(0) }
    var round by remember { mutableStateOf(animalRound(climber.level, Random)) }

    fun next(outcome: Outcome) {
        val before = climber.level
        climber.finish(outcome)
        val sameAnimals = climber.level == before && round.game in setOf(AnimalGame.TOUCH, AnimalGame.SWAP)
        if (!sameAnimals) {
            round = animalRound(climber.level, Random)
            played++
        }
    }
    val inForest = round.game == AnimalGame.SHADOWS
    Scene(if (inForest) "peek_forest" else "peek_farm", cutTop = if (inForest) 0f else FARM_SKY) {
        key(played) {
            when (round.game) {
                AnimalGame.TOUCH, AnimalGame.SWAP, AnimalGame.SHADOWS -> AnimalGrid(round, ::next)
                AnimalGame.MUMS -> MumsAndBabies(round, ::next)
            }
        }
    }
}

@Composable
private fun AnimalGrid(round: AnimalRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val animals = round.animals
    val hops = remember { animals.map { Animatable(0f) } }
    val wiggles = remember { animals.map { Animatable(0f) } }
    val glide = remember { animals.map { Animatable(Offset.Zero, Offset.VectorConverter) } }
    val floaters = remember { animals.indices.toList() }.map { rememberFloaters() }
    val touched = remember { mutableStateListOf<Int>() }
    var order by remember { mutableStateOf(animals.indices.toList()) }
    var touches by remember { mutableIntStateOf(0) }
    var resting by remember { mutableStateOf(false) }
    var cell by remember { mutableStateOf(IntSize.Zero) }
    val columns = if (animals.size > farm.size) 3 else 2

    fun swapTwo(justTouched: Int) {
        val (first, second) = order.indices.filter { order[it] != justTouched }.shuffled().take(2)
        val step = Offset(((second % columns) - (first % columns)) * cell.width.toFloat(), ((second / columns) - (first / columns)) * cell.height.toFloat())
        val (a, b) = order[first] to order[second]
        order = swappedPair(order, first, second)
        toys.sounds.play("whoosh", volume = 0.4f)
        scope.launch { glide[a].snapTo(-step); glide[a].animateTo(Offset.Zero, tween(700)) }
        scope.launch { glide[b].snapTo(step); glide[b].animateTo(Offset.Zero, tween(700)) }
    }

    fun touch(i: Int) {
        val animal = animals[i]
        floaters[i].burst(Offset(cell.width / 2f, cell.height * 0.14f), Color(0xFFE88AA0), FloaterKind.HEART)
        scope.launch {
            hops[i].snapTo(0f)
            hops[i].animateTo(1f, tween(HOP_MS, easing = LinearEasing))
        }
        scope.wiggle(wiggles[i])
        toys.sounds.call("call_$animal")
        toys.sounds.say("animal_$animal", afterMs = toys.sounds.lengthOf("call_$animal") + 180)
        toys.buzz.play(Feel.animal(animal))
        touches++
        if (round.game == AnimalGame.SWAP && touches % TOUCHES_PER_SWAP == 0) scope.launch { delay(500); swapTwo(i) }
        if (resting) return
        if (i !in touched) touched.add(i)
        if (touched.size < animals.size) return
        resting = true
        scope.launch {
            delay(NEXT_ANIMALS_MS)
            touched.clear()
            resting = false
            onDone(Outcome.GOOD)
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        order.chunked(columns).forEach { line ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                line.forEach { i ->
                    Box(Modifier.weight(1f).fillMaxSize().onSizeChanged { cell = it }.onEachDown(i) { touch(i) }) {
                        Canvas(Modifier.fillMaxSize()) {
                            val image = Art[animals[i]] ?: return@Canvas
                            val at = center + glide[i].value
                            if (round.game == AnimalGame.SHADOWS && i !in touched) {
                                drawHole(image, at, size.minDimension * 0.92f, shadowInk, 0.85f)
                                return@Canvas
                            }
                            val box = size.minDimension * 0.96f
                            val hop = hopPose(hops[i].value, 0.3f)
                            drawStanding(image, at + Offset(0f, spriteSize(image, box).height / 2), box, Pose(lift = hop.lift, squash = hop.squash, tilt = wobbleOffset(wiggles[i].value, 7f, 16f)))
                            drawFloaters(floaters[i], size.minDimension * 0.34f)
                        }
                    }
                }
            }
        }
    }
}
