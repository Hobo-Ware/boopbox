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
import dev.hoboware.boopbox.ui.Palette
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.Rect
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.drawStretched
import dev.hoboware.boopbox.ui.Scene
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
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

internal class PhoneCard(val animal: String, val digits: List<Int>, val covered: Boolean, val coloured: Boolean)

internal fun phoneLength(level: Int) = when (level) {
    2 -> 1
    3, 6 -> 2
    4, 7 -> 3
    else -> 4
}

internal fun phoneCard(level: Int, previous: String?, rng: Random): PhoneCard {
    val digits = generateSequence(rng.nextInt(1, 10)) { last -> (1..9).filter { it != last }.random(rng) }.take(phoneLength(level)).toList()
    return PhoneCard(callers.filter { it != previous }.random(rng), digits, covered = level >= 6, coloured = level <= Climb.PHONE.toddlerTop)
}

internal fun phoneOutcome(misses: Int) = when (misses) {
    0 -> Outcome.GOOD
    1, 2 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private const val MEMORISE_MS = 2_600L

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
    val climber = rememberClimber(Climb.PHONE)
    var card by remember { mutableStateOf<PhoneCard?>(null) }
    var step by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var answered by remember { mutableStateOf(false) }
    var peeks by remember { mutableIntStateOf(0) }
    var covered by remember { mutableStateOf(false) }
    val aside = remember { Animatable(0f) }
    val invite = rememberInvite(enabled = climber.level > 1, ready = { call == Call.IDLE && !answered }) {
        card = phoneCard(climber.level, card?.animal, Random)
        step = 0
        misses = 0
        peeks++
        dialled.clear()
    }
    val showCard = invite.open || answered
    LaunchedEffect(showCard) { aside.animateTo(if (showCard) 1f else 0f, tween(350)) }
    LaunchedEffect(peeks) {
        covered = false
        if (card?.covered != true) return@LaunchedEffect
        delay(MEMORISE_MS)
        covered = true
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
        answered = false
        dialled.clear()
        scope.launch { appear.animateTo(0f, tween(400)) }
    }

    fun dial(who: String = callers[(if (lastDigit == 0) 0 else lastDigit - 1) % callers.size]) {
        if (call != Call.IDLE) return
        invite.close()
        caller = who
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
            answered = false
            if (climber.level == 1) climber.finish(Outcome.GOOD)
            appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f))
            toys.sounds.say("phone_$caller", interrupt = true)
            toys.sounds.later(toys.sounds.lengthOf("phone_$caller") + 150) { toys.sounds.call("call_$caller", volume = 0.8f) }
            toys.buzz.play(Feel.animal(caller))
        }
    }

    fun judge(digit: Int) {
        val wanted = card ?: return
        if (!invite.open) return
        invite.moved()
        if (digit != wanted.digits.getOrNull(step)) {
            misses++
            if (wanted.covered) peeks++
            return
        }
        step++
        if (step < wanted.digits.size) return
        answered = true
        invite.close()
        climber.finish(phoneOutcome(misses))
        toys.sounds.play("chime", volume = 0.6f)
        job = scope.launch {
            delay(1200)
            dial(wanted.animal)
        }
    }

    Scene("tidy_floor") {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.fillMaxWidth().weight(1f).onEachDown {
                    if (call == Call.TALKING) {
                        toys.sounds.call("call_$caller", volume = 0.8f)
                        toys.buzz.play(Feel.animal(caller))
                    } else if (call == Call.IDLE && !answered) {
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
                    val away = maxOf(a, aside.value)
                    val phoneAt = Offset(center.x - away * size.width * 0.28f, center.y + size.height * 0.08f)
                    rotate(ring.value * 9f, phoneAt) { drawSprite(phone, phoneAt, size.minDimension * (0.85f - away * 0.38f)) }
                    if (a > 0.01f) {
                        val animal = Art[caller] ?: return@Canvas
                        val spot = Offset(center.x + size.width * 0.17f, center.y)
                        drawCircle(Color(0xFFFFF8EE).copy(alpha = a), size.minDimension * 0.44f * a, spot)
                        drawCircle(Color(0xFF6BA96B).copy(alpha = a * 0.6f), size.minDimension * 0.44f * a, spot, style = Stroke(4.dp.toPx()))
                        rotate(ring.value * 6f, spot) { drawSprite(animal, spot, size.minDimension * 0.7f * a, shadow = false) }
                    }
                }
                card?.takeIf { showCard && call != Call.TALKING }?.let {
                    NumberCard(it, pressed = step, covered = covered, modifier = Modifier.align(Alignment.CenterEnd))
                }
            }
            Row(Modifier.height(60.dp).background(displayCream.copy(alpha = if (dialled.isEmpty()) 0f else 0.92f), RoundedCornerShape(30.dp)).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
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
                                val button = Art["sw_button"] ?: return@Canvas
                                drawStretched(button, Rect(center, size.minDimension * 0.47f), keyTints[digit - 1])
                            }
                            BasicText(digit.toString(), style = rounded(44.sp, Color.White))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                CallButton(answerTint, tilt = 225f) { if (!answered) dial() else toys.buzz.play(Feel.SOFT) }
                CallButton(hangUpTint, tilt = 0f) { hangUp() }
            }
        }
    }
}

private const val MAX_DIALLED = 6
private val displayCream = Color(0xFFFFFBF2)
private val keyTints = keyColors.map(::lit)
private val answerTint = lit(Color(0xFF5DAE6B))
private val hangUpTint = lit(Color(0xFFE2553F))

@Composable
private fun DialledDigit(digit: Int) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f)) }
    BasicText(
        digit.toString(),
        Modifier.padding(horizontal = 6.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; translationY = (1f - pop.value) * 30f },
        style = rounded(50.sp, keyColors[digit - 1]),
    )
}

@Composable
private fun CallButton(light: ColorFilter?, tilt: Float, onPress: () -> Unit) {
    Box(Modifier.size(width = 150.dp, height = 96.dp).onEachDown { onPress() }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height * 0.46f
            val plate = Art["sw_plate"] ?: return@Canvas
            drawStretched(plate, Rect(center.x - size.width * 0.46f, center.y - r, center.x + size.width * 0.46f, center.y + r), light)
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

@Composable
private fun NumberCard(card: PhoneCard, pressed: Int, covered: Boolean, modifier: Modifier) {
    Column(
        modifier.width(196.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFF8EE)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(84.dp)) { Art[card.animal]?.let { drawSprite(it, center, size.minDimension, shadow = false) } }
        Row(Modifier.height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            card.digits.forEachIndexed { i, digit ->
                Box(Modifier.size(width = 42.dp, height = 60.dp), contentAlignment = Alignment.Center) {
                    if (covered && i >= pressed) {
                        Canvas(Modifier.size(26.dp)) { drawCircle(Color(0xFFD9C7AE)) }
                    } else {
                        val ink = if (card.coloured) keyColors[digit - 1] else Palette.ink
                        BasicText(digit.toString(), style = rounded(48.sp, if (i < pressed) ink.copy(alpha = 0.3f) else ink))
                    }
                }
            }
        }
    }
}
