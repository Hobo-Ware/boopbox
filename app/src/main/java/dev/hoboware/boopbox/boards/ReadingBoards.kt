package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.SchoolWords
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.Palette
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rounded
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal fun segment(word: String, tiles: List<String>): List<String> {
    val lower = word.lowercase()
    val out = mutableListOf<String>()
    var i = 0
    while (i < lower.length) {
        val tile = tiles.filter { lower.startsWith(it, i) }.maxByOrNull { it.length } ?: lower[i].toString()
        out += tile
        i += tile.length
    }
    return out
}

class ChainStep(val from: List<String>, val to: List<String>, val slot: Int)

internal fun chainStep(lang: String, chain: List<String>, step: Int): ChainStep? {
    val tiles = SchoolWords.tiles.getValue(lang)
    val words = SchoolWords.words.getValue(lang)
    val from = segment(words.getValue(chain[step - 1]), tiles)
    val to = segment(words.getValue(chain[step]), tiles)
    if (from.size != to.size) return null
    val changed = from.indices.filter { from[it] != to[it] }
    return if (changed.size == 1) ChainStep(from, to, changed[0]) else null
}

internal fun tileChoices(right: String, wrong: String, lang: String, rng: Random): List<String> {
    val pool = SchoolWords.tiles.getValue(lang).filter { it != right && it != wrong && it.length == right.length }
    return (pool.shuffled(rng).take(2) + right).shuffled(rng)
}

internal fun soundOutTask(lang: String, level: Int, rng: Random): PictureTask {
    val ids = SchoolWords.decodable.getValue(lang)
    val words = SchoolWords.words.getValue(lang)
    val tiles = SchoolWords.tiles.getValue(lang)
    val taught = ids.take(maxOf(6, ids.size * level / 3))
    val id = taught.random(rng)
    val target = segment(words.getValue(id), tiles)
    fun alike(other: String): Boolean {
        val o = segment(words.getValue(other), tiles)
        return o.first() == target.first() || o.takeLast(2) == target.takeLast(2)
    }
    val count = if (level >= 2) 3 else 2
    val traps = ids.filter { it != id && alike(it) }.shuffled(rng).take(count)
    val others = traps + ids.filter { it != id && it !in traps }.shuffled(rng).take(count - traps.size)
    return pictureTask(
        Cue.Word(SchoolWords.words.getValue(lang).getValue(id)), listOf("sound_out_q"),
        Cue.Picture(id, say = "sw_$id"), others.map { Cue.Picture(it, say = "sw_$it") }, "sound_out_hint", rng,
    )
}

internal fun trickyTask(lang: String, level: Int, rng: Random): PictureTask {
    val words = SchoolWords.tricky.getValue(lang)
    val keys = SchoolWords.readKeys.getValue(lang)
    val shown = words.take(when (level) { 1 -> 5; 2 -> 10; else -> words.size })
    val word = shown.random(rng)
    val others = words.filter { it != word }.shuffled(rng).take(if (level >= 2) 3 else 2)
    return pictureTask(
        Cue.Glyph("?"), listOf("tricky_q", keys.getValue(word)),
        Cue.Word(word, keys[word]), others.map { Cue.Word(it, keys[it]) }, "read_hint_word", rng,
    )
}

internal fun sentenceFor(lang: String, level: Int, rng: Random): Int {
    val all = SchoolWords.sentences.getValue(lang)
    return all.indices.filter { all[it].level == level }.ifEmpty { all.indices.toList() }.random(rng)
}

internal fun feelingRound(rng: Random): Pair<String, List<String>> {
    val id = SchoolWords.feelings.random(rng)
    val alike = SchoolWords.nearFeelings.filter { id in it.toList() }.flatMap { it.toList() }.toSet()
    val others = SchoolWords.feelings.filter { it != id && it !in alike }.shuffled(rng).take(2)
    return id to (others + id).shuffled(rng)
}

private val upsetFeelings = setOf("frustrated", "worried", "nervous", "disappointed")

@Composable
fun SoundItOutBoard() {
    val toys = LocalToys.current
    PictureQuizBoard("soundout") { soundOutTask(toys.prefs.language, it, Random) }
}

@Composable
fun TrickyWordsBoard() {
    val toys = LocalToys.current
    PictureQuizBoard("tricky") { trickyTask(toys.prefs.language, it, Random) }
}

@Composable
private fun Tile(text: String, glow: Boolean, modifier: Modifier = Modifier, side: Dp = 64.dp) {
    Box(modifier.size(side), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawFeltRoundRect(if (glow) Color(0xFFFFE07A) else Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.22f)
        }
        BasicText(text, style = rounded(36.sp * (side / 64.dp), Palette.ink))
    }
}

internal fun builderTileSize(count: Int): Dp = minOf(64.dp, 320.dp / count - 6.dp)

@Composable
fun WordChainBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val lang = toys.prefs.language
    val ladder = rememberLadder("chain", top = 2) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val chain = remember(round, lang) { SchoolWords.chains.getValue(lang).random(Random) }
    var step by remember(round, lang) { mutableIntStateOf(1) }
    val task = remember(round, chain, step) { chainStep(lang, chain, step) }
    val options = remember(round, task) { task?.let { tileChoices(it.to[it.slot], it.from[it.slot], lang, Random) }.orEmpty() }
    var solved by remember(round, task) { mutableStateOf(false) }

    LaunchedEffect(round, task) {
        if (task == null) { round++; return@LaunchedEffect }
        delay(350)
        if (step == 1) toys.sayLine("sw_${chain[0]}", "chain_q", "sw_${chain[step]}") else toys.sayLine("chain_q", "sw_${chain[step]}")
    }
    if (task == null) return

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CueView(Cue.Picture(chain[step]), Modifier.size(200.dp).onEachDown(task) { toys.sayLine("chain_q", "sw_${chain[step]}") })
        }
        Row(Modifier.padding(bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shown = if (solved) task.to else task.from
            shown.forEachIndexed { i, t -> Tile(t, glow = (ladder.level == 1 || solved) && i == task.slot) }
        }
        ChoiceRow(
            options.indices.toList(), options.indexOf(task.to[task.slot]), solved,
            modifier = Modifier.padding(bottom = 18.dp),
            onRight = {
                solved = true
                toys.sounds.say("sw_${chain[step]}", interrupt = true)
                if (step == chain.lastIndex) {
                    ladder.endRound()
                    toys.cheer(afterMs = 900)
                    scope.launch { delay(NEXT_ROUND_MS + 600); round++ }
                } else {
                    toys.sounds.play("chime", volume = 0.4f)
                    scope.launch { delay(1600); step++ }
                }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 500) { toys.sayLine("chain_hint") }
            },
        ) { i -> BasicText(options[i], style = rounded(40.sp, Palette.ink)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadAlong(text: String, lang: String, lit: Boolean, modifier: Modifier = Modifier) {
    val toys = LocalToys.current
    val keys = SchoolWords.readKeys.getValue(lang)
    FlowRow(modifier, horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        text.split(" ").forEach { raw ->
            val token = raw.trim('.', ',', '!', '?', '«', '»').let { if (lang == "en" && it == "I") it else it.lowercase() }
            Box(
                Modifier.padding(horizontal = 4.dp).onEachDown(raw) {
                    keys[token]?.let { toys.sounds.say(it, interrupt = true) }
                    toys.buzz.play(Feel.TAP)
                },
            ) {
                Canvas(Modifier.matchParentSize()) {
                    drawFeltRoundRect(if (lit) Color(0xFFFFF1B8) else Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.3f)
                }
                BasicText(raw, style = rounded(34.sp, Palette.ink), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
fun ReadMatchBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val lang = toys.prefs.language
    val ladder = rememberLadder("readmatch", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val n = remember(round, lang) { sentenceFor(lang, ladder.level, Random) }
    val sentence = SchoolWords.sentences.getValue(lang)[n]
    val options = remember(round, lang) { (sentence.distractors + sentence.match).shuffled(Random) }
    var solved by remember(round, lang) { mutableStateOf(false) }

    LaunchedEffect(round, lang) { delay(350); toys.sayLine("read_q") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
            ReadAlong(sentence.text, lang, lit = solved, modifier = Modifier.fillMaxWidth())
        }
        ChoiceRow(
            options.indices.toList(), options.indexOf(sentence.match), solved,
            modifier = Modifier.padding(bottom = 18.dp),
            size = 104.dp,
            onRight = {
                solved = true
                ladder.endRound()
                toys.sounds.say("sent_$n", interrupt = true)
                toys.cheer(afterMs = 2400)
                scope.launch { delay(NEXT_ROUND_MS + 2400); round++ }
            },
            onWrong = {
                ladder.miss()
                toys.notQuite()
                Prompt.later(scope, 500) { toys.sayLine("read_hint") }
            },
        ) { i -> CueView(Cue.Picture(options[i]), Modifier.fillMaxSize().padding(6.dp), card = false) }
    }
}

@Composable
private fun OrderPictures(ids: List<String>, key: Any, hint: String, onDone: () -> Unit, say: (String) -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val shuffled = remember(key) { ids.shuffled(Random).let { if (it == ids && ids.size > 1) it.reversed() else it } }
    val placed = remember(key) { mutableStateListOf<String>() }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            ids.indices.forEach { i ->
                Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) { drawFeltRoundRect(Color(0x223E2A22), Offset.Zero, size, size.minDimension * 0.18f) }
                    placed.getOrNull(i)?.let { CueView(Cue.Picture(it), Modifier.fillMaxSize().padding(4.dp), card = false) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            shuffled.forEach { id ->
                val used = id in placed
                Box(
                    Modifier.size(if (ids.size > 3) 84.dp else 104.dp).testTag("order_$id").onEachDown(key to used) {
                        if (used) return@onEachDown
                        if (id == ids[placed.size]) {
                            placed += id
                            say(id)
                            toys.buzz.play(Feel.TAP)
                            if (placed.size == ids.size) onDone()
                        } else {
                            toys.notQuite()
                            Prompt.later(scope, 400) { toys.sayLine(hint) }
                        }
                    },
                ) { if (!used) CueView(Cue.Picture(id), Modifier.fillMaxSize()) }
            }
        }
    }
}

@Composable
fun LifeCycleBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    val cycle = remember(round) { SchoolWords.lifeCycles.values.toList()[round % SchoolWords.lifeCycles.size] }

    LaunchedEffect(round) { delay(350); toys.sayLine("cycle_first_q") }

    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 80.dp), contentAlignment = Alignment.Center) {
        OrderPictures(cycle, round, "cycle_hint", onDone = {
            toys.cheer(afterMs = 900)
            scope.launch { delay(NEXT_ROUND_MS + 900); round++ }
        }) { toys.sounds.say(noun(it), interrupt = true) }
    }
}

@Composable
fun StoryBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val lang = toys.prefs.language
    var round by remember { mutableIntStateOf(0) }
    val stories = SchoolWords.stories.getValue(lang)
    val story = stories[round % stories.size]
    var line by remember(round, lang) { mutableIntStateOf(-1) }
    var ordering by remember(round, lang) { mutableStateOf(false) }

    LaunchedEffect(round, lang) {
        delay(350)
        toys.sayLine("story_listen")
        delay(2600)
        story.lines.indices.forEach { i ->
            line = i
            toys.sounds.say("story_${story.id}_$i", interrupt = true)
            delay(toys.sounds.lengthOf("story_${story.id}_$i").coerceAtLeast(1500L) + 600L)
        }
        line = -1
        toys.sayLine("story_q")
        delay(6000)
        ordering = true
        toys.sayLine("cycle_first_q")
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(top = 64.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            story.lines.forEachIndexed { i, text -> ReadAlong(text, lang, lit = i == line, modifier = Modifier.fillMaxWidth()) }
        }
        if (ordering) {
            OrderPictures(story.pictures, round, "cycle_first_q", onDone = {
                toys.cheer(afterMs = 600)
                scope.launch { delay(NEXT_ROUND_MS + 900); round++ }
            }) { }
        } else {
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                remember(round, lang) { story.pictures.shuffled(Random) }.forEach { CueView(Cue.Picture(it), Modifier.size(104.dp)) }
            }
        }
        Box(Modifier.height(18.dp))
    }
}

@Composable
fun SinkFloatBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    val item = remember(round) { SchoolWords.sinkFloat.random(Random) }
    var guess by remember(round) { mutableStateOf<Boolean?>(null) }
    val drop = remember(round) { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(round) { delay(350); toys.sayLine(noun(item.first), "sink_q") }

    fun pick(floats: Boolean) {
        if (guess != null) return
        guess = floats
        toys.buzz.play(Feel.TAP)
        scope.launch {
            drop.animateTo(if (item.second) 0.5f else 1f, androidx.compose.animation.core.tween(if (item.second) 700 else 1300))
            toys.sounds.say(if (item.second) "floats" else "sinks", interrupt = true)
            if (floats == item.second) {
                toys.cheer(afterMs = 1100)
            } else {
                toys.notQuite()
                delay(1300)
                toys.sayLine(if (item.second) "sink_hint_light" else "sink_hint_metal")
                delay(3200)
            }
            delay(NEXT_ROUND_MS + 1000)
            round++
        }
    }

    val picture = Art[item.first]
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth().padding(top = 56.dp)) {
            val tankTop = size.height * 0.42f
            drawFeltRoundRect(Color(0xFF8CC5E8), Offset(size.width * 0.1f, tankTop), androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height - tankTop), size.width * 0.06f)
            val s = minOf(size.width * 0.32f, size.height * 0.3f)
            val y = s / 2 + (size.height - s / 2 - s / 2) * drop.value
            val floatY = tankTop
            val at = if (item.second && drop.value >= 0.5f) floatY else y
            picture?.let { drawSprite(it, Offset(size.width / 2, at), s) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            SinkKey("floats", floats = true, dim = guess == false) { pick(true) }
            SinkKey("sinks", floats = false, dim = guess == true) { pick(false) }
        }
    }
}

@Composable
private fun SinkKey(line: String, floats: Boolean, dim: Boolean, onTap: () -> Unit) {
    val toys = LocalToys.current
    Box(Modifier.size(120.dp).testTag("sink_$line").onEachDown { onTap() }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawFeltRoundRect(if (dim) Color(0xFFE6DCCB) else Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.24f)
            val w = size.width
            drawFeltRoundRect(Color(0xFF8CC5E8), Offset(w * 0.15f, w * 0.45f), androidx.compose.ui.geometry.Size(w * 0.7f, w * 0.42f), w * 0.08f)
            val y = if (floats) w * 0.4f else w * 0.76f
            drawFeltCircle(Color(0xFFE2553F), w * 0.1f, Offset(w / 2, y))
        }
    }
}

@Composable
fun SchoolFeelingsBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val lang = toys.prefs.language
    var round by remember { mutableIntStateOf(0) }
    val task = remember(round) { feelingRound(Random) }
    var solved by remember(round) { mutableStateOf(false) }
    var calming by remember(round) { mutableStateOf(false) }
    var calmed by remember(round) { mutableStateOf(false) }
    val words = SchoolWords.feelingWords.getValue(lang)

    LaunchedEffect(round) { delay(350); toys.sayLine("feel_${task.first}", *task.second.map { "word_$it" }.toTypedArray()) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CueView(Cue.Picture("feel_${task.first}"), Modifier.size(220.dp).onEachDown(round) { toys.sayLine("feel_${task.first}") })
        }
        if (calming) {
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                SchoolWords.calm.forEach { id ->
                    CueView(
                        Cue.Picture("calm_$id"),
                        Modifier.size(84.dp).testTag("calm_$id").onEachDown(round) {
                            if (calmed) return@onEachDown
                            calmed = true
                            toys.sayLine("calm_$id", "calm_try")
                            scope.launch { delay(6000); round++ }
                        },
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                task.second.forEach { id ->
                    val glow = solved && id == task.first
                    Box(
                        Modifier.fillMaxWidth().height(64.dp).testTag("feel_$id").onEachDown(round) {
                            if (solved) return@onEachDown
                            toys.sounds.say("word_$id", interrupt = true)
                            if (id == task.first) {
                                solved = true
                                toys.cheer(afterMs = 1200)
                                scope.launch {
                                    delay(NEXT_ROUND_MS + 1200)
                                    if (task.first in upsetFeelings) { calming = true; toys.sayLine("calm_q") } else round++
                                }
                            } else {
                                toys.notQuite()
                                Prompt.later(scope, 1000) { toys.sayLine(if (task.first == "mixed") "feel_mixed_hint" else "feel_hint_school") }
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawFeltRoundRect(if (glow) Color(0xFFFFE07A) else Color(0xFFFFFAF2), Offset.Zero, size, size.minDimension * 0.4f) }
                        BasicText(words.getValue(id), style = rounded(if (words.getValue(id).length > 14) 24.sp else 30.sp, Palette.ink), maxLines = 1)
                    }
                }
            }
        }
    }
}

internal fun builderWords(lang: String, level: Int): List<String> {
    val words = SchoolWords.words.getValue(lang)
    val tiles = SchoolWords.tiles.getValue(lang)
    val ids = SchoolWords.decodable.getValue(lang)
    val fit = ids.filter { segment(words.getValue(it), tiles).size <= level + 2 }
    return fit.ifEmpty { ids.sortedBy { segment(words.getValue(it), tiles).size }.take(6) }
}

internal fun builderBank(target: List<String>, lang: String, rng: Random): List<String> {
    val extra = SchoolWords.tiles.getValue(lang).filter { it !in target && it.length == 1 }.shuffled(rng).take(if (target.size >= 5) 1 else 2)
    return (target + extra).shuffled(rng)
}

@Composable
fun WordBuilderBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val lang = toys.prefs.language
    val ladder = rememberLadder("builder", top = 3) { 1 }
    var round by remember { mutableIntStateOf(0) }
    val id = remember(round, lang) { builderWords(lang, ladder.level).random(Random) }
    val target = remember(round, id) { segment(SchoolWords.words.getValue(lang).getValue(id), SchoolWords.tiles.getValue(lang)) }
    val bank = remember(round, id) { builderBank(target, lang, Random) }
    val used = remember(round, id) { mutableStateListOf<Int>() }
    val placed = used.size
    var done by remember(round, id) { mutableStateOf(false) }

    LaunchedEffect(round, id) { delay(350); toys.sayLine("build_q", "sw_$id") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CueView(Cue.Picture(id), Modifier.size(200.dp).onEachDown(id) { toys.sayLine("build_q", "sw_$id") })
        }
        val tile = builderTileSize(bank.size)
        Row(Modifier.padding(bottom = 28.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            target.indices.forEach { i -> Tile(if (i < placed) target[i] else "", glow = done || i == placed, side = tile) }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            bank.forEachIndexed { i, letters ->
                Box(
                    Modifier.size(tile).testTag("build_$i").onEachDown(round to i) {
                        if (done || i in used) return@onEachDown
                        if (letters == target[placed]) {
                            used += i
                            toys.buzz.play(Feel.TAP)
                            toys.sounds.play("pop_${(placed % 4) + 1}", volume = 0.5f)
                            if (used.size == target.size) {
                                done = true
                                ladder.endRound()
                                toys.sounds.say("sw_$id", interrupt = true)
                                toys.cheer(afterMs = 900)
                                scope.launch { delay(NEXT_ROUND_MS + 700); round++ }
                            }
                        } else {
                            ladder.miss()
                            toys.notQuite()
                            val hint = if (letters in target.drop(placed)) "build_hint_order" else "build_hint_wrong"
                            Prompt.later(scope, 400) { toys.sayLine(hint, "sw_$id") }
                        }
                    },
                ) { if (i !in used) Tile(letters, glow = false, side = tile) }
            }
        }
    }
}
