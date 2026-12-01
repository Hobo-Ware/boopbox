package dev.hoboware.boopbox.boards

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltPath
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val callers = listOf("cow", "dog", "cat", "duck", "pig", "owl", "frog", "sheep")
private val keyColors = listOf(
    Color(0xFFE2553F), Color(0xFFF2A93B), Color(0xFFF2C94C), Color(0xFF6BA96B), Color(0xFF4FAE9C),
    Color(0xFF5B9BD5), Color(0xFF8E6BC2), Color(0xFFEE8FA0), Color(0xFFB9855A),
)

private enum class Call { IDLE, RINGING, TALKING }

internal fun phoneDigits(level: Int, rng: Random): List<Int> {
    val length = when (level) { 1, 2 -> 1; 3 -> 2; else -> 3 }
    val digits = mutableListOf(rng.nextInt(1, 10))
    while (digits.size < length) digits += (1..9).filter { it != digits.last() }.random(rng)
    return digits
}

internal fun phoneGlows(level: Int) = level == 1

@Composable
fun PhoneBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var call by remember { mutableStateOf(Call.IDLE) }
    var lastDigit by remember { mutableStateOf(0) }
    var caller by remember { mutableStateOf("cow") }
    var job by remember { mutableStateOf<Job?>(null) }
    val ring = remember { Animatable(0f) }
    val appear = remember { Animatable(0f) }
    val keyWiggles = remember { List(9) { Animatable(0f) } }
    val dialled = remember { mutableStateListOf<Int>() }
    var target by remember { mutableStateOf(emptyList<Int>()) }
    var targetLevel by remember { mutableIntStateOf(1) }
    var step by remember { mutableIntStateOf(0) }
    val pulse = remember { Animatable(0f) }
    val challenges = rememberChallenges("phone", top = 4) { level ->
        target = phoneDigits(level, Random)
        targetLevel = level
        step = 0
        dialled.clear()
        toys.sayLine("press_q", Speech.number(target[0]))
    }
    val glowKey = if (challenges.asking && phoneGlows(targetLevel)) target.getOrNull(step) ?: 0 else 0
    LaunchedEffect(glowKey) {
        if (glowKey == 0) {
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            pulse.animateTo(1f, tween(600))
            pulse.animateTo(0.2f, tween(600))
        }
    }

    fun hangUp() {
        job?.cancel()
        toys.sounds.stopAll()
        if (call != Call.IDLE) {
            toys.sounds.play("hangup")
            if (call == Call.TALKING) toys.sounds.say("bye", interrupt = true)
        }
        toys.buzz.play(Feel.CLICK_OFF)
        call = Call.IDLE
        dialled.clear()
        scope.launch { appear.animateTo(0f, tween(400)) }
    }

    fun dial() {
        if (call != Call.IDLE) return
        caller = callers[(if (lastDigit == 0) 0 else lastDigit - 1) % callers.size]
        call = Call.RINGING
        job = scope.launch {
            repeat(2) {
                toys.sounds.play("ring")
                toys.buzz.play(Feel.RING)
                repeat(6) { scope.wiggle(ring); delay(200) }
            }
            toys.sounds.play("pickup")
            toys.buzz.play(Feel.CLICK_ON)
            call = Call.TALKING
            appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f))
            toys.sounds.say("phone_$caller", interrupt = true)
            toys.sounds.later(toys.sounds.lengthOf("phone_$caller") + 150) { toys.sounds.call("call_$caller", volume = 0.8f) }
            toys.buzz.play(Feel.animal(caller))
        }
    }

    fun judge(digit: Int) {
        if (!challenges.asking) return
        if (digit != target.getOrNull(step)) {
            challenges.wrong()
            return
        }
        step++
        if (step < target.size) {
            toys.sounds.play("chime", volume = 0.4f)
            Prompt.later(scope, 900L) { if (challenges.asking) toys.sayLine("press_q", Speech.number(target[step])) }
            return
        }
        challenges.right()
        job = scope.launch {
            delay(1400)
            dial()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().weight(1f).onEachDown {
                if (call == Call.TALKING) {
                    toys.sounds.call("call_$caller", volume = 0.8f)
                    toys.buzz.play(Feel.animal(caller))
                } else if (call == Call.IDLE) {
                    dial()
                } else {
                    toys.buzz.play(Feel.SOFT)
                }
                scope.wiggle(ring)
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val phone = Art["phone"] ?: return@Canvas
                val a = appear.value
                val phoneAt = Offset(center.x - a * size.width * 0.26f, center.y + a * size.height * 0.08f)
                rotate(ring.value * 9f, phoneAt) { drawSprite(phone, phoneAt, size.minDimension * (0.85f - a * 0.38f)) }
                if (a > 0.01f) {
                    val animal = Art[caller] ?: return@Canvas
                    val spot = Offset(center.x + size.width * 0.17f, center.y)
                    drawCircle(Color(0xFFFFF8EE).copy(alpha = a), size.minDimension * 0.44f * a, spot)
                    drawCircle(Color(0xFF6BA96B).copy(alpha = a * 0.6f), size.minDimension * 0.44f * a, spot, style = Stroke(4.dp.toPx()))
                    rotate(ring.value * 6f, spot) { drawSprite(animal, spot, size.minDimension * 0.7f * a, shadow = false) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            dialled.forEach { d ->
                key(dialled.size, d) { DialledDigit(d) }
            }
        }
        (0 until 3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                (1..3).forEach { col ->
                    val digit = row * 3 + col
                    Box(
                        Modifier.size(104.dp).onEachDown {
                            lastDigit = digit
                            if (call == Call.IDLE) {
                                if (dialled.size >= MAX_DIALLED) dialled.clear()
                                dialled.add(digit)
                            }
                            toys.sounds.play("key_$digit", volume = 0.7f)
                            toys.sounds.say("n$digit")
                            toys.buzz.play(Feel.TAP)
                            scope.wiggle(keyWiggles[digit - 1])
                            judge(digit)
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = keyWiggles[digit - 1].value * 10f }) {
                            val r = size.minDimension * 0.46f
                            if (glowKey == digit) drawCircle(Color(0xFFFFE07A).copy(alpha = 0.55f + 0.4f * pulse.value), r * 1.08f, center)
                            drawCircle(Color(0xFF3B2A1E).copy(alpha = 0.12f), r, center + Offset(0f, 5f))
                            drawFeltCircle(keyColors[digit - 1], r, center)
                            drawCircle(Color.White.copy(alpha = 0.5f), r - 6.dp.toPx(), center, style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
                        }
                        BasicText(digit.toString(), style = rounded(44.sp, Color.White))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            CallButton(Color(0xFF5DAE6B), tilt = 0f) { dial() }
            CallButton(Color(0xFFE2553F), tilt = 135f) { hangUp() }
        }
    }
}

private const val MAX_DIALLED = 6

@Composable
private fun DialledDigit(digit: Int) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f)) }
    BasicText(
        digit.toString(),
        Modifier.padding(horizontal = 6.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; translationY = (1f - pop.value) * 30f },
        style = rounded(46.sp, keyColors[digit - 1]),
    )
}

@Composable
private fun CallButton(color: Color, tilt: Float, onPress: () -> Unit) {
    Box(Modifier.size(width = 150.dp, height = 96.dp).onEachDown { onPress() }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * 0.46f
            val tl = Offset(center.x - size.width * 0.46f, center.y - r)
            val sz = Size(size.width * 0.92f, r * 2)
            drawRoundRect(Color(0xFF3B2A1E).copy(alpha = 0.12f), tl + Offset(0f, 5f), sz, androidx.compose.ui.geometry.CornerRadius(r))
            drawFeltRoundRect(color, tl, sz, r)
            rotate(tilt, center) {
                val s = r * 0.62f
                val handset = Path().apply {
                    moveTo(center.x - s, center.y - s * 0.25f)
                    quadraticTo(center.x, center.y - s * 1.05f, center.x + s, center.y - s * 0.25f)
                }
                drawPath(handset, Color.White, style = Stroke(s * 0.36f, cap = StrokeCap.Round))
                drawCircle(Color.White, s * 0.3f, Offset(center.x - s, center.y - s * 0.05f))
                drawCircle(Color.White, s * 0.3f, Offset(center.x + s, center.y - s * 0.05f))
            }
        }
    }
}
