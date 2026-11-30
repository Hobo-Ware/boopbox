package dev.hoboware.boopbox.boards

import androidx.compose.ui.unit.IntSize

import androidx.compose.ui.layout.onSizeChanged

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.ui.graphics.Color

import dev.hoboware.boopbox.ui.rememberFloaters

import dev.hoboware.boopbox.ui.drawFloaters

import dev.hoboware.boopbox.ui.FloaterKind

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch

private data class Hide(val cover: String, val animal: String, val side: Float)

private val hides = listOf(
    Hide("blanket", "cat", -0.18f),
    Hide("bush", "frog", 0.18f),
    Hide("box", "chick", -0.18f),
)

@Composable
fun PeekabooBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val open = remember { mutableStateListOf(false, false, false) }
    val lift = remember { hides.map { Animatable(0f) } }
    val wiggles = remember { hides.map { Animatable(0f) } }
    Column(
        Modifier.fillMaxSize().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        hides.forEachIndexed { i, hide ->
            val floaters = rememberFloaters()
            var rowSize by remember { mutableStateOf(IntSize.Zero) }
            Box(
                Modifier.fillMaxWidth().weight(1f).onSizeChanged { rowSize = it }.onEachDown {
                    open[i] = !open[i]
                    scope.launch {
                        lift[i].animateTo(if (open[i]) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
                    }
                    if (open[i]) {
                        toys.sounds.play("whoosh", volume = 0.7f)
                        toys.sounds.call("call_${hide.animal}", volume = 0.8f)
                        toys.sounds.say("peekaboo", afterMs = toys.sounds.lengthOf("call_${hide.animal}") + 150)
                        scope.wiggle(wiggles[i])
                        floaters.burst(Offset(rowSize.width / 2f, rowSize.height * 0.45f), Color(0xFFE88AA0), FloaterKind.HEART)
                        toys.buzz.play(Feel.animal(hide.animal))
                    } else {
                        toys.sounds.hush()
                        toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
                        toys.buzz.play(Feel.SLIDE)
                    }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val animal = Art[hide.animal] ?: return@Canvas
                    val cover = Art[hide.cover] ?: return@Canvas
                    val box = size.minDimension * 0.95f
                    val spot = Offset(size.width * 0.5f, size.height * 0.52f)
                    val l = lift[i].value
                    val away = if (hide.side < 0) -1f else 1f
                    rotate(wiggles[i].value * 10f, spot) {
                        drawSprite(animal, spot, box * 0.8f * (0.85f + 0.15f * l.coerceIn(0f, 1f)))
                    }
                    val coverAt = Offset(
                        spot.x + away * l * size.width * 0.39f,
                        spot.y + l * size.height * 0.1f - kotlin.math.sin(l.coerceIn(0f, 1f) * Math.PI.toFloat()) * size.height * 0.22f,
                    )
                    rotate(l * 24f * away, coverAt) {
                        drawSprite(cover, coverAt, box * (1f - 0.42f * l.coerceIn(0f, 1f)), lift = kotlin.math.sin(l.coerceIn(0f, 1f) * Math.PI.toFloat()) * 0.6f)
                    }
                    drawFloaters(floaters, size.minDimension * 0.22f)
                }
            }
        }
    }
}
