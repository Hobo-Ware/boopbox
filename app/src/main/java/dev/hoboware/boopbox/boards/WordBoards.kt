package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Words
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface Cue {
    data class Picture(val id: String, val say: String? = null) : Cue
    data class Glyph(val text: String) : Cue
    data class Word(val text: String, val say: String? = null) : Cue
    data class Feeling(val feeling: dev.hoboware.boopbox.boards.Feeling) : Cue
}

class PictureTask(
    val shown: Cue,
    val prompt: List<String>,
    val options: List<Cue>,
    val answer: Int,
    val hint: String,
    val hints: Map<Cue, String> = emptyMap(),
) {
    fun hintFor(picked: Int) = hints[options[picked]] ?: hint
}

internal fun noun(id: String) = "noun_$id"

private fun <T> pickOthers(pool: List<T>, exclude: Set<T>, count: Int, rng: Random) =
    pool.filter { it !in exclude }.distinct().shuffled(rng).take(count)

private fun Cue.word(): String? = when (this) {
    is Cue.Picture -> say ?: noun(id)
    is Cue.Feeling -> "word_${feeling.id}"
    is Cue.Word -> say
    is Cue.Glyph -> null
}

internal fun pictureTask(
    shown: Cue,
    prompt: List<String>,
    answer: Cue,
    others: List<Cue>,
    hint: String,
    rng: Random,
    hints: Map<Cue, String> = emptyMap(),
): PictureTask {
    val options = (others + answer).shuffled(rng)
    return PictureTask(shown, prompt, options, options.indexOf(answer), hint, hints)
}

private fun otherPictures(level: Int, pool: List<String>, picked: Set<String>, lookalikes: List<String>, rng: Random): List<String> {
    val trap = if (level >= 3) lookalikes.shuffled(rng).take(1) else emptyList()
    return trap + pickOthers(pool, picked + trap, (if (level >= 2) 3 else 2) - trap.size, rng)
}

private fun startsLike(lang: String, word: String) = Words.firstSounds.getValue(lang).values.firstOrNull { word in it }.orEmpty()

private fun rhymesWith(lang: String, word: String) = Words.rhymes.getValue(lang).firstOrNull { word in it }.orEmpty()

private fun tooClose(a: Collection<String>, b: Collection<String>, near: List<Pair<String, String>>) =
    near.any { (x, y) -> (x in a && y in b) || (y in a && x in b) }

internal fun rhymeTask(lang: String, level: Int, rng: Random): PictureTask {
    val groups = Words.rhymes.getValue(lang)
    val near = Words.nearRhymes[lang].orEmpty()
    val chosen = groups.random(rng)
    val group = chosen.shuffled(rng)
    val pool = groups.filter { it != chosen && !tooClose(chosen, it, near) }.flatten()
    val sameStart = startsLike(lang, group[0]).filter { it in pool }
    val others = otherPictures(level, pool, group.toSet(), sameStart, rng)
    val hints = others.filter { it in sameStart }.associate { Cue.Picture(it) as Cue to "rhyme_hint_start" }
    return pictureTask(Cue.Picture(group[0]), listOf("rhyme_q", noun(group[0])), Cue.Picture(group[1]), others.map { Cue.Picture(it) }, "rhyme_hint", rng, hints)
}

internal fun firstSoundTask(lang: String, level: Int, rng: Random): PictureTask {
    val sounds = Words.firstSounds.getValue(lang)
    val near = Words.nearSounds[lang].orEmpty()
    val sound = sounds.keys.random(rng)
    val words = sounds.getValue(sound).shuffled(rng)
    val pool = sounds.filter { (k, _) -> k != sound && !tooClose(listOf(sound), listOf(k), near) }.values.flatten()
    val sameEnd = rhymesWith(lang, words[0]).filter { it in pool }
    val others = otherPictures(level, pool, words.toSet(), sameEnd, rng)
    val hints = others.filter { it in sameEnd }.associate { Cue.Picture(it) as Cue to "sound_hint_end" }
    return pictureTask(Cue.Picture(words[0]), listOf("first_sound_q", noun(words[0])), Cue.Picture(words[1]), others.map { Cue.Picture(it) }, "sound_hint", rng, hints)
}

private val letterSoundIds = mapOf("с" to "s", "ш" to "sh", "з" to "z", "ș" to "sh", "ч" to "ch")

private fun soundOf(glyph: String) = glyph.lowercase().let { letterSoundIds[it] ?: it }

internal fun letterTask(language: Language, level: Int, rng: Random): PictureTask {
    val all = Words.letterSounds.getValue(language.id)
    val taught = all.take(when (level) { 1 -> 4; 2 -> 8; else -> all.size })
    val (glyph, id) = taught.random(rng)
    val near = Words.nearSounds[language.id].orEmpty()
    val pool = all.filter { it.first != glyph && !tooClose(listOf(soundOf(glyph)), listOf(soundOf(it.first)), near) }
    val others = pickOthers(pool.map { it.second }, setOf(id), if (level >= 2) 3 else 2, rng)
    val key = language.letters.firstOrNull { it.glyph == glyph }?.key ?: glyph.lowercase()
    return pictureTask(Cue.Glyph(glyph), listOf("lettersound_q", "lsound_$key", "letter_find"), Cue.Picture(id), others.map { Cue.Picture(it) }, "letter_hint", rng)
}

private val waterHomes = setOf("fishbowl", "pond")

private val changingBabies = setOf("butterfly", "frog")

private val alikeFeelings = listOf(
    setOf(Feeling.SAD, Feeling.GRUMPY),
    setOf(Feeling.HAPPY, Feeling.SILLY),
    setOf(Feeling.HAPPY, Feeling.SURPRISED),
)

internal fun feelsAlike(a: Feeling, b: Feeling) = alikeFeelings.any { a in it && b in it }

internal fun homeTask(level: Int, rng: Random): PictureTask {
    val babies = level >= 2 && rng.nextBoolean()
    val pairs = if (babies) Words.babies else Words.homes
    val (who, answer) = pairs.random(rng)
    val sameKind = waterHomes.takeIf { answer in it }.orEmpty() + answer
    val others = pickOthers(pairs.map { it.second }, sameKind, if (level >= 3) 3 else 2, rng)
    return pictureTask(
        Cue.Picture(who), listOf(if (babies) "baby_q" else "home_q"), Cue.Picture(answer), others.map { Cue.Picture(it) },
        when {
            !babies -> "home_hint"
            answer in changingBabies -> "baby_hint_change"
            else -> "baby_hint"
        },
        rng,
    )
}

internal fun situationTask(level: Int, rng: Random): PictureTask {
    val situation = Words.situations.random(rng)
    val feeling = Feeling.entries.first { it.id == situation.feeling }
    val others = Feeling.entries.filter { it != feeling && !feelsAlike(it, feeling) }.shuffled(rng).take(if (level >= 2) 3 else 2)
    return pictureTask(Cue.Picture("sit_${situation.id}"), listOf("sit_${situation.id}"), Cue.Feeling(feeling), others.map { Cue.Feeling(it) }, "feel_hint", rng)
}

@Composable
internal fun CueView(cue: Cue, modifier: Modifier, card: Boolean = true) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (card) drawFeltRoundRect(Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.16f)
            when (cue) {
                is Cue.Picture -> Art[cue.id]?.let { drawSprite(it, center, size.minDimension * 0.84f) }
                is Cue.Feeling -> drawFeelingFace(cue.feeling, center, size.minDimension * 0.74f, 0f)
                is Cue.Glyph, is Cue.Word -> Unit
            }
        }
        if (cue is Cue.Glyph) BasicText(cue.text, style = rounded(96.sp, Palette.ink))
        if (cue is Cue.Word) BasicText(cue.text, style = rounded(if (card) 60.sp else 26.sp, Palette.ink), maxLines = 1)
    }
}

@Composable
fun PictureQuizBoard(game: String, make: (level: Int) -> PictureTask) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder(game, top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val task = remember(round, toys.prefs.language) { make(ladder.level) }
    var solved by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round, toys.prefs.language) { delay(350); toys.sayLine(*task.prompt.toTypedArray()) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CueView(
                task.shown,
                Modifier.size(220.dp).onEachDown(round) { toys.sayLine(*task.prompt.toTypedArray()) },
            )
        }
        ChoiceRow(
            task.options.indices.toList(), task.answer, solved,
            modifier = Modifier.padding(bottom = 18.dp),
            size = if (task.options.size > 3) 84.dp else 104.dp,
            onRight = {
                solved = true
                ladder.endRound()
                task.options[task.answer].word()?.let { toys.sounds.say(it, interrupt = true) }
                toys.cheer(afterMs = 900)
                scope.launch { delay(NEXT_ROUND_MS + 500); round++ }
            },
            onWrong = { picked ->
                toys.missed(ladder)
                task.options[picked].word()?.let { toys.sounds.say(it, interrupt = true) }
                Prompt.later(scope, 1100) { toys.sayLine(task.hintFor(picked), *task.prompt.toTypedArray()) }
            },
        ) { i -> CueView(task.options[i], Modifier.fillMaxSize().padding(8.dp), card = false) }
    }
}

@Composable
fun RhymeBoard() {
    val toys = LocalToys.current
    PictureQuizBoard("rhyme") { rhymeTask(toys.prefs.language, it, Random) }
}

@Composable
fun FirstSoundBoard() {
    val toys = LocalToys.current
    PictureQuizBoard("firstsound") { firstSoundTask(toys.prefs.language, it, Random) }
}

@Composable
fun LetterSoundBoard() {
    val toys = LocalToys.current
    PictureQuizBoard("lettersound") { letterTask(Language.of(toys.prefs.language), it, Random) }
}

@Composable
fun HomesBoard() = PictureQuizBoard("homes") { homeTask(it, Random) }

@Composable
fun SituationsBoard() = PictureQuizBoard("situations") { situationTask(it, Random) }
