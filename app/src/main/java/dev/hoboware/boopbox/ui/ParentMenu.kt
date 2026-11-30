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
import dev.hoboware.boopbox.boards.drawBoardIcon
import dev.hoboware.boopbox.boards.shownBoards
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Prefs
import android.os.SystemClock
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

@OptIn(ExperimentalLayoutApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun Settings(grownup: Grownup, onClose: () -> Unit) {
    val toys = LocalToys.current
    val prefs = toys.prefs
    var confirmGiveBack by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 28.dp),
    ) {
        Label("boopbox for grown-ups", 26, bold = true)
        Gap(6)
        Label(
            when {
                grownup.isOwner && grownup.isLocked -> "Locked: only boopbox can run."
                grownup.isOwner -> "Device owner set. Lock starts when you go back to play."
                else -> "Not locked yet. See docs/device-setup.md to hand the phone to boopbox."
            },
            15,
            color = Palette.inkSoft,
        )

        Section("Age")
        Label("Picks the boards. Learning games get harder or easier by themselves.", 14, color = Palette.inkSoft)
        Gap(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Age.entries.forEach { age ->
                Chip(age.label, prefs.age == age, tag = "age_${age.id}") { prefs.updateAge(age) }
            }
        }

        Section("Language")
        Label("Voice, letters and words. Picture games follow it too.", 14, color = Palette.inkSoft)
        Gap(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Language.entries.forEach { language ->
                Chip(language.label, prefs.language == language.id, tag = "language_${language.id}") { prefs.updateLanguage(language.id) }
            }
        }

        Section("Theme")
        Label("Colours, moving backdrop and how boards change.", 14, color = Palette.inkSoft)
        Gap(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Look.entries.forEach { look ->
                Chip(look.label, prefs.look == look.id, tag = "look_${look.id}", swatch = look.paint(Board.COUNT.color)) { prefs.updateLook(look.id) }
            }
            Chip("A new one each day", prefs.look == Look.EACH_DAY, tag = "look_${Look.EACH_DAY}") { prefs.updateLook(Look.EACH_DAY) }
        }

        Section("Loudness")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button("Quieter") { prefs.updateVolume(prefs.volume - 0.1f); toys.sounds.applyCeiling(prefs.volume); toys.sounds.play("chime") }
            Box(Modifier.weight(1f).padding(horizontal = 12.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.ink.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(prefs.volume).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Palette.leaf))
            }
            Button("Louder") { prefs.updateVolume(prefs.volume + 0.1f); toys.sounds.applyCeiling(prefs.volume); toys.sounds.play("chime") }
        }

        Section("Sounds")
        Label("Vibration always plays. Soft keeps sounds gentle and rare.", 14, color = Palette.inkSoft)
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("Off", prefs.soundLevel == Prefs.SOUND_OFF) { prefs.updateSoundLevel(Prefs.SOUND_OFF); toys.sounds.stopAll() }
            Chip("Soft", prefs.soundLevel == Prefs.SOUND_SOFT) { prefs.updateSoundLevel(Prefs.SOUND_SOFT); toys.sounds.play("chime") }
            Chip("Normal", prefs.soundLevel == Prefs.SOUND_NORMAL) { prefs.updateSoundLevel(Prefs.SOUND_NORMAL); toys.sounds.play("chime") }
        }

        Section("Voice")
        Label("Counting, names and feelings spoken aloud.", 14, color = Palette.inkSoft)
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("On", prefs.voice) { prefs.updateVoice(true); toys.sounds.say("n1", interrupt = true) }
            Chip("Off", !prefs.voice) { prefs.updateVoice(false) }
        }

        Section("Vibration")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("On", prefs.vibration) { prefs.updateVibration(true); toys.buzz.pulse(60) }
            Chip("Off", !prefs.vibration) { prefs.updateVibration(false); toys.buzz.stop() }
        }

        Section("Play session")
        Label(
            if (prefs.timeUp == Prefs.TIME_UP_MOON) "When time is up, a sleepy moon appears and the screen turns off."
            else "When time is up, colours and sounds slowly fade away. Touch and vibration keep working, so nothing locks and it simply gets dull.",
            14, color = Palette.inkSoft,
        )
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(0, 10, 20, 30).forEach { minutes ->
                Chip(if (minutes == 0) "Off" else "$minutes min", prefs.sessionMinutes == minutes) { prefs.updateSessionMinutes(minutes) }
            }
        }
        Gap(10)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("Fade to grey", prefs.timeUp != Prefs.TIME_UP_MOON, tag = "timeup_fade") { prefs.updateTimeUp(Prefs.TIME_UP_FADE) }
            Chip("Sleepy moon", prefs.timeUp == Prefs.TIME_UP_MOON, tag = "timeup_moon") { prefs.updateTimeUp(Prefs.TIME_UP_MOON) }
        }

        Section("Boards each day")
        Label("A new random mix every day, picked from the boards shown below.", 14, color = Palette.inkSoft)
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(0, 3, 5).forEach { count ->
                Chip(if (count == 0) "All" else "$count a day", prefs.boardsPerDay == count) { prefs.updateBoardsPerDay(count) }
            }
        }
        if (prefs.boardsPerDay > 0) {
            Gap(6)
            val today = todaysBoards(shownBoards(prefs.age, prefs.hiddenBoards), prefs.boardsPerDay)
            Label("Today: " + today.joinToString(", ") { it.label }, 14, color = Palette.inkSoft)
        }

        Section("Boards")
        Label("Tap to hide or show.", 14, color = Palette.inkSoft)
        Gap(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            boardsFor(prefs.age).forEach { board ->
                val shown = board.id !in prefs.hiddenBoards
                Row(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (shown) board.color else Palette.ink.copy(alpha = 0.06f))
                        .clickable { toys.buzz.play(Feel.TAP); prefs.toggleBoard(board.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .alpha(if (shown) 1f else 0.45f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(34.dp)) { drawBoardIcon(board, center, size.minDimension * 1.28f) }
                    Box(Modifier.width(6.dp))
                    Label(board.label, 15)
                }
            }
        }

        Section("Leave boopbox")
        Button("Open Android settings", tag = "open_settings") { grownup.openAndroidSettings() }
        Gap(4)
        Label("The lock comes back when boopbox opens again (press home).", 14, color = Palette.inkSoft)
        Gap(14)
        Button(if (confirmGiveBack) "Tap again: remove boopbox for good" else "Give the phone back", danger = confirmGiveBack, tag = "give_back") {
            if (confirmGiveBack) grownup.giveBack() else confirmGiveBack = true
        }
        Gap(4)
        Label("Removes the lock and device owner. Setting it up again needs adb.", 14, color = Palette.inkSoft)
        Gap(28)
        Button("Back to play", primary = true, onClick = onClose)
        Gap(40)
    }
}

@Composable
private fun Section(title: String) {
    Gap(26)
    Label(title, 19, bold = true)
    Gap(8)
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
private fun Button(text: String, primary: Boolean = false, danger: Boolean = false, tag: String = text, onClick: () -> Unit) {
    val buzz = LocalToys.current.buzz
    val bg = when {
        danger -> Palette.tomato
        primary -> Palette.leaf
        else -> Color.White
    }
    Box(
        Modifier.testTag(tag).clip(RoundedCornerShape(16.dp)).background(bg)
            .border(2.dp, Palette.ink.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .clickable { buzz.play(Feel.TAP); onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) { Label(text, 17, bold = true, color = if (primary || danger) Color.White else Palette.ink) }
}
