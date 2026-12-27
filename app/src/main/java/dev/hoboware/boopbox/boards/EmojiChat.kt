package dev.hoboware.boopbox.boards

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Stickers
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.play.rememberSticker
import dev.hoboware.boopbox.ui.Bouncy
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.rounded
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val paper = Color(0xFFFFF8EC)
private val mineColor = Color(0xFFCFEBD9)
private val sendColor = Color(0xFF3FA8A0)
private val quietColor = Color(0xFFCFC3B2)

private const val KEYS_IN_ROW = 6
private const val LONGEST_MESSAGE = 6
private const val KEPT_MESSAGES = 6
private const val FLIGHT_MS = 380
private const val FLIGHTS_AT_ONCE = 3
private const val GONE_WHEN_CUT = 0.35f
private const val TYPING_MS = 1_300L
private const val FACE = "face"

private val KEY_ROW = 60.dp
private val STICKER = 128.dp
private val STICKER_ROW = STICKER + 6.dp
private val DOTS_ROW = 56.dp
private val FADED_EDGE = 16.dp
private val eraseColor = Color(0xFFF1D9CC)
private val openShelfColor = Color(0xFF9AD6C6)

private class Typed(val emoji: Emoji) {
    val pop = Animatable(0.4f)
}

@Stable
private class Message(val mine: Boolean, val friend: String, sticker: Sticker? = null, val glyphs: List<Emoji> = emptyList()) {
    var sticker by mutableStateOf(sticker)
    val open = Animatable(0f)
    val grown = Animatable(0f)
    val wiggle = Animatable(0f)
    var bounds by mutableStateOf(Rect.Zero)
    var landed by mutableStateOf(true)
    val emojis get() = sticker?.emojis ?: glyphs
    val isTyping get() = !mine && sticker == null
}

private class Flight(val message: Message, val from: Rect) {
    val travelled = Animatable(0f)
}

internal fun nameOf(emoji: Emoji, has: (String) -> Boolean): String? =
    listOf("emoji_${emoji.word}", "word_${emoji.word}", "noun_${emoji.word}", "animal_${emoji.word}").firstOrNull(has)

private fun Toys.sayEmojis(emojis: List<Emoji>) {
    val sound = emojis.firstOrNull { it.isFriend }?.sound ?: emojis.firstOrNull()?.sound ?: return
    val names = emojis.mapNotNull { nameOf(it, sounds::has) }.toTypedArray()
    if (sound.startsWith("call_")) {
        sounds.call(sound, volume = 0.8f)
        sounds.say(*names, interrupt = true, afterMs = sounds.lengthOf(sound) + 120)
    } else {
        sounds.play(sound, volume = 0.6f)
        sounds.say(*names, interrupt = emojis.size > 1, afterMs = 120)
    }
}

@Composable
internal fun EmojiChat(onLetters: () -> Unit) {
    val toys = LocalToys.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val stickers = remember { Stickers.names(context).filterNot { it.endsWith("_$FACE") }.map(Sticker::of) }
    val friend = remember { chatFriends[(toys.prefs.nextTurn("chat") * 5) % chatFriends.size] }
    val messages = remember {
        mutableStateListOf(Message(mine = false, friend = friend, sticker = Sticker(friend, "laugh")))
    }
    val typed = remember { mutableStateListOf<Typed>() }
    val flights = remember { mutableStateListOf<Flight>() }
    var offered by remember { mutableStateOf(suggest(emptyList(), stickers, emptyList(), Random)) }
    var board by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(Unit) {
        messages.first().open.snapTo(1f)
        messages.first().grown.snapTo(1f)
    }

    fun receive() {
        if (messages.any { it.isTyping }) return
        val answer = Message(mine = false, friend = friend)
        messages.add(answer)
        scope.launch { answer.open.animateTo(1f, tween(180)) }
        scope.launch {
            delay(TYPING_MS)
            val doings = messages.last { it.mine }.emojis.filterNot { it.isFriend }.map { it.word }
            val previous = messages.lastOrNull { !it.mine && it != answer }?.sticker
            val sticker = reply(friend, doings, previous, stickers, Random)
            Stickers.load(context, sticker.name)
            answer.sticker = sticker
            if (typed.isEmpty()) offered = suggest(emptyList(), stickers, offered, Random)
            toys.sounds.play("pop_2", volume = 0.6f)
            toys.buzz.play(Feel.POP)
            answer.grown.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f))
        }
    }

    fun post(message: Message) {
        messages.add(messages.indexOfFirst { it.isTyping }.takeIf { it >= 0 } ?: messages.size, message)
        while (messages.size > KEPT_MESSAGES) messages.removeAt(0)
        toys.sounds.play("whoosh", volume = 0.5f, rate = 1.15f)
        scope.launch { message.grown.animateTo(1f, tween(if (message.landed) 260 else 200, easing = FastOutSlowInEasing)) }
        receive()
    }

    fun sendSticker(sticker: Sticker, slot: Int, from: Rect): Boolean {
        toys.buzz.play(Feel.TAP)
        if (flights.size >= FLIGHTS_AT_ONCE) return false
        val message = Message(mine = true, friend = friend, sticker = sticker)
        message.landed = false
        val flight = Flight(message, from)
        flights.add(flight)
        post(message)
        toys.sayEmojis(sticker.emojis)
        scope.launch {
            flight.travelled.animateTo(1f, tween(FLIGHT_MS, easing = LinearEasing))
            message.landed = true
            flights.remove(flight)
            if (offered[slot] == sticker) {
                val fresh = suggest(typed.map { it.emoji }, stickers, offered, Random).firstOrNull { it !in offered }
                    ?: stickers.filter { it.friend == sticker.friend && it !in offered }.random()
                offered = offered.mapIndexed { i, old -> if (i == slot) fresh else old }
            }
            scope.wiggle(message.wiggle)
            toys.buzz.play(Feel.SOFT)
            val kind = if (sticker.doing == "music") FloaterKind.NOTE else if (sticker.doing == "heart") FloaterKind.HEART else FloaterKind.STAR
            val color = if (kind == FloaterKind.HEART) Color(0xFFE88AA0) else Color(0xFFF2C14B)
            val sent = message.bounds.translate(-board.left, -board.top)
            if (sent.top < 0f) return@launch
            floaters.burst(Offset(sent.left + sent.width * 0.12f, sent.top + sent.height * 0.1f), color, kind, count = 2)
            floaters.burst(Offset(sent.right - sent.width * 0.12f, sent.top + sent.height * 0.1f), color, kind, count = 2)
        }
        return true
    }

    fun type(emoji: Emoji) {
        if (typed.size == LONGEST_MESSAGE) typed.removeAt(0)
        val glyph = Typed(emoji)
        typed.add(glyph)
        scope.launch { glyph.pop.animateTo(1f, Bouncy) }
        offered = suggest(typed.map { it.emoji }, stickers, offered, Random)
        toys.buzz.play(if (emoji.isFriend) Feel.animal(emoji.word) else Feel.POP)
        toys.sayEmojis(listOf(emoji))
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { board = it.boundsInRoot() }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Conversation(messages, Modifier.weight(1f).fillMaxWidth()) { message ->
                scope.wiggle(message.wiggle)
                toys.buzz.play(Feel.TAP)
                toys.sayEmojis(message.emojis)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth()
                    .drawBehind { drawFeltRoundRect(paper, Offset.Zero, size, 24.dp.toPx(), 0.4f) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                Row(Modifier.fillMaxWidth().aspectRatio(SUGGESTED.toFloat()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    offered.forEachIndexed { i, sticker ->
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            Offer(sticker, i) { shown, from -> sendSticker(shown, i, from) }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                MessageLine(typed) {
                    if (typed.isEmpty()) {
                        toys.buzz.play(Feel.SOFT)
                        toys.sounds.play("tok", volume = 0.4f)
                    } else {
                        toys.buzz.play(Feel.TAP)
                        post(Message(mine = true, friend = friend, glyphs = typed.map { it.emoji }))
                        typed.clear()
                    }
                }
                EmojiKeys(
                    onPress = { toys.buzz.play(Feel.SOFT) },
                    onType = ::type,
                    onLetters = onLetters,
                    onErase = {
                        typed.removeLastOrNull()
                        toys.sounds.play("tok", volume = 0.5f, rate = 0.8f)
                        toys.buzz.play(Feel.TAP)
                    },
                )
            }
        }
        flights.forEach { flight -> key(flight) { FlyingSticker(flight, board) } }
        Canvas(Modifier.fillMaxSize()) { drawFloaters(floaters, size.width * 0.09f) }
    }
}

@Composable
private fun StickerPicture(sticker: Sticker, modifier: Modifier = Modifier) = StickerPicture(sticker.name, modifier)

@Composable
private fun StickerPicture(name: String, modifier: Modifier = Modifier) {
    val image = rememberSticker(name)
    Canvas(modifier) {
        val picture = image ?: return@Canvas
        val scale = minOf(size.width / picture.width, size.height / picture.height)
        val shown = IntSize((picture.width * scale).roundToInt(), (picture.height * scale).roundToInt())
        val at = IntOffset(((size.width - shown.width) / 2).roundToInt(), ((size.height - shown.height) / 2).roundToInt())
        val drop = IntOffset(0, (size.height * 0.018f).roundToInt().coerceAtLeast(1))
        drawImage(picture, dstOffset = at + drop, dstSize = shown, alpha = 0.22f, colorFilter = ColorFilter.tint(Color(0xFF3E2A22)), filterQuality = FilterQuality.Medium)
        drawImage(picture, dstOffset = at, dstSize = shown, filterQuality = FilterQuality.Medium)
    }
}

@Composable
private fun Offer(target: Sticker, place: Int, onSend: (Sticker, Rect) -> Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pop = remember { Animatable(0f) }
    val wiggle = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(target) }
    var gone by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(target) {
        Stickers.load(context, target.name)
        delay(place * 45L)
        shown = target
        gone = false
        pop.snapTo(0.55f)
        pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
    }
    StickerPicture(
        shown,
        Modifier.fillMaxSize()
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .onEachDown {
                if (!gone && onSend(shown, bounds)) gone = true else scope.wiggle(wiggle)
            }
            .graphicsLayer {
                val scale = pop.value * (1f + wiggle.value * 0.08f)
                scaleX = scale
                scaleY = scale
                rotationZ = (1f - pop.value) * -14f + wiggle.value * 6f
                alpha = if (gone) 0f else 1f
            }
            .padding(3.dp),
    )
}

@Composable
private fun FlyingSticker(flight: Flight, board: Rect) {
    val sticker = flight.message.sticker ?: return
    val side = with(LocalDensity.current) { STICKER.toPx() }
    StickerPicture(
        sticker,
        Modifier.size(STICKER).graphicsLayer {
            val t = FastOutSlowInEasing.transform(flight.travelled.value)
            val end = flight.message.bounds.center.let { it.copy(y = it.y.coerceAtLeast(board.top + side / 2)) }
            val at = lerp(flight.from.center, end, t) - board.topLeft
            val arc = sin(t * PI.toFloat())
            translationX = at.x - side / 2
            translationY = at.y - side / 2 - arc * side * 0.35f
            val scale = flight.from.width / side * (1f - t) + t + arc * 0.14f
            scaleX = scale
            scaleY = scale
            rotationZ = arc * 9f
        },
    )
}

@Composable
private fun Conversation(messages: List<Message>, modifier: Modifier, onTap: (Message) -> Unit) {
    var top by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .onGloballyPositioned { top = it.positionInRoot().y }
            .drawBehind { drawFeltRoundRect(Color(0xFFF7EBD8), Offset.Zero, size, 26.dp.toPx(), 0.5f) }
            .clip(RoundedCornerShape(26.dp))
            .fadedEdges(FADED_EDGE)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Bottom, unbounded = true).padding(bottom = 8.dp)) {
            messages.forEach { message ->
                key(message) {
                    Box(Modifier.leaving { top }) { if (message.mine) OwnMessage(message, onTap) else FriendMessage(message, onTap) }
                }
            }
        }
    }
}

private fun Modifier.fadedEdges(edge: Dp, top: () -> Float = { 1f }, bottom: () -> Float = { 0f }) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val deep = edge.toPx()
        val above = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), endY = deep)
        val below = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = size.height - deep, endY = size.height)
        onDrawWithContent {
            drawContent()
            drawRect(above, size = Size(size.width, deep), alpha = top().coerceIn(0f, 1f), blendMode = BlendMode.DstOut)
            drawRect(below, Offset(0f, size.height - deep), Size(size.width, deep), alpha = bottom().coerceIn(0f, 1f), blendMode = BlendMode.DstOut)
        }
    }

private fun Modifier.leaving(top: () -> Float) = composed {
    var y by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    onGloballyPositioned { y = it.positionInRoot().y }
        .graphicsLayer { alpha = (1f - (top() - y) / (STICKER.toPx() * GONE_WHEN_CUT)).coerceIn(0f, 1f) }
}

private fun GraphicsLayerScope.posed(message: Message, shown: Float) {
    val shake = message.wiggle.value
    scaleX = shown * (1f + shake * 0.08f)
    scaleY = shown * (1f - shake * 0.06f)
    rotationZ = shake * 7f * sin(shake * 16f)
}

private fun Modifier.growing(open: () -> Float) = layout { measurable, constraints ->
    val full = measurable.measure(constraints)
    val height = (full.height * open().coerceAtLeast(0f)).roundToInt()
    layout(full.width, height) { full.place(0, height - full.height) }
}

@Composable
private fun OwnMessage(message: Message, onTap: (Message) -> Unit) {
    Row(
        Modifier.fillMaxWidth().growing { message.grown.value }.padding(top = 6.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        val sticker = message.sticker
        val pose = Modifier
            .onGloballyPositioned { message.bounds = Rect(it.positionInRoot(), it.size.toSize()) }
            .graphicsLayer {
                posed(message, if (sticker != null) 1f else message.grown.value)
                alpha = if (message.landed) 1f else 0f
            }
            .onEachDown(message) { onTap(message) }
        if (sticker != null) StickerPicture(sticker, pose.size(STICKER)) else GlyphBubble(message.glyphs, pose)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlyphBubble(glyphs: List<Emoji>, modifier: Modifier) {
    val alone = glyphs.size == 1
    FlowRow(
        modifier
            .widthIn(max = 200.dp)
            .background(if (alone) Color.Transparent else mineColor, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 24.dp, bottomEnd = 6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        maxItemsInEachRow = 3,
    ) {
        glyphs.forEach { BasicText(it.glyph, style = TextStyle(fontSize = if (alone) 84.sp else 42.sp)) }
    }
}

@Composable
private fun Avatar(friend: String) {
    Box(Modifier.padding(end = 6.dp, bottom = 4.dp).size(46.dp).background(Color(0xFFBFE0EA), CircleShape), contentAlignment = Alignment.Center) {
        StickerPicture("${friend}_$FACE", Modifier.size(40.dp))
    }
}

@Composable
private fun FriendMessage(message: Message, onTap: (Message) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .growing { lerp(DOTS_ROW / STICKER_ROW, 1f, message.grown.value) * message.open.value }
            .padding(top = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.graphicsLayer { alpha = message.open.value }) { Avatar(message.friend) }
        Box(Modifier.size(STICKER), contentAlignment = Alignment.BottomStart) {
            if (message.grown.value < 1f) TypingDots(Modifier.graphicsLayer { alpha = message.open.value * (2f - message.grown.value * 2f).coerceIn(0f, 1f) })
            message.sticker?.let { sticker ->
                StickerPicture(
                    sticker,
                    Modifier.fillMaxSize()
                        .onGloballyPositioned { message.bounds = Rect(it.positionInRoot(), it.size.toSize()) }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.2f, 0.9f)
                            posed(message, lerp(0.25f, 1f, message.grown.value))
                            alpha = (message.grown.value * 5f).coerceIn(0f, 1f)
                        }
                        .onEachDown(message) { onTap(message) },
                )
            }
        }
    }
}

@Composable
private fun TypingDots(modifier: Modifier) {
    val beat by rememberInfiniteTransition(label = "dots").animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "dots")
    Canvas(modifier.padding(bottom = 4.dp).size(72.dp, 44.dp).background(Color.White, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 22.dp))) {
        repeat(3) { i ->
            val hop = sin(((beat - i * 0.16f).mod(1f)) * 2f * PI.toFloat()).coerceAtLeast(0f)
            drawCircle(Color(0xFF9A8B7A), 4.5.dp.toPx(), Offset(size.width * (0.28f + i * 0.22f), size.height * (0.54f - hop * 0.18f)))
        }
    }
}

@Composable
private fun MessageLine(typed: List<Typed>, onSend: () -> Unit) {
    val wiggle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.weight(1f).height(48.dp).background(Color.White, RoundedCornerShape(24.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            typed.forEach { glyph ->
                key(glyph) {
                    BasicText(
                        glyph.emoji.glyph,
                        Modifier.graphicsLayer {
                            scaleX = glyph.pop.value
                            scaleY = glyph.pop.value
                        },
                        style = TextStyle(fontSize = 28.sp),
                    )
                }
            }
        }
        Canvas(
            Modifier.size(54.dp)
                .graphicsLayer { rotationZ = wiggle.value * 10f }
                .background(if (typed.isEmpty()) quietColor else sendColor, CircleShape)
                .onEachDown {
                    scope.wiggle(wiggle)
                    onSend()
                },
        ) { drawPlane() }
    }
}

private fun DrawScope.drawPlane() {
    val w = size.width
    val plane = Path().apply {
        moveTo(w * 0.30f, w * 0.28f)
        lineTo(w * 0.76f, w * 0.50f)
        lineTo(w * 0.30f, w * 0.72f)
        lineTo(w * 0.37f, w * 0.53f)
        lineTo(w * 0.56f, w * 0.50f)
        lineTo(w * 0.37f, w * 0.47f)
        close()
    }
    drawPath(plane, Color.White)
}

private class SteadyFinger(private val phone: ViewConfiguration, override val touchSlop: Float) : ViewConfiguration by phone

@Composable
private fun EmojiKeys(onPress: () -> Unit, onType: (Emoji) -> Unit, onLetters: () -> Unit, onErase: () -> Unit) {
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val rowPx = with(density) { KEY_ROW.toPx() }
    val edgePx = with(density) { FADED_EDGE.toPx() }
    val steady = LocalViewConfiguration.current.let { remember(it) { SteadyFinger(it, with(density) { 22.dp.toPx() }) } }
    val shelves = remember {
        val paint = Paint()
        emojiShelves.map { shelf -> EmojiShelf(shelf.icon, shelf.emojis.filter { paint.hasGlyph(it.glyph) }) }
    }
    val rows = remember { shelves.flatMap { it.emojis }.chunked(KEYS_IN_ROW) }
    val firstRows = remember { shelves.runningFold(0) { before, shelf -> before + shelf.emojis.size }.dropLast(1).map { it / KEYS_IN_ROW } }
    CompositionLocalProvider(LocalViewConfiguration provides steady) {
        Column(Modifier.fillMaxWidth().height(KEY_ROW * 3.55f)
            .fadedEdges(FADED_EDGE, top = { scroll.value / edgePx }, bottom = { (scroll.maxValue - scroll.value) / edgePx })
            .verticalScroll(scroll)) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().height(KEY_ROW)) {
                    row.forEach { emoji -> EmojiKeyView(emoji, Modifier.weight(1f), onPress, onType) }
                    repeat(KEYS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    val open = openShelf(scroll, firstRows, rowPx)
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        BottomKey(Modifier.weight(1.15f), Color.Transparent, onLetters) {
            BasicText(if (Language.current == Language.RU) "АБВ" else "ABC", style = rounded(18.sp))
        }
        shelves.forEachIndexed { i, shelf ->
            BottomKey(Modifier.weight(1f), if (i == open) openShelfColor else Color.Transparent, {
                onPress()
                scope.launch { scroll.animateScrollTo((firstRows[i] * rowPx).roundToInt(), spring(dampingRatio = 0.9f, stiffness = 300f)) }
            }) { BasicText(shelf.icon, style = TextStyle(fontSize = 27.sp)) }
        }
        Spacer(Modifier.size(8.dp))
        BottomKey(Modifier.weight(1.15f), eraseColor, onErase) { BasicText("⌫", style = rounded(24.sp)) }
    }
}

private fun openShelf(scroll: ScrollState, firstRows: List<Int>, rowPx: Float) =
    if (scroll.maxValue in 1..scroll.value) firstRows.lastIndex else firstRows.indexOfLast { it * rowPx <= scroll.value + rowPx * 0.5f }

@Composable
private fun BottomKey(modifier: Modifier, color: Color, onPress: () -> Unit, content: @Composable () -> Unit) {
    val press = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier.height(46.dp).padding(horizontal = 2.dp)
            .background(color, RoundedCornerShape(23.dp))
            .onEachDown {
                scope.wiggle(press)
                onPress()
            }
            .graphicsLayer {
                scaleX = 1f + press.value * 0.25f
                scaleY = 1f + press.value * 0.25f
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun EmojiKeyView(emoji: Emoji, modifier: Modifier, onPress: () -> Unit, onType: (Emoji) -> Unit) {
    var fingers by remember { mutableIntStateOf(0) }
    val lift by animateFloatAsState(if (fingers > 0) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "key")
    Box(
        modifier.fillMaxSize().zIndex(lift)
            .pointerInput(emoji) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fingers = 1
                    onPress()
                    var change = down
                    while (change.pressed) {
                        change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                    }
                    fingers = 0
                    if (change.changedToUp()) onType(emoji)
                }
            }
            .graphicsLayer {
                scaleX = 1f + lift * 0.5f
                scaleY = 1f + lift * 0.5f
                translationY = -lift * 10.dp.toPx()
            },
        contentAlignment = Alignment.Center,
    ) { BasicText(emoji.glyph, style = TextStyle(fontSize = 36.sp)) }
}
