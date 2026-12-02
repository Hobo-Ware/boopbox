package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
private fun Pad(text: String, color: Color, modifier: Modifier = Modifier, size: Dp = 76.dp, tag: String? = null, onTap: () -> Unit) {
    val scope = rememberCoroutineScope()
    val pop = remember { Animatable(1f) }
    Box(
        modifier
            .size(size)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .onEachDown { onTap(); scope.launch { pop.snapTo(0.88f); pop.animateTo(1f, Bouncy) } },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding((size.value * (1f - pop.value) / 2).coerceAtLeast(0f).dp)) {
            drawFeltRoundRect(color, Offset.Zero, this.size, this.size.minDimension * 0.26f)
        }
        BasicText(text, style = rounded((size.value * 0.4f).sp, Palette.ink))
    }
}

internal fun makeTenStart(level: Int, rng: Random) = when (level) { 1 -> rng.nextInt(5, 10); else -> rng.nextInt(1, 10) }

@Composable
fun MakeTenBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("maketen", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val start = remember(round) { makeTenStart(level, Random) }
    val answer = 10 - start
    var added by remember(round) { mutableIntStateOf(0) }
    val options = remember(round) { numberChoices(answer, 1, 9, Random) }
    var solved by remember(round) { mutableStateOf(false) }
    var reveal by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) { delay(350); toys.sayLine(Speech.number(start), "make_ten_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (level >= 3 && !solved && !reveal) {
                BasicText("$start + ? = 10", style = rounded(64.sp, Palette.ink))
            } else {
                Canvas(
                    Modifier.fillMaxWidth().height(170.dp).onEachDown(round) { p ->
                        if (solved || start + added >= 10) return@onEachDown
                        added++
                        toys.buzz.count(added)
                        toys.sayNumber(added)
                    },
                ) {
                    val cell = minOf(size.width / 5f, size.height / 2f)
                    val left = (size.width - cell * 5) / 2
                    val top = (size.height - cell * 2) / 2
                    drawFeltRoundRect(Color(0xFFFFFAF2), Offset(left - 6f, top - 6f), Size(cell * 5 + 12f, cell * 2 + 12f), cell * 0.16f)
                    (0 until 10).forEach { i ->
                        val c = Offset(left + (i % 5 + 0.5f) * cell, top + (i / 5 + 0.5f) * cell)
                        drawCircle(Color(0xFFE6DCCB), cell * 0.4f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                        when {
                            i < start -> drawFeltCircle(Color(0xFFE2553F), cell * 0.36f, c)
                            i < start + added -> drawFeltCircle(Color(0xFF5B9BD5), cell * 0.36f, c)
                        }
                    }
                }
            }
        }
        AnswerRow(
            options, answer, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                added = answer
                ladder.endRound()
                toys.sayLine(Speech.number(start), "plus", Speech.number(answer), "equals", Speech.number(10))
                toys.cheer(afterMs = 2600)
                scope.launch { delay(NEXT_ROUND_MS + 2400); round++ }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                reveal = true
                Prompt.later(scope, 400) { toys.sayLine("ten_hint") }
            },
        )
    }
}

internal fun tensOnes(level: Int, rng: Random): Int = when (level) {
    1 -> rng.nextInt(11, 21)
    2 -> rng.nextInt(21, 51)
    else -> rng.nextInt(21, 100)
}

internal fun tensOnesChoices(n: Int, rng: Random): List<Int> {
    val swapped = (n % 10) * 10 + n / 10
    val flip = listOf(swapped).filter { n % 10 != 0 && it != n && it in 10..99 }
    val near = listOf(n + 10, n - 10, n + 1, n - 1).filter { it in 10..99 }.shuffled(rng)
    return ((flip + near).distinct().take(2) + n).shuffled(rng)
}

@Composable
fun TensOnesBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("tensones", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val n = remember(round) { tensOnes(ladder.level, Random) }
    val options = remember(round) { tensOnesChoices(n, Random) }
    var solved by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) { delay(350); toys.sayLine("tens_ones_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val tens = n / 10
            val ones = n % 10
            val rodW = size.width / 16f
            val unit = minOf(size.height * 0.8f / 10f, rodW)
            val top = (size.height - unit * 10) / 2
            (0 until tens).forEach { t ->
                val x = rodW * 0.6f + t * rodW * 1.15f
                (0 until 10).forEach { k ->
                    drawFeltRoundRect(Color(0xFF5B9BD5), Offset(x, top + k * unit + 1f), Size(rodW, unit - 2f), unit * 0.18f)
                }
            }
            val onesLeft = size.width * 0.72f
            (0 until ones).forEach { k ->
                val col = k % 2
                val row = k / 2
                drawFeltRoundRect(Color(0xFFF2C14B), Offset(onesLeft + col * unit * 1.3f, top + unit * 5 + row * unit * 1.1f - unit * 2.5f), Size(unit, unit), unit * 0.18f)
            }
        }
        AnswerRow(
            options, n, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.sayNumber(n)
                toys.cheer(afterMs = 900)
                scope.launch { delay(NEXT_ROUND_MS + 400); round++ }
            },
            onWrong = { picked ->
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 400) { toys.sayLine(if (picked / 10 != n / 10) "tens_hint_stick" else "ones_hint") }
            },
        )
    }
}

data class ClockTime(val hour: Int, val half: Boolean) {
    val key get() = "time_${hour}_${if (half) "30" else "00"}"
    val text get() = "$hour:${if (half) "30" else "00"}"
}

internal fun clockTime(level: Int, rng: Random) = ClockTime(rng.nextInt(1, 13), level >= 2 && rng.nextBoolean())

internal fun clockChoices(t: ClockTime, rng: Random): List<ClockTime> {
    val others = listOf(
        ClockTime(if (t.half) (t.hour % 12) + 1 else t.hour, !t.half),
        ClockTime((t.hour % 12) + 1, t.half),
        ClockTime(if (t.hour == 1) 12 else t.hour - 1, t.half),
        ClockTime(if (t.half) 6 else 12, false),
    ).filter { it != t }.distinct().shuffled(rng).take(2)
    return (others + t).shuffled(rng)
}

internal fun clockHint(target: ClockTime, picked: ClockTime) = when {
    picked.hour == target.hour -> "clock_hint_minute"
    target.half -> "clock_hint_half"
    else -> "clock_hint_hour"
}

internal fun hourHandAngle(t: ClockTime) = ((t.hour % 12) + if (t.half) 0.5f else 0f) * 30f

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClock(t: ClockTime) {
    val r = size.minDimension * 0.46f
    drawFeltCircle(Color(0xFFFFFAF2), r, center)
    drawCircle(Color(0xFF5B9BD5), r, center, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.07f))
    (0 until 12).forEach { i ->
        val a = (i * 30f - 90f) * (PI / 180f).toFloat()
        drawCircle(Palette.ink, r * 0.03f, Offset(center.x + cos(a) * r * 0.84f, center.y + sin(a) * r * 0.84f))
    }
    rotate(hourHandAngle(t), center) { drawLine(Color(0xFFE2553F), center, Offset(center.x, center.y - r * 0.48f), r * 0.09f, StrokeCap.Round) }
    rotate(if (t.half) 180f else 0f, center) { drawLine(Palette.ink, center, Offset(center.x, center.y - r * 0.74f), r * 0.05f, StrokeCap.Round) }
    drawCircle(Palette.ink, r * 0.06f, center)
}

@Composable
private fun ClockNumbers(modifier: Modifier) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val r = minOf(maxWidth, maxHeight) * 0.46f * 0.68f
        (1..12).forEach { h ->
            val a = (h * 30f - 90f) * (PI / 180f).toFloat()
            Box(
                Modifier.align(Alignment.Center).padding(start = (r * cos(a) * 2).coerceAtLeast(0.dp), top = (r * sin(a) * 2).coerceAtLeast(0.dp), end = (-r * cos(a) * 2).coerceAtLeast(0.dp), bottom = (-r * sin(a) * 2).coerceAtLeast(0.dp)),
            ) { BasicText("$h", style = rounded(20.sp, Palette.ink)) }
        }
    }
}

@Composable
fun ClockBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("clock", top = 4) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { ladder.level }
    val target = remember(round) { clockTime(if (level >= 3) level - 2 else level, Random) }
    val setting = level >= 3
    var shown by remember(round) { mutableStateOf(if (setting) ClockTime(target.hour % 12 + 1 + Random.nextInt(0, 6), false).let { it.copy(hour = (it.hour - 1) % 12 + 1) } else target) }
    val options = remember(round) { clockChoices(target, Random) }
    var solved by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) {
        delay(350)
        if (setting) toys.sayLine("clock_set_q", target.key) else toys.sayLine("clock_read_q")
    }

    fun win() {
        solved = true
        ladder.endRound()
        toys.sayLine(target.key)
        toys.cheer(afterMs = 1500)
        scope.launch { delay(NEXT_ROUND_MS + 1400); round++ }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (setting) BasicText(target.text, style = rounded(44.sp, Palette.ink), modifier = Modifier.padding(top = 56.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { drawClock(shown) }
            ClockNumbers(Modifier.fillMaxSize())
        }
        if (setting) {
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Pad("+1", Color(0xFFF29B9B), size = 92.dp, tag = "clock_hour") {
                    if (solved) return@Pad
                    shown = shown.copy(hour = shown.hour % 12 + 1)
                    toys.buzz.play(Feel.TAP)
                }
                Pad(":30", Color(0xFF8CC5E8), size = 92.dp, tag = "clock_half") {
                    if (solved) return@Pad
                    shown = shown.copy(half = !shown.half)
                    toys.buzz.play(Feel.TAP)
                }
                Pad("✓", Color(0xFFA8D58A), size = 92.dp, tag = "clock_check") {
                    if (solved) return@Pad
                    if (shown == target) win() else {
                        ladder.miss()
                        toys.notQuite()
                        toys.sayLine(clockHint(target, shown), "clock_set_q", target.key)
                    }
                }
            }
        } else {
            ChoiceRow(
                options.indices.toList(), options.indexOf(target), solved,
                modifier = Modifier.padding(bottom = 18.dp),
                size = 100.dp,
                onRight = { win() },
                onWrong = { i ->
                    ladder.miss()
                    toys.notQuite()
                    toys.sayLine(clockHint(target, options[i]))
                },
            ) { i -> BasicText(options[i].text, style = rounded(30.sp, Palette.ink)) }
        }
    }
}

data class Machine(val input: Int, val step: Int) {
    val output get() = input + step
    val label get() = if (step >= 0) "+$step" else "−${-step}"
}

internal fun machineFor(level: Int, rng: Random): Machine {
    val step = when (level) {
        1 -> listOf(1, -1).random(rng)
        2 -> listOf(2, 3, -2, -3).random(rng)
        3 -> listOf(4, 5, -4, -5).random(rng)
        else -> listOf(10, -10).random(rng)
    }
    val top = if (level >= 4) 90 else 20
    val input = rng.nextInt(maxOf(0, -step), top - maxOf(0, step) + 1)
    return Machine(input, step)
}

@Composable
fun NumberMachineBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("machine", top = 4) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val machine = remember(round) { machineFor(ladder.level, Random) }
    val options = remember(round) { numberChoices(machine.output, 0, 100, Random) }
    var guess by remember(round) { mutableStateOf<Int?>(null) }
    var revealed by remember(round) { mutableStateOf(false) }
    val chug = remember { Animatable(0f) }

    LaunchedEffect(round) { delay(350); toys.sayLine(Speech.number(machine.input), "machine_q") }

    fun reveal() {
        if (revealed || guess == null) return
        revealed = true
        scope.launch {
            repeat(3) { chug.animateTo(1f, tween(120)); chug.animateTo(0f, tween(120)) }
            toys.sayNumber(machine.output)
            if (guess == machine.output) {
                ladder.endRound()
                toys.cheer(afterMs = 800)
            } else {
                ladder.wrong()
                delay(900)
                toys.sayLine("machine_hint")
            }
            delay(NEXT_ROUND_MS + 900)
            round++
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().height(260.dp)) {
                val w = size.width * 0.5f
                val h = size.height * 0.62f
                val shake = chug.value * 8f
                drawFeltRoundRect(Color(0xFF8CC269), Offset(center.x - w / 2 + shake, center.y - h / 2), Size(w, h), w * 0.12f)
                drawFeltCircle(Color(0xFFF2C14B), w * 0.08f, Offset(center.x - w * 0.25f + shake, center.y - h / 2 - w * 0.02f))
                drawFeltCircle(Color(0xFFE2553F), w * 0.08f, Offset(center.x + w * 0.25f + shake, center.y - h / 2 - w * 0.02f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText("${machine.input} →", style = rounded(44.sp, Palette.ink))
                BasicText(machine.label, style = rounded(52.sp, Color.White))
                BasicText("→ ${if (revealed) machine.output else guess ?: "?"}", style = rounded(44.sp, if (revealed && guess != machine.output) Color(0xFFE2553F) else Palette.ink))
            }
        }
        if (guess == null) {
            ChoiceRow(options, machine.output, false, modifier = Modifier.padding(bottom = 18.dp), onRight = { guess = machine.output }, onWrong = { guess = it }) { v ->
                BasicText("$v", style = rounded(40.sp, Palette.ink))
            }
        } else {
            Pad("=", Color(0xFFF2C14B), Modifier.padding(bottom = 18.dp), size = 110.dp, tag = "machine_go") { reveal() }
            LaunchedEffect(guess) { if (!revealed) toys.sayLine("machine_press") }
        }
    }
}

internal sealed interface CalcKey {
    data class Digit(val d: Int) : CalcKey
    data class Op(val plus: Boolean) : CalcKey
    data object Equals : CalcKey
    data object Clear : CalcKey
}

internal class Calc {
    var a: Int? = null
    var plus: Boolean? = null
    var b: Int? = null
    var result: Int? = null

    fun press(key: CalcKey): Boolean {
        when (key) {
            is CalcKey.Digit -> {
                if (result != null) clear()
                if (plus == null) {
                    val next = (a ?: 0) * 10 + key.d
                    if (next > 20) return false
                    a = next
                } else {
                    val next = (b ?: 0) * 10 + key.d
                    if (next > 20) return false
                    b = next
                }
            }
            is CalcKey.Op -> {
                if (result != null) { a = result; result = null; b = null }
                if (a == null) return false
                plus = key.plus
            }
            CalcKey.Equals -> {
                val x = a ?: return false
                val y = b ?: return false
                val op = plus ?: return false
                val r = if (op) x + y else x - y
                if (r < 0) return false
                result = r
            }
            CalcKey.Clear -> clear()
        }
        return true
    }

    fun clear() { a = null; plus = null; b = null; result = null }

    fun display(): String {
        val sign = when (plus) { true -> " + "; false -> " − "; null -> "" }
        val right = b?.toString() ?: ""
        val end = result?.let { " = $it" } ?: ""
        return ((a?.toString() ?: "") + sign + right + end).ifEmpty { "0" }
    }
}

@Composable
fun CalculatorBoard() {
    val toys = LocalToys.current
    val calc = remember { Calc() }
    var text by remember { mutableStateOf(calc.display()) }

    fun press(key: CalcKey) {
        if (!calc.press(key)) { toys.notQuite(); return }
        text = calc.display()
        toys.buzz.play(Feel.TAP)
        when (key) {
            is CalcKey.Digit -> toys.sayNumber(calc.b ?: calc.a ?: 0)
            is CalcKey.Op -> toys.sounds.say(if (key.plus) "plus" else "take_away", interrupt = true)
            CalcKey.Equals -> toys.sayLine(Speech.number(calc.a!!), if (calc.plus == true) "plus" else "take_away", Speech.number(calc.b!!), "equals", Speech.number(calc.result!!))
            CalcKey.Clear -> toys.sounds.play("pop_1", volume = 0.5f)
        }
    }

    val rows = listOf(
        listOf<CalcKey?>(CalcKey.Digit(7), CalcKey.Digit(8), CalcKey.Digit(9), CalcKey.Op(true)),
        listOf<CalcKey?>(CalcKey.Digit(4), CalcKey.Digit(5), CalcKey.Digit(6), CalcKey.Op(false)),
        listOf<CalcKey?>(CalcKey.Digit(1), CalcKey.Digit(2), CalcKey.Digit(3), CalcKey.Equals),
        listOf<CalcKey?>(CalcKey.Clear, CalcKey.Digit(0), null, null),
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(top = 64.dp, bottom = 12.dp).height(110.dp), contentAlignment = Alignment.CenterEnd) {
            Canvas(Modifier.fillMaxSize()) { drawFeltRoundRect(Color(0xFFCFE6BE), Offset.Zero, size, size.minDimension * 0.2f) }
            BasicText(text, style = rounded(if (text.length > 10) 42.sp else 56.sp, Palette.ink), modifier = Modifier.padding(end = 20.dp))
        }
        Spacer(Modifier.weight(0.2f))
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { key ->
                    if (key == null) { Spacer(Modifier.size(80.dp)); return@forEach }
                    val (label, color) = when (key) {
                        is CalcKey.Digit -> key.d.toString() to answerColors[key.d % answerColors.size]
                        is CalcKey.Op -> (if (key.plus) "+" else "−") to Color(0xFFF2C14B)
                        CalcKey.Equals -> "=" to Color(0xFFA8D58A)
                        CalcKey.Clear -> "C" to Color(0xFFF29B9B)
                    }
                    Pad(label, color, size = 80.dp, tag = "calc_$label") { press(key) }
                }
            }
        }
        Spacer(Modifier.weight(0.3f))
    }
}

data class MissingSum(val a: Int, val b: Int, val plus: Boolean) {
    val total get() = if (plus) a + b else a - b
    val text get() = if (plus) "$a + ? = $total" else "$a − ? = $total"
}

internal fun missingSum(level: Int, rng: Random): MissingSum {
    val top = when (level) { 1 -> 10; 2 -> 15; else -> 20 }
    val plus = level < 3 || rng.nextBoolean()
    val a = rng.nextInt(1, top).let { if (plus) it else maxOf(it, 3) }
    val b = if (plus) rng.nextInt(1, top - a + 1) else rng.nextInt(1, a + 1)
    return MissingSum(a, b, plus)
}

@Composable
fun MissingSumBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("missingsum", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val sum = remember(round) { missingSum(ladder.level, Random) }
    val options = remember(round) { numberChoices(sum.b, 1, if (sum.plus) 20 else sum.a, Random) }
    var solved by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) { delay(350); toys.sayLine(Speech.number(sum.a), if (sum.plus) "plus" else "take_away", "what_number", "equals", Speech.number(sum.total)) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BasicText(if (solved) sum.text.replace("?", "${sum.b}") else sum.text, style = rounded(64.sp, Palette.ink))
        }
        AnswerRow(
            options, sum.b, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.sayLine(Speech.number(sum.a), if (sum.plus) "plus" else "take_away", Speech.number(sum.b), "equals", Speech.number(sum.total))
                toys.cheer(afterMs = 2600)
                scope.launch { delay(NEXT_ROUND_MS + 2400); round++ }
            },
            onWrong = { picked ->
                ladder.miss()
                toys.notQuite()
                val got = if (sum.plus) sum.a + picked else sum.a - picked
                Prompt.later(scope, 400) {
                    if (got in 0..100) toys.sayLine(Speech.number(sum.a), if (sum.plus) "plus" else "take_away", Speech.number(picked), "equals", Speech.number(got), "sum_hint")
                    else toys.sayLine("sum_hint")
                }
            },
        )
    }
}

internal fun comparePair(level: Int, rng: Random): Pair<Int, Int> {
    if (rng.nextInt(6) == 0) { val n = rng.nextInt(10, if (level == 1) 21 else 100); return n to n }
    return when (level) {
        1 -> rng.nextInt(10, 21).let { a -> a to (10..20).filter { it != a }.random(rng) }
        2 -> rng.nextInt(1, 9).let { t -> (t * 10 + rng.nextInt(10)) to ((t + rng.nextInt(1, 10 - t)) * 10 + rng.nextInt(10)) }.let { if (rng.nextBoolean()) it else it.second to it.first }
        else -> {
            val a = rng.nextInt(1, 10) * 10 + rng.nextInt(1, 10)
            val swapped = (a % 10) * 10 + a / 10
            if (swapped != a && rng.nextBoolean()) a to swapped else a to (a / 10 * 10 + (0..9).filter { it != a % 10 }.random(rng))
        }
    }
}

@Composable
fun CompareBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("compare", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val pair = remember(round) { comparePair(ladder.level, Random) }
    val (a, b) = pair
    val signs = listOf("<", "=", ">")
    val answer = when { a < b -> 0; a == b -> 1; else -> 2 }
    var solved by remember(round) { mutableStateOf(false) }
    val words = listOf("compare_less", "compare_same", "compare_more")

    LaunchedEffect(round) { delay(350); toys.sayLine(Speech.number(a), Speech.number(b), "compare_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BasicText("$a", style = rounded(72.sp, Palette.ink))
            BasicText(if (solved) signs[answer] else "?", style = rounded(72.sp, Color(0xFFE2553F)))
            BasicText("$b", style = rounded(72.sp, Palette.ink))
        }
        ChoiceRow(
            signs.indices.toList(), answer, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                ladder.endRound()
                toys.sayLine(Speech.number(a), words[answer], Speech.number(b))
                toys.cheer(afterMs = 2400)
                scope.launch { delay(NEXT_ROUND_MS + 2200); round++ }
            },
            onWrong = { picked ->
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 400) { toys.sayLine(Speech.number(a), words[picked], Speech.number(b), if (a / 10 == 1 && b / 10 == 1) "compare_hint_ones" else "compare_hint") }
            },
        ) { i -> BasicText(signs[i], style = rounded(44.sp, Palette.ink)) }
    }
}
