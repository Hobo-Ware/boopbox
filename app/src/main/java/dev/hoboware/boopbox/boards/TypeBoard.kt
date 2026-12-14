package dev.hoboware.boopbox.boards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.Climb
import kotlinx.coroutines.delay
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.play.SchoolWords
import dev.hoboware.boopbox.play.Art
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import dev.hoboware.boopbox.play.Language
import kotlinx.coroutines.launch
import kotlin.random.Random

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

private const val LETTERS_IN_WORD = 3

internal data class TypeCard(val word: String, val picture: String? = null, val small: Boolean = false, val glows: Boolean = false, val isName: Boolean = false) {
    val keys get() = word.map { it.toString() }
    fun shown(i: Int) = if (small) keys[i].lowercase() else keys[i]
}

internal fun spellable(word: String, glyphs: List<String>) = word.isNotEmpty() && word.all { it.toString() in glyphs }

internal fun shortWords(language: Language): Map<String, String> {
    val glyphs = language.letters.map { it.glyph }
    return SchoolWords.words[language.id].orEmpty()
        .mapValues { (_, word) -> word.uppercase() }
        .filterValues { it.length == LETTERS_IN_WORD && spellable(it, glyphs) }
}

internal fun typeCard(level: Int, language: Language, name: String, previous: String?, rng: Random): TypeCard {
    val glyphs = language.letters.map { it.glyph }
    fun letter(small: Boolean, glows: Boolean) = TypeCard(
        glyphs.filter { it != previous && (!small || it.lowercase() != it) }.random(rng), small = small, glows = glows,
    )
    fun word(glows: Boolean): TypeCard {
        val (picture, word) = shortWords(language).entries.filter { it.value != previous }.random(rng)
        return TypeCard(word, picture, glows = glows)
    }
    return when (level) {
        2 -> letter(small = false, glows = true)
        3 -> letter(small = false, glows = false)
        4 -> word(glows = true)
        5 -> word(glows = false)
        6 -> letter(small = true, glows = false)
        else -> if (spellable(name, glyphs)) TypeCard(name, isName = true) else word(glows = false)
    }
}

internal fun typeOutcome(misses: Int) = when (misses) {
    0, 1 -> Outcome.GOOD
    2, 3 -> Outcome.OKAY
    else -> Outcome.ROUGH
}

private const val CARD_DONE_MS = 2_400L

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
    val climber = rememberClimber(Climb.TYPE)
    var card by remember { mutableStateOf<TypeCard?>(null) }
    var typed by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var cheering by remember { mutableStateOf(false) }
    val invite = rememberInvite(enabled = climber.level > 1, ready = { page == 0 && !cheering }) {
        card = typeCard(climber.level, Language.of(toys.prefs.language), toys.prefs.childName, card?.word, Random)
        typed = 0
        misses = 0
        glyphs.clear()
    }
    val shownCard = card?.takeIf { page == 0 && (invite.open || cheering) }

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
        if (glyphs.size == PAGE_SIZE && climber.level == 1) climber.finish(Outcome.GOOD)
    }

    fun finishCard(done: TypeCard) {
        cheering = true
        invite.close()
        toys.sounds.play("chime", volume = 0.6f)
        listOf("noun_${done.picture}", "animal_${done.picture}").firstOrNull { toys.sounds.has(it) }?.let { toys.sounds.say(it, afterMs = 700) }
        toys.cheer(afterMs = 1200)
        scope.launch {
            delay(CARD_DONE_MS)
            climber.finish(typeOutcome(misses))
            cheering = false
        }
    }

    fun pressOnCard(asked: TypeCard, key: String) {
        toys.sounds.play("tok", volume = 0.5f)
        toys.buzz.play(Feel.TAP)
        if (cheering) return
        invite.moved()
        if (key != asked.keys.getOrNull(typed)) {
            misses++
            return
        }
        typed++
        scope.wiggle(paperWiggle)
        if (typed == asked.keys.size) finishCard(asked)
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
            if (shownCard == null) glyphs.forEach { glyph -> GlyphView(glyph) } else CardView(shownCard, typed)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tab(if (Language.current == Language.RU) "АБВ" else "ABC", page == 0, Modifier.weight(1f)) { page = 0; toys.buzz.play(Feel.TAP) }
            Tab("😀", page == 1, Modifier.weight(1f)) { page = 1; toys.buzz.play(Feel.TAP) }
        }
        Spacer(Modifier.height(8.dp))
        val letters = Language.of(toys.prefs.language).letters
        val keys = if (page == 0) letters.map { it.glyph } else emojis.map { it.glyph }
        val glowing = shownCard?.takeIf { it.glows }?.keys?.getOrNull(typed)
        keys.chunked(6).forEachIndexed { row, six ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                six.forEachIndexed { col, key ->
                    val color = keyColors[(row * 6 + col) % keyColors.size]
                    Key(key, color, isLetter = page == 0, glow = page == 0 && key == glowing) {
                        if (page == 0) {
                            val letter = letters.first { it.glyph == key }
                            val asked = card?.takeIf { invite.open || cheering }
                            if (asked == null) type(key, letter.picture, color, Feel.TAP) else pressOnCard(asked, key)
                            toys.sounds.say("letter_${letter.key}")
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

private val paleInk = Color(0xFFD9C7AE)
private val typedInk = Color(0xFFE2553F)

@Composable
private fun CardView(card: TypeCard, typed: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val picture = card.picture ?: "heart".takeIf { card.isName }
        picture?.let { name ->
            Canvas(Modifier.size(120.dp)) { Art[name]?.let { drawSprite(it, center, size.minDimension, shadow = false) } }
        }
        val size = when (card.keys.size) {
            1 -> 150.sp
            in 2..4 -> 84.sp
            else -> 46.sp
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            card.keys.indices.forEach { i -> BasicText(card.shown(i), style = rounded(size, if (i < typed) typedInk else paleInk)) }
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
private fun Key(text: String, color: Color, isLetter: Boolean, glow: Boolean, onPress: () -> Unit) {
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
        if (glow) KeyGlow()
        if (isLetter) BasicText(text, style = rounded(28.sp, Color.White)) else BasicText(text, style = TextStyle(fontSize = 28.sp))
    }
}

@Composable
private fun KeyGlow() {
    val pulse by rememberInfiniteTransition(label = "keyGlow").animateFloat(
        0.3f, 0.9f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "keyGlow",
    )
    Canvas(Modifier.size(54.dp)) {
        drawCircle(Color(0xFFFFD84D).copy(alpha = pulse), size.minDimension * 0.66f, center, style = Stroke(5.dp.toPx()))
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
