package dev.hoboware.boopbox.boards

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
            Box(
                Modifier.fillMaxWidth().weight(1f).onEachDown {
                    open[i] = !open[i]
                    scope.launch {
                        lift[i].animateTo(if (open[i]) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
                    }
                    if (open[i]) {
                        toys.sounds.play("whoosh", volume = 0.7f)
                        toys.sounds.say("peekaboo", "call_${hide.animal}", gapMs = 150)
                        scope.wiggle(wiggles[i])
                        toys.buzz.pulse(30)
                    } else {
                        toys.sounds.play("whoosh", rate = 0.85f, volume = 0.6f)
                        toys.sounds.say("where")
                    }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val animal = Art[hide.animal] ?: return@Canvas
                    val cover = Art[hide.cover] ?: return@Canvas
                    val box = size.minDimension * 0.95f
                    val spot = Offset(size.width * (0.5f + hide.side), size.height * 0.52f)
                    val l = lift[i].value
                    rotate(wiggles[i].value * 10f, spot) {
                        drawSprite(animal, spot, box * 0.78f * (0.85f + 0.15f * l.coerceIn(0f, 1f)))
                    }
                    val coverAt = Offset(
                        spot.x + l * size.width * 0.36f * (if (hide.side < 0) -1f else 1f),
                        spot.y - l * size.height * 0.08f,
                    )
                    rotate(l * 18f * (if (hide.side < 0) -1f else 1f), coverAt) {
                        drawSprite(cover, coverAt, box, lift = l * 0.5f)
                    }
                }
            }
        }
    }
}
