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

@Composable
fun AnimalsBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val hops = remember { farm.map { Animatable(0f) } }
    val wiggles = remember { farm.map { Animatable(0f) } }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        farm.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                pair.forEachIndexed { col, animal ->
                    val i = row * 2 + col
                    Box(
                        Modifier.weight(1f).fillMaxSize().onEachDown {
                            scope.hop(hops[i])
                            scope.wiggle(wiggles[i])
                            toys.sounds.play("call_$animal")
                            toys.sounds.say("animal_$animal", afterMs = toys.sounds.lengthOf("call_$animal") + 180)
                            toys.buzz.play(Feel.animal(animal))
                        },
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val image = Art[animal] ?: return@Canvas
                            val h = hops[i].value
                            val squash = 1f + wiggles[i].value * 0.06f
                            scale(1f / squash, squash, Offset(center.x, size.height * 0.9f)) {
                                rotate(wiggles[i].value * 8f, center) {
                                    drawSprite(image, center, size.minDimension * 0.92f, lift = h * 0.9f)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
