package dev.hoboware.boopbox.boards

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawHole
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.keptInside
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val families = mapOf("cow" to "calf", "sheep" to "lamb", "horse" to "foal", "dog" to "puppy")

internal fun familyOutcome(families: Int, misses: Int) = when {
    misses <= 1 -> Outcome.GOOD
    misses <= families -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private class Mum(val animal: String, val at: Offset) {
    val wiggle = Animatable(0f)
    var found by mutableStateOf(false)
}

private class Baby(val mum: Mum, val picture: String, val home: Offset) {
    val at = Animatable(home, Offset.VectorConverter)
    val lift = Animatable(0f)
    val wiggle = Animatable(0f)
    var heldBy: PointerId? = null
    var grabOffset = Offset.Zero
    var moved = 0f
}

private const val MUM_SHARE = 0.42f
private const val BABY_SHARE = 0.27f
private const val BABY_VOICE = 1.45f
private val mumInk = Color(0xFF4A5A48)

@Composable
internal fun MumsAndBabies(round: AnimalRound, onDone: (Outcome) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    var area by remember { mutableStateOf(IntSize.Zero) }
    var misses by remember { mutableIntStateOf(0) }
    val mums = remember(area) {
        val lastAlone = round.animals.size % 2 == 1
        round.animals.mapIndexed { i, animal ->
            val x = if (lastAlone && i == round.animals.lastIndex) 0.5f else 0.27f + 0.46f * (i % 2)
            Mum(animal, Offset(area.width * x, area.height * (0.19f + 0.32f * (i / 2))))
        }
    }
    val babies = remember(mums) {
        mums.shuffled().mapIndexed { i, mum ->
            Baby(mum, families.getValue(mum.animal), Offset(area.width * (i + 0.5f) / mums.size, area.height * 0.86f))
        }
    }

    fun greet(mum: Mum) {
        scope.wiggle(mum.wiggle)
        toys.sounds.call("call_${mum.animal}")
        toys.sounds.say("animal_${mum.animal}", afterMs = toys.sounds.lengthOf("call_${mum.animal}") + 180)
        toys.buzz.play(Feel.animal(mum.animal))
    }

    fun settle(baby: Baby) {
        baby.mum.found = true
        scope.launch { baby.at.animateTo(baby.mum.at + Offset(area.width * 0.13f, area.width * 0.12f), spring(dampingRatio = 0.6f, stiffness = 500f)) }
        floaters.burst(baby.mum.at, Color(0xFFE88AA0), FloaterKind.HEART)
        toys.sounds.play("fit")
        greet(baby.mum)
        if (mums.any { !it.found }) return
        scope.launch {
            delay(1800)
            toys.sounds.play("chime", volume = 0.7f)
            toys.cheer(afterMs = 400)
            delay(2200)
            onDone(familyOutcome(families = mums.size, misses = misses))
        }
    }

    val handler = remember(babies) {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                val baby = babies.filter { it.heldBy == null && !it.mum.found }.minByOrNull { (it.at.value - at).getDistance() }
                if (baby != null && (baby.at.value - at).getDistance() < area.width * BABY_SHARE * 0.6f) {
                    baby.heldBy = id
                    baby.grabOffset = baby.at.value - at
                    baby.moved = 0f
                    scope.launch { baby.lift.animateTo(1f, spring(stiffness = 600f)) }
                    toys.sounds.play("call_${baby.mum.animal}", rate = BABY_VOICE, volume = 0.7f)
                    toys.buzz.play(Feel.TAP)
                    return
                }
                val mum = mums.minByOrNull { (it.at - at).getDistance() }
                if (mum != null && (mum.at - at).getDistance() < area.width * MUM_SHARE * 0.5f) greet(mum) else toys.buzz.play(Feel.SOFT)
            }

            override fun move(id: PointerId, at: Offset) {
                val baby = babies.firstOrNull { it.heldBy == id } ?: return
                val target = (at + baby.grabOffset).keptInside(area, area.width * BABY_SHARE * 0.5f)
                baby.moved += (target - baby.at.value).getDistance()
                scope.launch { baby.at.snapTo(target) }
            }

            override fun up(id: PointerId) {
                val baby = babies.firstOrNull { it.heldBy == id } ?: return
                baby.heldBy = null
                scope.launch { baby.lift.animateTo(0f, spring(stiffness = 500f)) }
                val mum = mums.minByOrNull { (it.at - baby.at.value).getDistance() }?.takeIf { (it.at - baby.at.value).getDistance() < area.width * MUM_SHARE * 0.55f }
                if (mum == baby.mum) {
                    settle(baby)
                    return
                }
                if (mum != null) {
                    misses++
                    scope.wiggle(mum.wiggle)
                }
                if (baby.moved < area.width * 0.04f) scope.wiggle(baby.wiggle) else toys.sounds.play("slide", volume = 0.7f)
                toys.buzz.play(Feel.SLIDE)
                scope.launch { baby.at.animateTo(baby.home, spring(dampingRatio = 0.7f, stiffness = 180f)) }
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        val mumBox = size.width * MUM_SHARE
        mums.forEach { mum ->
            val image = Art[mum.animal] ?: return@forEach
            rotate(mum.wiggle.value * 8f, mum.at) {
                if (round.outlined && !mum.found) drawHole(image, mum.at, mumBox, mumInk, 0.85f) else drawStanding(image, mum.at + Offset(0f, spriteSize(image, mumBox).height / 2), mumBox)
            }
        }
        babies.sortedBy { it.lift.value }.forEach { baby ->
            val image = Art[baby.picture] ?: return@forEach
            val p = baby.at.value
            rotate(baby.wiggle.value * 10f, p) {
                val box = size.width * BABY_SHARE * (1f + baby.lift.value * 0.12f)
                drawStanding(image, p + Offset(0f, spriteSize(image, box).height / 2), box, Pose(lift = baby.lift.value * 0.1f))
            }
        }
        drawFloaters(floaters, size.width * 0.09f)
    }
}
