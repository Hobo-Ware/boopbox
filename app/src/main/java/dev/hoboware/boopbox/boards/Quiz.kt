package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.Ladder
import dev.hoboware.boopbox.play.Speech
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.drawStretched
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wobbleOffset
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.min

internal val answerColors = listOf(Color(0xFFF2C14B), Color(0xFF8CC5E8), Color(0xFFF29B9B), Color(0xFFA8D58A))

private val answerTints = answerColors.associateWith(::lit)
private val glowTint = lit(Color(0xFFFFE07A))

internal const val NEXT_ROUND_MS = 1400L

private val cheers = listOf("yay_1", "yay_2", "yay_3", "yay_4")

internal fun Toys.cheer(afterMs: Long = 250L) {
    Prompt.cancelLater()
    sounds.play("chime", volume = 0.6f)
    buzz.play(Feel.HAPPY)
    sounds.say(cheers.random(), interrupt = true, afterMs = afterMs)
}

internal fun Toys.notQuite() {
    sounds.play("bump", volume = 0.5f)
    buzz.play(Feel.SOFT)
}

internal fun Toys.missed(ladder: Ladder) {
    ladder.miss()
    notQuite()
}

internal fun Toys.sayNumber(n: Int, afterMs: Long = 0L) {
    Speech.number(n)?.let { sounds.say(it, interrupt = true, afterMs = afterMs) }
}

internal fun Toys.sayLine(vararg parts: String?) {
    val spoken = parts.filterNotNull()
    Prompt.again = { sounds.say(*spoken.toTypedArray(), gapMs = 90L, interrupt = true) }
    sounds.say(*spoken.toTypedArray(), gapMs = 90L, interrupt = true)
}

@Composable
internal fun AnswerRow(
    options: List<Int>,
    answer: Int,
    solved: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    onRight: () -> Unit,
    onWrong: (Int) -> Unit,
) = ChoiceRow(options, answer, solved, modifier, size, onRight, onWrong) { value ->
    BasicText(value.toString(), style = rounded((size.value * 0.42f).sp, Palette.ink))
}

@Composable
internal fun ChoiceRow(
    options: List<Int>,
    answer: Int,
    solved: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    onRight: () -> Unit,
    onWrong: (Int) -> Unit,
    content: @Composable (Int) -> Unit,
) {
    val latched = remember(options, answer, solved) { booleanArrayOf(false) }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { i, value ->
            AnswerBubble(answerColors[i % answerColors.size], size, glow = solved && value == answer, dim = solved && value != answer, onPick = {
                when {
                    solved || latched[0] -> false
                    value == answer -> { latched[0] = true; onRight(); true }
                    else -> { onWrong(value); false }
                }
            }) { content(value) }
        }
    }
}

@Composable
private fun AnswerBubble(color: Color, size: Dp, glow: Boolean, dim: Boolean, onPick: () -> Boolean, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val wobble = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    val latest by rememberUpdatedState(onPick)
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                translationX = wobbleOffset(wobble.value, 18f, 20f)
                scaleX = pop.value
                scaleY = pop.value
                alpha = if (dim) 0.45f else 1f
            }
            .onEachDown {
                if (latest()) scope.launch { pop.snapTo(1.3f); pop.animateTo(1f, Bouncy) } else scope.wiggle(wobble)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val button = Art["sw_button"] ?: return@Canvas
            drawStretched(button, Rect(center, this.size.minDimension / 2), if (glow) glowTint else answerTints[color], shadow = 0.36f)
        }
        content()
    }
}

internal fun groupSpots(count: Int, area: Rect, perRow: Int = 5, minRows: Int = 1): Pair<List<Offset>, Float> {
    if (count <= 0) return emptyList<Offset>() to 0f
    val cols = min(count, perRow)
    val rows = ceil(count / perRow.toFloat()).toInt()
    val cell = min(area.width / perRow, area.height / maxOf(rows, minRows))
    val startX = area.center.x - cell * cols / 2 + cell / 2
    val startY = area.center.y - cell * rows / 2 + cell / 2
    return List(count) { i -> Offset(startX + (i % perRow) * cell, startY + (i / perRow) * cell) } to cell
}

internal fun DrawScope.drawGroup(image: ImageBitmap, spots: List<Offset>, cell: Float, alpha: (Int) -> Float = { 1f }, scale: (Int) -> Float = { 1f }) {
    spots.forEachIndexed { i, at ->
        val a = alpha(i)
        if (a > 0.01f) drawSprite(image, at, cell * 0.86f * scale(i), alpha = a, shadow = a > 0.9f)
    }
}
