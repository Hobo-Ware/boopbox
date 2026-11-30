package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.onEachDown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Prompt {
    var again by mutableStateOf<(() -> Unit)?>(null)
    private var pending: Job? = null

    fun later(scope: CoroutineScope, afterMs: Long = 400L, say: suspend () -> Unit) {
        pending?.cancel()
        pending = scope.launch { delay(afterMs); say() }
    }

    fun cancelLater() {
        pending?.cancel()
        pending = null
    }
}

@Composable
fun SayAgainButton(modifier: Modifier = Modifier) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val pop = remember { Animatable(1f) }
    Box(
        modifier
            .size(64.dp)
            .testTag("say_again")
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .onEachDown {
                val again = Prompt.again ?: return@onEachDown
                toys.buzz.play(Feel.TAP)
                again()
                scope.launch { pop.snapTo(1.2f); pop.animateTo(1f, Bouncy) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(64.dp)) {
            val r = size.minDimension / 2
            drawFeltCircle(Color(0xFFFFE9A8), r, center)
            val u = r / 10f
            val c = center
            val body = Path().apply {
                moveTo(c.x - 5 * u, c.y - 2 * u)
                lineTo(c.x - 2.5f * u, c.y - 2 * u)
                lineTo(c.x + 1 * u, c.y - 5 * u)
                lineTo(c.x + 1 * u, c.y + 5 * u)
                lineTo(c.x - 2.5f * u, c.y + 2 * u)
                lineTo(c.x - 5 * u, c.y + 2 * u)
                close()
            }
            drawFeltPath(body, Palette.ink)
            val wave = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
            drawArc(Palette.ink, -45f, 90f, false, Offset(c.x - 1 * u, c.y - 4 * u), androidx.compose.ui.geometry.Size(6 * u, 8 * u), style = wave)
            drawArc(Palette.ink, -45f, 90f, false, Offset(c.x - 2 * u, c.y - 6.5f * u), androidx.compose.ui.geometry.Size(10 * u, 13 * u), style = wave)
        }
    }
}
