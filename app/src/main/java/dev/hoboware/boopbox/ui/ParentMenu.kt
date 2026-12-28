package dev.hoboware.boopbox.ui

import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.todaysBoards
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.boardsFor
import dev.hoboware.boopbox.boards.climb
import dev.hoboware.boopbox.boards.drawBoardIcon
import dev.hoboware.boopbox.boards.shownBoards
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.BoardPlay
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Prefs
import dev.hoboware.boopbox.play.Visit
import dev.hoboware.boopbox.play.playTotals
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import dev.hoboware.boopbox.boards.BoardContent
import dev.hoboware.boopbox.boards.Prompt
import dev.hoboware.boopbox.play.Art
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlin.random.Random

private val words = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")

private const val IDLE_CLOSE_MS = 60_000L

private fun newCode() = List(4) { Random.nextInt(1, 10) }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun ParentMenu(grownup: Grownup, onClose: () -> Unit) {
    var unlocked by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (SystemClock.elapsedRealtime() - lastTouch < IDLE_CLOSE_MS) delay(1000)
        onClose()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.paper)
            .semantics { testTagsAsResourceId = true }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastTouch = SystemClock.elapsedRealtime()
                    }
                }
            },
    ) {
        if (unlocked) Settings(grownup, onClose) else Gate(onPass = { unlocked = true }, onClose = onClose)
    }
}

@Composable
private fun Gate(onPass: () -> Unit, onClose: () -> Unit) {
    val code = remember { newCode() }
    var typed by remember { mutableStateOf(listOf<Int>()) }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Label("Grown-ups", 30, bold = true)
        Gap(10)
        Label("Type the numbers:", 18, color = Palette.inkSoft)
        Gap(4)
        Label(code.joinToString(", ") { words[it] }, 26, bold = true)
        Gap(18)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(code.size) { i ->
                Box(
                    Modifier.size(18.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (i < typed.size) Palette.ink else Palette.ink.copy(alpha = 0.15f)),
                )
            }
        }
        Gap(22)
        val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(-1, 0, -1))
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { digit ->
                    if (digit < 0) {
                        Box(Modifier.size(84.dp))
                    } else {
                        Key(digit.toString()) {
                            val next = typed + digit
                            if (next.size < code.size) {
                                typed = next
                            } else if (next == code) {
                                onPass()
                            } else {
                                onClose()
                            }
                        }
                    }
                }
            }
            Gap(12)
        }
        Gap(10)
        Button("Back to play", primary = true, onClick = onClose)
    }
}

internal enum class Part(val title: String, val tag: String, val action: String = "Change") {
    CHILD("Child", "part_child"),
    PLAYS("Favourite games", "part_plays", action = "Show"),
    BOARDS("Boards", "part_boards"),
    LEVELS("Levels", "part_levels"),
    LOOK("Look", "part_look"),
    SOUND("Sound and touch", "part_sound"),
    TIME("Play time and posture", "part_time"),
    PHONE("Phone", "part_phone"),
}

internal fun ageHint(age: Age) = when (age) {
    Age.TODDLER -> "Simple toys. The voice names what is tapped and never asks for anything."
    Age.PRESCHOOL -> "Learning games. After a while the voice asks small tasks that get harder as the child succeeds."
    Age.SCHOOL -> "Reading, sums, clocks and stories, with spoken tasks that grow with the child."
}

internal fun playTimeSummary(minutes: Int, moon: Boolean, darkWhenLow: Boolean) = when {
    minutes == 0 -> "No time limit"
    moon -> "$minutes min, then a sleepy moon"
    else -> "$minutes min, then colours fade"
} + if (darkWhenLow) ", black when held low" else ""

internal fun soundSummary(level: Int, voice: Boolean, vibration: Boolean) = listOf(
    when (level) {
        Prefs.SOUND_OFF -> "Sounds off"
        Prefs.SOUND_SOFT -> "Soft sounds"
        else -> "Normal sounds"
    },
    if (voice) "voice on" else "voice off",
    if (vibration) "vibration on" else "vibration off",
).joinToString(", ")

internal fun boardsSummary(shown: Int, all: Int, perDay: Int) =
    "$shown of $all shown, " + if (perDay == 0) "all every day" else "$perDay a day"

internal fun levelsSummary(atTop: Int, games: Int) = if (atTop == 0) "$games games still climbing" else "$atTop of $games games at the top level"

internal enum class Period(val label: String, val tag: String, private val days: Long?) {
    TODAY("Today", "plays_today", 1),
    WEEK("Last 7 days", "plays_week", 7),
    ALL("All time", "plays_all", null),
    ;

    fun since(today: LocalDate): LocalDate? = days?.let { today.minusDays(it - 1) }
}

internal fun durationText(seconds: Int): String {
    val minutes = seconds / 60
    return when {
        seconds < 60 -> "$seconds sec"
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

internal fun playsSummary(week: List<BoardPlay>): String {
    val top = week.firstOrNull() ?: return "Nothing played in the last 7 days"
    val label = Board.entries.firstOrNull { it.id == top.board }?.label ?: top.board
    return "Last 7 days: $label, ${durationText(top.seconds)}"
}

internal fun playDetail(play: BoardPlay) = listOf(
    if (play.visits == 1) "1 visit" else "${play.visits} visits",
    "longest ${durationText(play.longest)}",
    if (play.days == 1) "on 1 day" else "on ${play.days} days",
).joinToString(", ")

private fun soundHint(level: Int) = when (level) {
    Prefs.SOUND_OFF -> "No sounds and no voice. Vibration still plays."
    Prefs.SOUND_SOFT -> "Gentle sounds that play less often, so tapping fast stays calm."
    else -> "A sound for every tap."
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(content: @Composable RowScope.() -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)

@Composable
private fun Settings(grownup: Grownup, onClose: () -> Unit) {
    val toys = LocalToys.current
    val prefs = toys.prefs
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf<Part?>(null) }
    var trying by remember { mutableStateOf<Board?>(null) }
    val visits by produceState(emptyList<Visit>()) { value = withContext(Dispatchers.IO) { toys.plays.visits() } }
    val today = LocalDate.now()
    var confirmGiveBack by remember { mutableStateOf(false) }
    val look = Look.of(prefs.look, LocalDate.now().toEpochDay())
    trying?.let { board ->
        TryBoard(board, look) { trying = null }
        return
    }
    val all = boardsFor(prefs.age)
    val shown = shownBoards(prefs.age, prefs.hiddenBoards)
    val climbing = all.mapNotNull { board -> board.climb()?.let { board to it } }
    fun levelOf(climb: Climb): Int {
        prefs.levelEdits
        return (prefs.level(climb.key, prefs.age) ?: climb.start(prefs.age)).coerceIn(1, climb.last(prefs.age))
    }
    val lockText = when {
        grownup.isOwner && grownup.isLocked -> "Locked: only boopbox can run."
        grownup.isOwner -> "Device owner set. The lock starts when you go back to play."
        else -> "Not locked yet. See docs/device-setup.md to hand the phone to boopbox."
    }
    fun summary(part: Part) = when (part) {
        Part.CHILD -> "${prefs.age.label}, ${Language.of(prefs.language).label}"
        Part.PLAYS -> playsSummary(playTotals(visits, Period.WEEK.since(today)))
        Part.BOARDS -> boardsSummary(shown.size, all.size, prefs.boardsPerDay)
        Part.LEVELS -> levelsSummary(climbing.count { (_, climb) -> levelOf(climb) >= climb.last(prefs.age) }, climbing.size)
        Part.LOOK -> if (prefs.look == Look.EACH_DAY) "A new theme each day, today ${look.label}" else look.label
        Part.SOUND -> soundSummary(prefs.soundLevel, prefs.voice, prefs.vibration)
        Part.TIME -> playTimeSummary(prefs.sessionMinutes, prefs.timeUp == Prefs.TIME_UP_MOON, prefs.darkWhenLow)
        Part.PHONE -> lockText
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 24.dp)) {
            Label("boopbox for grown-ups", 26, bold = true)
            Gap(4)
            Label("Tap a part to see and change it.", 15, color = Palette.inkSoft)
            Gap(16)
            Part.entries.filter { it != Part.LEVELS || climbing.isNotEmpty() }.forEach { part ->
                Card(part, summary(part), open == part, onToggle = { open = if (open == part) null else part }) {
                    when (part) {
                        Part.CHILD -> {
                            Option("Age", ageHint(prefs.age)) {
                                ChipFlow {
                                    Age.entries.forEach { age ->
                                        Chip(age.label, prefs.age == age, tag = "age_${age.id}") { prefs.updateAge(age) }
                                    }
                                }
                                Gap(10)
                                BoardIcons(all)
                                Gap(4)
                                Label("${all.size} boards for this age.", 13, color = Palette.inkSoft)
                            }
                            Option("Language", "The voice, letters and words. Tap a language to hear it.") {
                                ChipFlow {
                                    Language.entries.forEach { language ->
                                        Chip(language.label, prefs.language == language.id, tag = "language_${language.id}") {
                                            prefs.updateLanguage(language.id)
                                            scope.launch {
                                                withContext(Dispatchers.IO) { toys.sounds.useLanguage(language.id) }
                                                toys.sounds.say("good_morning", interrupt = true)
                                            }
                                        }
                                    }
                                }
                            }
                            if (prefs.age == Age.PRESCHOOL) {
                                Option("Name", "Spelled at the last level of Typing. It stays on this phone.") { NamePicker() }
                            }
                        }
                        Part.PLAYS -> {
                            Option("Most played first", "Time counts only while the child is touching the game. Looks shorter than 5 seconds are left out. This stays on the phone.") {
                                PlayList(visits, all, today)
                            }
                        }
                        Part.BOARDS -> {
                            Option(
                                "How many each day",
                                if (prefs.boardsPerDay == 0) "Every shown board, every day."
                                else "A new mix every day, picked from the shown boards. Today: " +
                                    todaysBoards(shown, prefs.boardsPerDay).joinToString(", ") { it.label } + ".",
                            ) {
                                ChipRow {
                                    listOf(0, 3, 5).forEach { count ->
                                        Chip(if (count == 0) "All" else "$count a day", prefs.boardsPerDay == count) { prefs.updateBoardsPerDay(count) }
                                    }
                                }
                            }
                            Option("Which boards", "Hide a board the child does not need. Try opens it here so you can see it first.") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    all.forEach { board ->
                                        BoardRow(board, board.id !in prefs.hiddenBoards, onToggle = { prefs.toggleBoard(board.id) }, onTry = { trying = board })
                                    }
                                }
                            }
                        }
                        Part.LEVELS -> {
                            Option("How hard each game is", "Games move up by themselves. Change a level here if one is too easy or too hard. The child never sees it.") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    climbing.forEach { (board, climb) ->
                                        LevelRow(board, levelOf(climb), climb.last(prefs.age)) { prefs.editLevel(climb.key, prefs.age, it) }
                                    }
                                }
                            }
                        }
                        Part.LOOK -> {
                            Option("Theme", "Pictures, colours, the moving backdrop and how boards change. The preview shows the one in use.") {
                                SampleScene(look)
                                Gap(10)
                                ChipFlow {
                                    Look.entries.forEach { each ->
                                        Chip(each.label, prefs.look == each.id, tag = "look_${each.id}", swatch = each.paint(Board.COUNT.color)) { prefs.updateLook(each.id) }
                                    }
                                    Chip("A new one each day", prefs.look == Look.EACH_DAY, tag = "look_${Look.EACH_DAY}") { prefs.updateLook(Look.EACH_DAY) }
                                }
                            }
                        }
                        Part.SOUND -> {
                            Option("Loudness", "The most any sound can reach. Each tap plays a chime at the new level.") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button("Quieter") { prefs.updateVolume(prefs.volume - 0.1f); toys.sounds.applyCeiling(prefs.volume); toys.sounds.play("chime") }
                                    Box(Modifier.weight(1f).padding(horizontal = 12.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.ink.copy(alpha = 0.12f))) {
                                        Box(Modifier.fillMaxWidth(prefs.volume).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.leaf))
                                    }
                                    Button("Louder") { prefs.updateVolume(prefs.volume + 0.1f); toys.sounds.applyCeiling(prefs.volume); toys.sounds.play("chime") }
                                }
                            }
                            Option("Sounds", soundHint(prefs.soundLevel)) {
                                ChipRow {
                                    Chip("Off", prefs.soundLevel == Prefs.SOUND_OFF) { prefs.updateSoundLevel(Prefs.SOUND_OFF); toys.sounds.stopAll() }
                                    Chip("Soft", prefs.soundLevel == Prefs.SOUND_SOFT) { prefs.updateSoundLevel(Prefs.SOUND_SOFT); toys.sounds.play("chime") }
                                    Chip("Normal", prefs.soundLevel == Prefs.SOUND_NORMAL) { prefs.updateSoundLevel(Prefs.SOUND_NORMAL); toys.sounds.play("chime") }
                                }
                            }
                            Option("Voice", if (prefs.voice) "Names, numbers and feelings are spoken aloud." else "No speaking. Sounds and vibration still play.") {
                                ChipRow {
                                    Chip("On", prefs.voice) { prefs.updateVoice(true); toys.sounds.say("n1", interrupt = true) }
                                    Chip("Off", !prefs.voice) { prefs.updateVoice(false) }
                                }
                            }
                            Option("Vibration", if (prefs.vibration) "A small buzz on taps, so play still feels alive with sound off." else "No buzzing.") {
                                ChipRow {
                                    Chip("On", prefs.vibration) { prefs.updateVibration(true); toys.buzz.pulse(60) }
                                    Chip("Off", !prefs.vibration) { prefs.updateVibration(false); toys.buzz.stop() }
                                }
                            }
                            Gap(14)
                            Button("Play a sample", tag = "sound_sample") {
                                toys.sounds.play("chime")
                                toys.sounds.say("animal_cow", afterMs = 500L)
                                toys.buzz.play(Feel.TAP)
                            }
                        }
                        Part.TIME -> {
                            Option(
                                "Play session",
                                if (prefs.sessionMinutes == 0) "No limit. boopbox plays as long as the child does."
                                else "After ${prefs.sessionMinutes} minutes of play, boopbox winds down. A new session starts after 10 minutes away.",
                            ) {
                                ChipRow {
                                    listOf(0, 10, 20, 30).forEach { minutes ->
                                        Chip(if (minutes == 0) "Off" else "$minutes min", prefs.sessionMinutes == minutes) { prefs.updateSessionMinutes(minutes) }
                                    }
                                }
                            }
                            Option(
                                "When time is up",
                                if (prefs.timeUp == Prefs.TIME_UP_MOON) "A sleepy moon appears, the voice says good night and the screen turns off."
                                else "Colours and sounds slowly fade away. Touch and vibration keep working, so nothing locks and it simply gets dull.",
                            ) {
                                ChipRow {
                                    Chip("Fade to grey", prefs.timeUp != Prefs.TIME_UP_MOON, tag = "timeup_fade") { prefs.updateTimeUp(Prefs.TIME_UP_FADE) }
                                    Chip("Sleepy moon", prefs.timeUp == Prefs.TIME_UP_MOON, tag = "timeup_moon") { prefs.updateTimeUp(Prefs.TIME_UP_MOON) }
                                }
                                Gap(10)
                                TimeUpPreview(look, moon = prefs.timeUp == Prefs.TIME_UP_MOON)
                            }
                            Option(
                                "Black screen when held low",
                                if (prefs.darkWhenLow) "After 5 seconds lying flat or nearly flat, the screen goes black and shows a phone being lifted. Lift it and the game comes back. It feels how the phone is tilted, not how the child sits."
                                else "The game keeps playing however the phone is held.",
                            ) {
                                ChipRow {
                                    Chip("Off", !prefs.darkWhenLow, tag = "low_off") { prefs.updateDarkWhenLow(false) }
                                    Chip("On", prefs.darkWhenLow, tag = "low_on") { prefs.updateDarkWhenLow(true) }
                                }
                            }
                        }
                        Part.PHONE -> {
                            Option("Android settings", "Leaves boopbox for a moment. The lock comes back when boopbox opens again (press home).") {
                                Button("Open Android settings", tag = "open_settings") { grownup.openAndroidSettings() }
                            }
                            Option("Give the phone back", "Removes the lock and the device owner. Setting it up again needs a computer with adb.") {
                                Button(if (confirmGiveBack) "Tap again: remove boopbox for good" else "Give the phone back", danger = confirmGiveBack, tag = "give_back") {
                                    if (confirmGiveBack) grownup.giveBack() else confirmGiveBack = true
                                }
                            }
                        }
                    }
                }
                Gap(10)
            }
        }
        Box(Modifier.fillMaxWidth().background(Palette.paper).padding(horizontal = 18.dp, vertical = 12.dp)) {
            Button("Back to play", primary = true, modifier = Modifier.fillMaxWidth(), onClick = onClose)
        }
    }
}

@Composable
private fun Card(part: Part, summary: String, open: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    val buzz = LocalToys.current.buzz
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Color.White)
            .border(2.dp, Palette.ink.copy(alpha = if (open) 0.3f else 0.1f), shape),
    ) {
        Row(
            Modifier.fillMaxWidth().testTag(part.tag).clickable { buzz.play(Feel.TAP); onToggle() }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Label(part.title, 19, bold = true)
                Gap(2)
                Label(summary, 14, color = Palette.inkSoft)
            }
            Label(if (open) "Close" else part.action, 14, bold = true, color = Palette.leaf)
        }
        if (open) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 18.dp)) { content() }
        }
    }
}

@Composable
private fun Option(title: String, hint: String, content: @Composable () -> Unit) {
    Gap(12)
    Label(title, 16, bold = true)
    Gap(2)
    Label(hint, 14, color = Palette.inkSoft)
    Gap(10)
    content()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoardIcons(boards: List<Board>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        boards.forEach { board -> Canvas(Modifier.size(30.dp)) { drawBoardIcon(board, center, size.minDimension * 1.2f) } }
    }
}

@Composable
private fun BoardRow(board: Board, shown: Boolean, onToggle: () -> Unit, onTry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (shown) board.color else Palette.ink.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(36.dp).alpha(if (shown) 1f else 0.45f)) { drawBoardIcon(board, center, size.minDimension * 1.28f) }
        Box(Modifier.width(8.dp))
        Box(Modifier.weight(1f).alpha(if (shown) 1f else 0.55f)) { Label(board.label, 15) }
        Chip("Try", false, tag = "try_${board.id}", onClick = onTry)
        Box(Modifier.width(8.dp))
        Chip(if (shown) "Shown" else "Hidden", shown, tag = "board_${board.id}", onClick = onToggle)
    }
}

@Composable
private fun NamePicker() {
    val prefs = LocalToys.current.prefs
    Label(prefs.childName.ifEmpty { "No name yet" }, 24, bold = true, color = if (prefs.childName.isEmpty()) Palette.inkSoft else Palette.ink)
    Gap(10)
    ChipFlow {
        Language.of(prefs.language).letters.forEach { letter ->
            Chip(letter.glyph, false, tag = "name_${letter.key}") { prefs.updateChildName(prefs.childName + letter.glyph) }
        }
        Chip("Delete", false, tag = "name_delete") { prefs.updateChildName(prefs.childName.dropLast(1)) }
    }
}

@Composable
private fun PlayList(visits: List<Visit>, boards: List<Board>, today: LocalDate) {
    var period by remember { mutableStateOf(Period.WEEK) }
    val plays = remember(visits, period) { playTotals(visits, period.since(today)) }
    val most = plays.firstOrNull()?.seconds ?: 0
    val notPlayed = boards.filter { board -> plays.none { it.board == board.id } }
    ChipFlow {
        Period.entries.forEach { each -> Chip(each.label, period == each, tag = each.tag) { period = each } }
    }
    Gap(12)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        plays.forEach { play ->
            Board.entries.firstOrNull { it.id == play.board }?.let { PlayRow(it, play, play.seconds.toFloat() / most) }
        }
    }
    if (plays.isEmpty()) {
        Label("Nothing played yet.", 15)
    } else if (notPlayed.isNotEmpty()) {
        Gap(12)
        Label("Not played: " + notPlayed.joinToString(", ") { it.label } + ".", 14, color = Palette.inkSoft)
    }
}

@Composable
private fun PlayRow(board: Board, play: BoardPlay, share: Float) {
    Column(
        Modifier.fillMaxWidth().testTag("play_${board.id}").clip(RoundedCornerShape(16.dp)).background(board.color).padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(36.dp)) { drawBoardIcon(board, center, size.minDimension * 1.28f) }
            Box(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { Label(board.label, 15) }
            Label(durationText(play.seconds), 15, bold = true)
        }
        Gap(6)
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Palette.ink.copy(alpha = 0.1f))) {
            Box(Modifier.fillMaxWidth(share).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Palette.leaf))
        }
        Gap(4)
        Label(playDetail(play), 13, color = Palette.inkSoft)
    }
}

@Composable
private fun LevelRow(board: Board, level: Int, last: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(board.color).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(36.dp)) { drawBoardIcon(board, center, size.minDimension * 1.28f) }
            Box(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { Label(board.label, 15) }
            Label("Level $level of $last", 15, bold = true)
        }
        Gap(8)
        ChipRow {
            Chip("Easier", false, tag = "easier_${board.id}") { onPick((level - 1).coerceAtLeast(1)) }
            Chip("Harder", false, tag = "harder_${board.id}") { onPick((level + 1).coerceAtMost(last)) }
            Chip("From the start", false, tag = "restart_${board.id}") { onPick(1) }
        }
    }
}

@Composable
private fun SampleScene(look: Look, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp))
            .drawBehind { drawRect(look.paint(Board.ANIMALS.color)); drawFeltTexture(look.texture) },
    ) {
        SkyLayer(look.sky)
        Canvas(Modifier.fillMaxSize()) {
            val box = size.height * 0.62f
            drawFeltCircle(look.paint(Color(0xFFE2553F)), box * 0.32f, Offset(size.width * 0.2f, size.height * 0.55f))
            drawFeltRoundRect(look.paint(Color(0xFF5B9BD5)), Offset(size.width * 0.72f, size.height * 0.34f), Size(box * 0.6f, box * 0.6f), box * 0.12f)
            Art["cow"]?.let { drawSprite(it, Offset(size.width * 0.47f, size.height * 0.52f), box) }
        }
        Box(Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.85f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
            Label(look.label, 13, bold = true)
        }
    }
}

@Composable
private fun TimeUpPreview(look: Look, moon: Boolean) {
    var showing by remember { mutableStateOf(false) }
    val amount by animateFloatAsState(if (showing) 1f else 0f, tween(if (showing) 2500 else 500), label = "time up preview")
    LaunchedEffect(showing) {
        if (showing) {
            delay(4500)
            showing = false
        }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).fadeToGrey(if (moon) 1f else 1f - amount)) {
        SampleScene(look)
        if (moon && amount > 0f) {
            Canvas(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(18.dp))) {
                drawRect(Palette.night.copy(alpha = 0.92f * amount))
                Art["moon"]?.let { drawSprite(it, Offset(size.width / 2, size.height * 0.48f), size.height * 0.8f, alpha = amount, shadow = false) }
            }
        }
    }
    Gap(8)
    Button(if (showing) "Showing..." else "Show me", tag = "timeup_preview") { showing = true }
}

@Composable
private fun TryBoard(board: Board, look: Look, onBack: () -> Unit) {
    val toys = LocalToys.current
    Column(Modifier.fillMaxSize().background(Palette.paper)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Label("Trying", 13, color = Palette.inkSoft)
                Label(board.label, 18, bold = true)
            }
            Button("Back to settings", primary = true, tag = "try_back") {
                toys.hush()
                Prompt.again = null
                onBack()
            }
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().drawBehind { drawRect(look.paint(board.color)); drawFeltTexture(look.texture) },
        ) {
            SkyLayer(look.sky)
            CompositionLocalProvider(LocalLook provides look) { BoardContent(board) }
        }
    }
}

@Composable
fun Label(text: String, size: Int, bold: Boolean = false, color: Color = Palette.ink) {
    BasicText(
        text,
        style = TextStyle(
            color = color,
            fontSize = size.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Start,
        ),
    )
}

@Composable
private fun Key(text: String, onClick: () -> Unit) {
    val buzz = LocalToys.current.buzz
    Box(
        Modifier.testTag("key_$text").size(84.dp).clip(RoundedCornerShape(42.dp)).background(Color.White)
            .border(2.dp, Palette.ink.copy(alpha = 0.12f), RoundedCornerShape(42.dp))
            .onAnyDown { buzz.play(Feel.TAP); onClick() },
        contentAlignment = Alignment.Center,
    ) { Label(text, 30, bold = true) }
}

@Composable
private fun Chip(text: String, selected: Boolean, tag: String = text, swatch: Color? = null, onClick: () -> Unit) {
    val buzz = LocalToys.current.buzz
    Row(
        Modifier.testTag(tag).clip(RoundedCornerShape(20.dp))
            .background(if (selected) Palette.ink else Color.White)
            .border(2.dp, Palette.ink.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            .clickable { buzz.play(Feel.TAP); onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (swatch != null) {
            Box(Modifier.size(16.dp).clip(RoundedCornerShape(8.dp)).background(swatch).border(1.dp, Palette.ink.copy(alpha = 0.2f), RoundedCornerShape(8.dp)))
            Box(Modifier.width(6.dp))
        }
        Label(text, 15, bold = selected, color = if (selected) Color.White else Palette.ink)
    }
}

@Composable
private fun Button(text: String, primary: Boolean = false, danger: Boolean = false, tag: String = text, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val buzz = LocalToys.current.buzz
    val bg = when {
        danger -> Palette.tomato
        primary -> Palette.leaf
        else -> Color.White
    }
    Box(
        modifier.testTag(tag).clip(RoundedCornerShape(16.dp)).background(bg)
            .border(2.dp, Palette.ink.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .clickable { buzz.play(Feel.TAP); onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Label(text, 17, bold = true, color = if (primary || danger) Color.White else Palette.ink) }
}
