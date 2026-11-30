package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.launch

internal val letterPictures = mapOf(
    'A' to "🍎", 'B' to "🐻", 'C' to "🐱", 'D' to "🐶", 'E' to "🥚", 'F' to "🐟", 'G' to "🍇",
    'H' to "🏠", 'I' to "🍦", 'J' to "🧃", 'K' to "🔑", 'L' to "🦁", 'M' to "🌙", 'N' to "🪺",
    'O' to "🐙", 'P' to "🐷", 'Q' to "👑", 'R' to "🌈", 'S' to "⭐", 'T' to "🌳", 'U' to "☂️",
    'V' to "🎻", 'W' to "🐳", 'X' to "🎄", 'Y' to "🪀", 'Z' to "🦓",
)

internal class EmojiKey(val glyph: String, val word: String, val effect: String)

internal val emojis = listOf(
    EmojiKey("🐶", "dog", "call_dog"), EmojiKey("🐱", "cat", "call_cat"), EmojiKey("🐰", "bunny", "pop_3"),
    EmojiKey("🐻", "bear", "drum_low"), EmojiKey("🐸", "frog", "call_frog"), EmojiKey("🦁", "lion", "call_lion"),
    EmojiKey("🐷", "pig", "call_pig"), EmojiKey("🐮", "cow", "call_cow"), EmojiKey("🐥", "chick", "call_chick"),
    EmojiKey("🐟", "fish", "blow"), EmojiKey("🦋", "butterfly", "swish"), EmojiKey("🐞", "ladybug", "pop_1"),
    EmojiKey("🌈", "rainbow", "chime"), EmojiKey("⭐", "star", "chime"), EmojiKey("🌙", "moon", "swish"),
    EmojiKey("☀️", "sun", "chime"), EmojiKey("🌸", "flower", "plink_8"), EmojiKey("❄️", "snowflake", "plink_10"),
    EmojiKey("🍎", "apple", "pop_2"), EmojiKey("🍌", "banana", "pop_4"), EmojiKey("🍓", "strawberry", "pop_1"),
    EmojiKey("🎈", "balloon", "pop_4"), EmojiKey("🚗", "car", "zip"), EmojiKey("🚂", "train", "whoosh"),
    EmojiKey("❤️", "heart", "heart"), EmojiKey("😀", "smile", "chime"), EmojiKey("😴", "sleepy", "swish"),
    EmojiKey("😮", "wow", "plink_5"), EmojiKey("🥳", "party", "popcorn_1"), EmojiKey("🎵", "music", "xylo_5"),
)

private val keyColors = listOf(
    Color(0xFFE2553F), Color(0xFFEE9A3A), Color(0xFFE9BE3B), Color(0xFF6BA96B),
    Color(0xFF3FA8A0), Color(0xFF5B9BD5), Color(0xFF8E6CC0), Color(0xFFE07AA0),
)

private const val PAGE_SIZE = 6

private class Glyph(val text: String, val picture: String?, val color: Color) {
    val pop = Animatable(0f)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypeBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val glyphs = remember { mutableStateListOf<Glyph>() }
    var page by remember { mutableIntStateOf(0) }
    val paperWiggle = remember { Animatable(0f) }

    fun type(text: String, picture: String?, color: Color, feel: Feel) {
        if (glyphs.size >= PAGE_SIZE) {
            glyphs.clear()
            scope.wiggle(paperWiggle)
        }
        val glyph = Glyph(text, picture, color)
        glyphs.add(glyph)
        scope.launch { glyph.pop.animateTo(1f, Bouncy) }
        toys.sounds.play("tok", volume = 0.5f, rate = 0.9f + (glyphs.size % 4) * 0.08f)
        toys.buzz.play(feel)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer { rotationZ = paperWiggle.value * 1.5f }
                .drawBehind { drawFeltRoundRect(Color(0xFFFFF8EC), androidx.compose.ui.geometry.Offset.Zero, size, 28.dp.toPx(), 0.5f) }
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            glyphs.forEach { glyph -> GlyphView(glyph) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tab("ABC", page == 0, Modifier.weight(1f)) { page = 0; toys.buzz.play(Feel.TAP) }
            Tab("😀", page == 1, Modifier.weight(1f)) { page = 1; toys.buzz.play(Feel.TAP) }
        }
        Spacer(Modifier.height(8.dp))
        val keys = if (page == 0) letterPictures.keys.map { it.toString() } else emojis.map { it.glyph }
        keys.chunked(6).forEachIndexed { row, six ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                six.forEachIndexed { col, key ->
                    val color = keyColors[(row * 6 + col) % keyColors.size]
                    Key(key, color, isLetter = page == 0) {
                        if (page == 0) {
                            type(key, letterPictures[key[0]], color, Feel.TAP)
                            toys.sounds.say("letter_${key.lowercase()}")
                        } else {
                            type(key, null, color, Feel.POP)
                            val emoji = emojis.first { it.glyph == key }
                            if (emoji.effect.startsWith("call_")) {
                                toys.sounds.call(emoji.effect, volume = 0.8f)
                                toys.sounds.say("emoji_${emoji.word}", interrupt = true, afterMs = toys.sounds.lengthOf(emoji.effect) + 150)
                            } else {
                                toys.sounds.play(emoji.effect, volume = 0.6f)
                                toys.sounds.say("emoji_${emoji.word}", afterMs = 120)
                            }
                        }
                    }
                }
                repeat(6 - six.size) { Box(Modifier.size(54.dp)) }
            }
        }
    }
}

@Composable
private fun GlyphView(glyph: Glyph) {
    Column(
        Modifier.graphicsLayer {
            val p = glyph.pop.value
            scaleX = p
            scaleY = p
            translationY = (1f - p) * 40f
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (glyph.picture == null) {
            BasicText(glyph.text, style = TextStyle(fontSize = 72.sp))
        } else {
            BasicText(glyph.text, style = rounded(88.sp, glyph.color))
            BasicText(glyph.picture, style = TextStyle(fontSize = 34.sp))
        }
    }
}

@Composable
private fun Key(text: String, color: Color, isLetter: Boolean, onPress: () -> Unit) {
    val wiggle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(54.dp)
            .graphicsLayer { rotationZ = wiggle.value * 10f }
            .drawBehind { drawFeltCircle(if (isLetter) color else Color(0xFFFFF8EC), size.minDimension / 2f, center) }
            .onEachDown(text) {
                scope.wiggle(wiggle)
                onPress()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isLetter) BasicText(text, style = rounded(28.sp, Color.White)) else BasicText(text, style = TextStyle(fontSize = 28.sp))
    }
}

@Composable
private fun Tab(text: String, selected: Boolean, modifier: Modifier, onPress: () -> Unit) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(if (selected) Color(0xFF3FA8A0) else Color(0xFFFFF8EC))
            .onEachDown { onPress() },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = if (text == "ABC") rounded(24.sp, if (selected) Color.White else Color(0xFF3E2A22)) else TextStyle(fontSize = 26.sp))
    }
}
