package dev.hoboware.boopbox.boards

import dev.hoboware.boopbox.ui.rememberFloaters

import dev.hoboware.boopbox.ui.drawFloaters

import dev.hoboware.boopbox.ui.FloaterKind

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.onEachDown
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Room(val animal: String, val asleep: String)

private val rooms = listOf(
    Room("cat", "catsleep"),
    Room("dog", "dogsleep"),
    Room("chick", "chicksleep"),
    Room("pig", "pigsleep"),
)

internal fun houseSequence(level: Int, previousFirst: Int?, rng: Random): List<Int> {
    val first = rooms.indices.filter { it != previousFirst }.random(rng)
    return listOf(first) + rooms.indices.filter { it != first }.shuffled(rng).take(level - 1)
}

private fun windowRect(i: Int, w: Float, h: Float): Rect {
    val col = i % 2
    val row = i / 2
    val ww = w * 0.36f
    val wh = h * 0.27f
    val left = if (col == 0) w * 0.11f else w * 0.53f
    val top = h * 0.25f + row * h * 0.37f
    return Rect(left, top, left + ww, top + wh)
}

@Composable
fun HouseBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val on = remember { mutableStateListOf(false, false, false, false) }
    val light = remember { rooms.map { Animatable(0f) } }
    val hops = remember { rooms.map { Animatable(0f) } }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val floaters = rememberFloaters()
    var sequence by remember { mutableStateOf(emptyList<Int>()) }
    var progress by remember { mutableIntStateOf(0) }
    var showing by remember { mutableStateOf(false) }
    var showJob by remember { mutableStateOf<Job?>(null) }

    fun lamp(i: Int, lit: Boolean) {
        on[i] = lit
        scope.launch { light[i].animateTo(if (lit) 1f else 0f, tween(if (lit) 260 else 600)) }
    }

    fun present(intro: String, afterMs: Long = 0L) {
        showing = true
        progress = 0
        showJob?.cancel()
        showJob = scope.launch {
            delay(afterMs)
            if (on.any { it }) {
                toys.sounds.hush()
                toys.sounds.play("switch_off")
                on.indices.filter { on[it] }.forEach { lamp(it, false) }
                delay(700)
            }
            if (sequence.size == 1) {
                toys.sayLine("who_says", "call_${rooms[sequence[0]].animal}")
            } else {
                toys.sayLine(intro)
                delay(1300)
                for (window in sequence) {
                    lamp(window, true)
                    toys.sounds.play("switch_on")
                    scope.hop(hops[window])
                    delay(650)
                    lamp(window, false)
                    toys.sounds.play("switch_off")
                    delay(300)
                }
                delay(150)
                toys.sayLine("tune_your_turn")
                Prompt.again = { present("tune_listen") }
            }
            showing = false
        }
    }

    val challenges = rememberChallenges("house", top = 3) { level ->
        sequence = houseSequence(level, sequence.firstOrNull(), Random)
        present("tune_listen")
    }
    Canvas(
        Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp).onSizeChanged { area = it }.onEachDown { p ->
            val w = area.width.toFloat()
            val h = area.height.toFloat()
            val i = rooms.indices.firstOrNull { idx ->
                val r = windowRect(idx, w, h)
                p.x in (r.left - w * 0.05f)..(r.right + w * 0.05f) && p.y in (r.top - h * 0.03f)..(r.bottom + h * 0.1f)
            } ?: return@onEachDown
            if (showing) return@onEachDown
            on[i] = !on[i]
            toys.sounds.hush()
            scope.launch { light[i].animateTo(if (on[i]) 1f else 0f, tween(if (on[i]) 260 else 600)) }
            if (on[i]) {
                toys.sounds.play("switch_on")
                toys.sounds.later(220) { toys.sounds.call("call_${rooms[i].animal}", volume = 0.8f) }
                toys.buzz.play(Feel.CLICK_ON)
                toys.sounds.later(260) { toys.buzz.play(Feel.animal(rooms[i].animal)) }
                scope.hop(hops[i])
                val r = windowRect(i, w, h)
                floaters.burst(Offset(r.center.x, r.top + r.height * 0.3f), Color(0xFFF2C14B), FloaterKind.STAR, count = 3)
            } else {
                toys.sounds.play("switch_off")
                toys.buzz.play(Feel.CLICK_OFF)
            }
            if (on[i] && challenges.asking) {
                if (i == sequence.getOrNull(progress)) {
                    progress++
                    if (progress == sequence.size) challenges.right()
                } else {
                    challenges.wrong()
                    progress = 0
                    if (sequence.size == 1) scope.launch { delay(900); if (on[i]) lamp(i, false) } else present("tune_hint", afterMs = 600L)
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val wall = Rect(w * 0.05f, h * 0.17f, w * 0.95f, h)
        val roof = Path().apply {
            moveTo(w * 0.5f, h * 0.0f)
            lineTo(w * 0.99f, h * 0.2f)
            lineTo(w * 0.01f, h * 0.2f)
            close()
        }
        drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.1f), wall.topLeft + Offset(0f, 8f), wall.size, CornerRadius(w * 0.05f))
        drawFeltRoundRect(Color(0xFFF3D9B5), wall.topLeft, wall.size, w * 0.05f, 0.6f)
        drawFeltPath(roof, Color(0xFFD9573F), 0.6f)
        rooms.forEachIndexed { i, room ->
            val r = windowRect(i, w, h)
            val l = light[i].value
            val night = Color(0xFF2C3557)
            val day = Color(0xFFFFE6A3)
            val corner = CornerRadius(r.width * 0.12f)
            drawRoundRect(Color(0xFF8A5A3B), r.topLeft - Offset(8f, 8f), Size(r.width + 16f, r.height + 16f), CornerRadius(r.width * 0.14f))
            drawRoundRect(
                Brush.radialGradient(listOf(lerp(night, Color(0xFFFFF4D2), l), lerp(night, day, l)), r.center, (r.maxDimension * 0.7f).coerceAtLeast(1f)),
                r.topLeft, r.size, corner,
            )
            clipRect(r.left, r.top, r.right, r.bottom) {
                val sleepy = Art[room.asleep]
                val awake = Art[room.animal]
                val spot = Offset(r.center.x, r.bottom - r.height * 0.38f)
                if (sleepy != null && l < 1f) drawSprite(sleepy, Offset(spot.x, spot.y + r.height * 0.05f), r.height * 0.78f, alpha = (1f - l) * 0.85f, shadow = false)
                if (awake != null && l > 0f) drawSprite(awake, spot, r.height * 0.8f, alpha = l, shadow = false, lift = hops[i].value * 0.6f)
            }
            drawLine(Color(0xFF8A5A3B), Offset(r.center.x, r.top), Offset(r.center.x, r.top + r.height * 0.12f), 6f)
            drawRoundRect(Color.White.copy(alpha = 0.18f + 0.2f * l), r.topLeft, r.size, corner, style = Stroke(3.dp.toPx()))
            val plate = Rect(r.center.x - w * 0.07f, r.bottom + h * 0.02f, r.center.x + w * 0.07f, r.bottom + h * 0.09f)
            drawRoundRect(Color(0xFFFFF8EE), plate.topLeft, plate.size, CornerRadius(plate.width * 0.25f))
            drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.15f), plate.topLeft, plate.size, CornerRadius(plate.width * 0.25f), style = Stroke(2.dp.toPx()))
            val knobH = plate.height * 0.42f
            val knobTop = plate.top + plate.height * 0.08f + (1f - l) * (plate.height * 0.84f - knobH)
            drawRoundRect(
                lerp(Color(0xFFB9A58E), Color(0xFFF2A93B), l),
                Offset(plate.left + plate.width * 0.22f, knobTop),
                Size(plate.width * 0.56f, knobH),
                CornerRadius(plate.width * 0.15f),
            )
        }
        val door = Rect(w * 0.41f, h * 0.86f, w * 0.59f, h)
        drawFeltRoundRect(Color(0xFF8A5A3B), door.topLeft, Size(door.width, door.height + 20f), door.width * 0.5f, 0.5f)
        drawCircle(Color(0xFFF2C14B), door.width * 0.07f, Offset(door.right - door.width * 0.22f, door.center.y + door.height * 0.1f))
        drawFloaters(floaters, w * 0.1f)
    }
}

private fun lerp(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))
