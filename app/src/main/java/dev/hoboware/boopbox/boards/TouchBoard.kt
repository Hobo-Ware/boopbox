package dev.hoboware.boopbox.boards

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.hop
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun TouchBoard() {
    val toys = LocalToys.current
    DisposableEffect(Unit) { onDispose { toys.buzz.stop() } }
    Column(Modifier.fillMaxSize().padding(8.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.weight(1f).fillMaxSize()) { HeartToy() }
            Box(Modifier.weight(1f).fillMaxSize()) { CatToy() }
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Box(Modifier.weight(1f).fillMaxSize()) { PopcornToy() }
            Box(Modifier.weight(1f).fillMaxSize()) { DrumToy() }
        }
    }
}

private class Holder : Fingers {
    val down = mutableStateListOf<PointerId>()
    var lastMove by mutableLongStateOf(0L)
    var at by mutableStateOf(Offset.Zero)
    override fun down(id: PointerId, at: Offset) { down.add(id); this.at = at }
    override fun move(id: PointerId, at: Offset) {
        if ((at - this.at).getDistance() > 2f) lastMove = SystemClock.uptimeMillis()
        this.at = at
    }
    override fun up(id: PointerId) { down.remove(id) }
}

@Composable
private fun HeartToy() {
    val toys = LocalToys.current
    val hold = remember { Holder() }
    val beat = remember { Animatable(0f) }
    val pressed = hold.down.isNotEmpty()
    LaunchedEffect(pressed) {
        if (!pressed) { toys.buzz.stop(); return@LaunchedEffect }
        val started = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - started < 20_000) {
            toys.sounds.play("heart")
            toys.buzz.pulse(45)
            launch { beat.snapTo(1f); beat.animateTo(0f, tween(150)) }
            delay(190)
            toys.buzz.pulse(60)
            launch { beat.snapTo(0.8f); beat.animateTo(0f, tween(260)) }
            delay(640)
        }
    }
    Canvas(Modifier.fillMaxSize().fingers(Unit, hold)) {
        val image = Art["heart"] ?: return@Canvas
        val s = 1f + beat.value * 0.12f
        scale(s, s, center) { drawSprite(image, center, size.minDimension * 0.8f) }
    }
}

@Composable
private fun CatToy() {
    val toys = LocalToys.current
    val hold = remember { Holder() }
    var purring by remember { mutableStateOf(false) }
    val breathe = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            val stroking = hold.down.isNotEmpty() && SystemClock.uptimeMillis() - hold.lastMove < 260
            if (stroking != purring) {
                purring = stroking
                if (stroking) {
                    toys.buzz.pattern(longArrayOf(0, 22, 26), repeatFrom = 1)
                    toys.sounds.loop("purr_loop")
                } else {
                    toys.buzz.stop()
                    toys.sounds.stopLoop("purr_loop")
                }
            }
            delay(50)
        }
    }
    LaunchedEffect(purring) {
        while (purring) {
            breathe.animateTo(1f, tween(700))
            breathe.animateTo(0f, tween(700))
        }
        breathe.animateTo(0f, tween(300))
    }
    DisposableEffect(Unit) { onDispose { toys.sounds.stopLoop("purr_loop") } }
    Canvas(Modifier.fillMaxSize().fingers(Unit, hold)) {
        val image = Art["catsleep"] ?: return@Canvas
        val s = 1f + breathe.value * 0.04f
        scale(1f + breathe.value * 0.02f, s, Offset(center.x, size.height * 0.85f)) {
            drawSprite(image, center, size.minDimension * 0.9f)
        }
    }
}

private class Kernel(val x: Float, val vx: Float, val vy: Float, val born: Long, val spin: Float)

private const val KERNEL_LIFE_MS = 1600L

@Composable
private fun PopcornToy() {
    val toys = LocalToys.current
    val kernels = remember { mutableStateListOf<Kernel>() }
    var now by remember { mutableLongStateOf(0L) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var fingersDown by remember { mutableStateOf(0) }
    fun pop() {
        toys.sounds.play("popcorn_${Random.nextInt(1, 4)}", rate = Random.nextFloat() * 0.3f + 0.9f)
        toys.buzz.pulse(35)
        scope.wiggle(shake)
        repeat(2) {
            if (kernels.size < 30) {
                kernels.add(Kernel(Random.nextFloat() - 0.5f, (Random.nextFloat() - 0.5f) * 0.7f, 1.2f + Random.nextFloat() * 0.5f, SystemClock.uptimeMillis(), Random.nextFloat() * 360f))
            }
        }
    }
    val hold = remember {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) { fingersDown++; pop() }
            override fun up(id: PointerId) { fingersDown = (fingersDown - 1).coerceAtLeast(0) }
        }
    }
    LaunchedEffect(fingersDown > 0) {
        if (fingersDown == 0) return@LaunchedEffect
        delay(450)
        val started = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - started < 10_000) {
            pop()
            delay(260L + Random.nextLong(0, 160))
        }
    }
    LaunchedEffect(kernels.size > 0) {
        while (kernels.isNotEmpty()) {
            withFrameMillis { }
            now = SystemClock.uptimeMillis()
            kernels.removeAll { now - it.born > KERNEL_LIFE_MS }
        }
    }
    Canvas(Modifier.fillMaxSize().fingers(Unit, hold)) {
        val image = Art["popcorn"] ?: return@Canvas
        val box = size.minDimension * 0.78f
        val bucket = Offset(center.x, size.height * 0.6f)
        kernels.forEach { k ->
            val t = (now - k.born) / 1000f
            val x = bucket.x + k.x * box * 0.4f + k.vx * box * t
            val y = bucket.y - box * 0.35f - (k.vy * t - 1.6f * t * t) * box
            val fade = (1f - t * 1000f / KERNEL_LIFE_MS).coerceIn(0f, 1f)
            rotate(k.spin + t * 200f, Offset(x, y)) {
                drawCircle(Color(0xFFFFF3D6).copy(alpha = fade), box * 0.075f, Offset(x, y))
                drawCircle(Color(0xFFFFE7A8).copy(alpha = fade), box * 0.05f, Offset(x + box * 0.03f, y - box * 0.02f))
                drawCircle(Color(0xFFF5D27A).copy(alpha = fade), box * 0.03f, Offset(x - box * 0.025f, y + box * 0.02f))
            }
        }
        rotate(shake.value * 6f, bucket) { drawSprite(image, bucket, box) }
    }
}

@Composable
private fun DrumToy() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val bounce = remember { Animatable(0f) }
    val ripples = remember { mutableStateListOf<Pair<Offset, Animatable<Float, *>>>() }
    val hold = remember {
        object : Fingers {
            override fun down(id: PointerId, at: Offset) {
                toys.sounds.play("drum_low", rate = 0.95f + Random.nextFloat() * 0.1f)
                toys.buzz.pulse(70)
                scope.hop(bounce)
                val ring = Animatable(0f)
                ripples.add(at to ring)
                if (ripples.size > 4) ripples.removeAt(0)
                scope.launch {
                    ring.animateTo(1f, tween(750))
                    ripples.remove(at to ring)
                }
            }
        }
    }
    Canvas(Modifier.fillMaxSize().fingers(Unit, hold)) {
        val image = Art["drum"] ?: return@Canvas
        val squash = bounce.value
        scale(1f + squash * 0.08f, 1f - squash * 0.12f, Offset(center.x, size.height * 0.85f)) {
            drawSprite(image, center, size.minDimension * 0.8f)
        }
        ripples.forEach { (at, ring) ->
            val r = size.minDimension * (0.08f + ring.value * 0.25f)
            drawCircle(Color(0xFF2F5FA8).copy(alpha = 0.85f * (1f - ring.value)), r, at, style = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * 0.045f))
        }
    }
}
