package dev.hoboware.boopbox.ui

import java.time.LocalDate
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.todaysBoards
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.fillMaxHeight
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.runtime.CompositionLocalProvider
import dev.hoboware.boopbox.boards.SayAgainButton
import dev.hoboware.boopbox.boards.PlayClock
import dev.hoboware.boopbox.boards.Prompt
import dev.hoboware.boopbox.boards.shownBoards
import dev.hoboware.boopbox.boards.drawBoardIcon
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.BoardContent
import dev.hoboware.boopbox.boards.climb
import dev.hoboware.boopbox.play.PlayLog
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.Prefs
import dev.hoboware.boopbox.play.LocalToys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class Rest { AWAKE, NIGHT, SLEEPY, FADED }

class RestClock {
    var lastTouch by mutableLongStateOf(SystemClock.elapsedRealtime())
    var sessionStart = SystemClock.elapsedRealtime()
    var state by mutableStateOf(Rest.AWAKE)
    var restingSince = 0L
    var screenSleptAt = 0L
    var day by mutableLongStateOf(LocalDate.now().toEpochDay())
}

interface Grownup {
    val isOwner: Boolean
    val isLocked: Boolean
    fun openAndroidSettings()
    fun giveBack()
    fun setNight(dim: Boolean)
    fun sleepScreen()
}

private const val NIGHT_AFTER_MS = 3 * 60_000L
private const val SCREEN_OFF_AFTER_NIGHT_MS = 2 * 60_000L
private const val NEW_SESSION_AFTER_MS = 10 * 60_000L
private const val SLEEPY_SCREEN_OFF_MS = 20_000L
private const val FADE_MS = 60_000

@Composable
fun BoopboxApp(
    grownup: Grownup,
    requestedBoard: androidx.compose.runtime.MutableState<String?>,
    closeParentMenu: androidx.compose.runtime.State<Int>,
) {
    val toys = LocalToys.current
    val prefs = toys.prefs
    val clock = remember { RestClock() }
    val look = Look.of(prefs.look, clock.day)
    val context = LocalContext.current
    LaunchedEffect(look) {
        Art.useTheme(context, look.id)
        Finish.current = Finish.valueOf(look.name)
    }
    LaunchedEffect(prefs.language) {
        Language.current = Language.of(prefs.language)
        withContext(Dispatchers.IO) { toys.sounds.useLanguage(prefs.language) }
    }
    val shown = shownBoards(prefs.age, prefs.hiddenBoards)
    val boards = todaysBoards(shown, prefs.boardsPerDay, clock.day)
    var current by rememberSaveable { mutableStateOf(boards.first().id) }
    val board = boards.firstOrNull { it.id == current } ?: boards.first()
    LaunchedEffect(board) { Prompt.again = null }
    var parentOpen by remember { mutableStateOf(false) }
    LaunchedEffect(closeParentMenu.value) { parentOpen = false }
    var cornerProgress by remember { mutableFloatStateOf(0f) }
    val background by animateColorAsState(look.paint(board.color), tween(350), label = "board color")
    LaunchedEffect(requestedBoard.value) {
        requestedBoard.value?.let { id -> if (shown.any { it.id == id }) current = id }
        requestedBoard.value = null
    }

    val resting = clock.state == Rest.NIGHT || clock.state == Rest.SLEEPY
    val heldLow = rememberHeldLow(watching = prefs.darkWhenLow && !parentOpen && !resting)
    val latestHeldLow by rememberUpdatedState(heldLow)
    LaunchedEffect(heldLow) {
        toys.sounds.resting = heldLow || resting
        if (heldLow) toys.hush()
    }

    LaunchedEffect(prefs.sessionMinutes) {
        clock.sessionStart = SystemClock.elapsedRealtime()
        while (true) {
            val now = SystemClock.elapsedRealtime()
            val idle = now - clock.lastTouch
            val sessionOver = prefs.sessionMinutes > 0 && now - clock.sessionStart > prefs.sessionMinutes * 60_000L
            when {
                sessionOver && prefs.timeUp == Prefs.TIME_UP_MOON && clock.state != Rest.SLEEPY && !parentOpen -> {
                    toys.hush()
                    clock.state = Rest.SLEEPY
                    clock.restingSince = now
                    toys.sounds.say("good_night")
                }
                sessionOver && prefs.timeUp != Prefs.TIME_UP_MOON && clock.state == Rest.AWAKE && !parentOpen -> {
                    clock.state = Rest.FADED
                    clock.restingSince = now
                }
                !sessionOver && (clock.state == Rest.SLEEPY || clock.state == Rest.FADED) -> clock.state = Rest.AWAKE
                clock.state == Rest.AWAKE && idle > NIGHT_AFTER_MS && !parentOpen -> {
                    toys.hush()
                    clock.state = Rest.NIGHT
                    clock.restingSince = now
                }
            }
            val restingFor = now - clock.restingSince
            val nightOver = clock.state == Rest.NIGHT && restingFor > SCREEN_OFF_AFTER_NIGHT_MS && idle > NIGHT_AFTER_MS + SCREEN_OFF_AFTER_NIGHT_MS
            val sleepyOver = clock.state == Rest.SLEEPY && idle > SLEEPY_SCREEN_OFF_MS && restingFor > SLEEPY_SCREEN_OFF_MS
            val fadedIdle = clock.state == Rest.FADED && idle > NIGHT_AFTER_MS
            if ((nightOver || sleepyOver || fadedIdle) && !parentOpen && clock.screenSleptAt < maxOf(clock.restingSince, clock.lastTouch)) {
                clock.screenSleptAt = now
                grownup.sleepScreen()
            }
            val nightNow = clock.state == Rest.NIGHT || clock.state == Rest.SLEEPY
            toys.sounds.resting = nightNow || latestHeldLow
            grownup.setNight(nightNow)
            delay(1000)
        }
    }

    val awayFromGame = parentOpen || resting || heldLow
    LaunchedEffect(awayFromGame) { if (awayFromGame) toys.plays.close() }

    val fade by animateFloatAsState(
        if (clock.state == Rest.FADED) 0f else 1f,
        tween(if (clock.state == Rest.FADED) FADE_MS else 800, easing = LinearEasing),
        label = "time up",
    )
    LaunchedEffect(fade) {
        toys.sounds.fade = fade
        if (fade == 0f) toys.hush()
    }

    Box(Modifier.fillMaxSize()) {
    Box(
        Modifier
            .fillMaxSize()
            .fadeToGrey(fade)
            .drawBehind { drawRect(background); drawFeltTexture(look.texture) }
            .watchRest(clock) { parentOpen }
            .parentCorners(onProgress = { cornerProgress = it }) { parentOpen = true },
    ) {
        SkyLayer(look.sky)
        Column(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalLook provides look) {
                AnimatedContent(
                    board,
                    Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = {
                        look.swap.between(boards.indexOf(initialState), boards.indexOf(targetState), boards.size) using SizeTransform(clip = false)
                    },
                    label = "board",
                ) { shown ->
                    Box(Modifier.fillMaxSize().recordPlay(toys.plays, shown, prefs)) {
                        key(prefs.age, prefs.levelEdits) { BoardContent(shown) }
                        if (shown == board && Prompt.again != null) {
                            SayAgainButton(Modifier.align(Alignment.TopEnd).padding(10.dp))
                        }
                    }
                }
            }
            BoardBar(boards, board, look) { picked ->
                if (picked != board) {
                    toys.hush()
                    toys.sounds.play("tok")
                    current = picked.id
                }
                toys.buzz.play(Feel.TAP)
            }
        }
        LiftOverlay(heldLow, board)
        CornerHint(cornerProgress)
        RestOverlay(dark = resting)
    }
        if (parentOpen) {
            ParentMenu(grownup) { parentOpen = false; clock.lastTouch = SystemClock.elapsedRealtime() }
        }
    }
}

internal fun Modifier.fadeToGrey(amount: Float): Modifier = if (amount >= 1f) this else drawWithCache {
    val paint = androidx.compose.ui.graphics.Paint().apply {
        colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(amount) },
        )
    }
    val bounds = androidx.compose.ui.geometry.Rect(Offset.Zero, size)
    onDrawWithContent {
        drawIntoCanvas { it.saveLayer(bounds, paint) }
        drawContent()
        drawRect(Color.Black.copy(alpha = 0.12f * (1f - amount)))
        drawIntoCanvas { it.restore() }
    }
}

private fun Modifier.recordPlay(plays: PlayLog, board: Board, prefs: Prefs): Modifier = pointerInput(board) {
    awaitPointerEventScope {
        while (true) {
            val changes = awaitPointerEvent(PointerEventPass.Initial).changes
            if (changes.all { it.isConsumed }) continue
            plays.touch(board.id, prefs.age, newTouch = changes.any { it.pressed && !it.previousPressed }) {
                board.climb()?.let { prefs.level(it.key, prefs.age) ?: it.start(prefs.age) }
            }
        }
    }
}

private fun Modifier.watchRest(clock: RestClock, parentOpen: () -> Boolean): Modifier = pointerInput(clock) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (parentOpen()) continue
            val now = SystemClock.elapsedRealtime()
            val newTouch = event.changes.any { it.pressed && !it.previousPressed }
            if (newTouch && now - clock.lastTouch > NEW_SESSION_AFTER_MS) {
                clock.sessionStart = now
                clock.day = LocalDate.now().toEpochDay()
            }
            clock.lastTouch = now
            PlayClock.lastTouchAt = now
            when (clock.state) {
                Rest.AWAKE -> Unit
                Rest.NIGHT -> {
                    if (newTouch) clock.state = Rest.AWAKE
                    event.changes.forEach { it.consume() }
                }
                Rest.SLEEPY -> event.changes.forEach { it.consume() }
                Rest.FADED -> Unit
            }
        }
    }
}

private fun Modifier.parentCorners(onProgress: (Float) -> Unit, onOpen: () -> Unit): Modifier = pointerInput(Unit) {
    val zone = 72.dp.toPx()
    val holdMs = 3000L
    awaitPointerEventScope {
        val inLeft = HashSet<PointerId>()
        val inRight = HashSet<PointerId>()
        var since = 0L
        while (true) {
            val event = if (since > 0) {
                withTimeoutOrNull(50) { awaitPointerEvent(PointerEventPass.Initial) }
            } else {
                awaitPointerEvent(PointerEventPass.Initial)
            }
            if (event != null) {
                inLeft.clear()
                inRight.clear()
                event.changes.filter { it.pressed && it.position.y < zone }.forEach { change ->
                    if (change.position.x < zone) inLeft.add(change.id)
                    if (change.position.x > size.width - zone) inRight.add(change.id)
                }
            }
            val both = inLeft.isNotEmpty() && inRight.isNotEmpty()
            val now = SystemClock.uptimeMillis()
            if (both && since == 0L) since = now
            if (!both) since = 0L
            val progress = if (since == 0L) 0f else ((now - since).toFloat() / holdMs).coerceAtMost(1f)
            onProgress(progress)
            if (progress >= 1f) {
                since = 0L
                inLeft.clear()
                inRight.clear()
                onProgress(0f)
                onOpen()
            }
        }
    }
}

@Composable
private fun CornerHint(progress: Float) {
    if (progress < 0.25f) return
    Canvas(Modifier.fillMaxSize()) {
        val r = 26.dp.toPx()
        val sweep = 360f * ((progress - 0.25f) / 0.75f)
        listOf(Offset(40.dp.toPx(), 40.dp.toPx()), Offset(size.width - 40.dp.toPx(), 40.dp.toPx())).forEach { c ->
            drawCircle(Palette.ink.copy(alpha = 0.15f), r, c, style = Stroke(5.dp.toPx()))
            drawArc(
                Palette.ink.copy(alpha = 0.6f), -90f, sweep, false,
                Offset(c.x - r, c.y - r), Size(r * 2, r * 2),
                style = Stroke(5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun RestOverlay(dark: Boolean) {
    val amount by animateFloatAsState(if (dark) 1f else 0f, tween(if (dark) 2500 else 300), label = "rest")
    if (amount == 0f) return
    val moon = Art["moon"]
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Palette.night.copy(alpha = 0.92f * amount))
        if (moon != null) drawSprite(moon, Offset(size.width / 2, size.height * 0.42f), size.width * 0.55f, alpha = amount, shadow = false)
    }
}

private val BAR_HEIGHT = 124.dp
private val BAR_BOTTOM = 14.dp
internal val BAR_SPACE = BAR_HEIGHT + BAR_BOTTOM

@Composable
private fun BoardBar(boards: List<Board>, selected: Board, look: Look, onPick: (Board) -> Unit) {
    val index = boards.indexOf(selected).coerceAtLeast(0)
    fun neighbour(step: Int) = boards[(index + step).mod(boards.size)]
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, bottom = BAR_BOTTOM)
            .clip(RoundedCornerShape(36.dp))
            .felt(look.bar, look.texture * 0.8f)
            .stitched(Palette.inkSoft.copy(alpha = 0.35f), 36.dp)
            .height(BAR_HEIGHT)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Arrow(left = true, color = look.paint(neighbour(-1).color), modifier = Modifier.weight(0.75f)) { onPick(neighbour(-1)) }
        BarItem(neighbour(-1), look, selected = false, modifier = Modifier.weight(1f)) { onPick(neighbour(-1)) }
        BarItem(selected, look, selected = true, modifier = Modifier.weight(1.35f)) { onPick(selected) }
        BarItem(neighbour(1), look, selected = false, modifier = Modifier.weight(1f)) { onPick(neighbour(1)) }
        Arrow(left = false, color = look.paint(neighbour(1).color), modifier = Modifier.weight(0.75f)) { onPick(neighbour(1)) }
    }
}

@Composable
private fun Modifier.cleanTap(onTap: () -> Unit): Modifier {
    val latest by rememberUpdatedState(onTap)
    return pointerInput(Unit) {
        val slop = 28.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            var still = true
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if ((change.position - down.position).getDistance() > slop) still = false
                if (!change.pressed) {
                    if (still && change.uptimeMillis - down.uptimeMillis < TAP_MAX_MS) latest()
                    break
                }
            }
        }
    }
}

private const val TAP_MAX_MS = 900L

@Composable
private fun Arrow(left: Boolean, color: Color, modifier: Modifier, onTap: () -> Unit) {
    val press = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Canvas(
        modifier
            .fillMaxHeight()
            .graphicsLayer { translationX = press.value * (if (left) -10f else 10f) }
            .cleanTap {
                scope.hop(press)
                onTap()
            },
    ) {
        val r = size.minDimension * 0.36f
        drawFeltCircle(color, r, center)
        val w = r * 0.42f
        val dir = if (left) -1f else 1f
        val chevron = Path().apply {
            moveTo(center.x - dir * w * 0.5f, center.y - w)
            lineTo(center.x + dir * w * 0.6f, center.y)
            lineTo(center.x - dir * w * 0.5f, center.y + w)
        }
        drawPath(chevron, Palette.ink.copy(alpha = 0.7f), style = Stroke(r * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun BarItem(board: Board, look: Look, selected: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(board) { pop.snapTo(0.7f); pop.animateTo(1f, Bouncy) }
    Canvas(
        modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = if (selected) 1f else 0.75f }
            .cleanTap(onPick),
    ) {
        val d = size.minDimension * (if (selected) 0.98f else 0.72f)
        if (selected) drawFeltCircle(look.paint(board.color), d * 0.5f, center)
        drawBoardIcon(board, center, d)
    }
}

fun Modifier.stitched(color: Color, radius: androidx.compose.ui.unit.Dp): Modifier = drawBehind {
    val inset = 7.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx() - inset),
        style = Stroke(
            width = 2.dp.toPx(),
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx())),
            cap = StrokeCap.Round,
        ),
    )
}

@Composable
fun Gap(height: Int) = Spacer(Modifier.height(height.dp))
