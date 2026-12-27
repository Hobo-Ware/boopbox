package dev.hoboware.boopbox.boards

import android.graphics.BlurMaskFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberPlace
import dev.hoboware.boopbox.ui.BAR_SPACE
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.LocalLook
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFilling
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.hopPose
import dev.hoboware.boopbox.ui.lit
import dev.hoboware.boopbox.ui.onEachDown
import dev.hoboware.boopbox.ui.rememberFloaters
import dev.hoboware.boopbox.ui.spriteSize
import dev.hoboware.boopbox.ui.underTheBar
import dev.hoboware.boopbox.ui.wiggle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val inks = listOf(
    Color(0xFFE2553F), Color(0xFFF39237), Color(0xFFF6D04D), Color(0xFF6BA96B), Color(0xFF5B9BD5), Color(0xFF8E63C7),
)
private val pots = listOf(Color(0xFFE2553F), Color(0xFFF6D04D), Color(0xFF6BA96B), Color(0xFF5B9BD5)).map { it to lit(it) }
private val potClay = lit(Color(0xFFF2E3CB))
private val sheet = Color(0xFFFFFDF6)
private val trayColor = Color(0xFFFFF8EC)

private const val MAGIC = -2
private const val RAINBOW = -1
private const val PULSE_EVERY_PX = 70f
private const val MASK_SCALE = 6
private const val LINES_ON_A_SHEET = 12
private const val SHEETS = 5
private const val BRUSH = 0.15f
private const val AWAKE_AT = 0.42f
private const val HOP_MS = 620
private const val WAVE_GAP_MS = 130L

private val TRAY = 84.dp
private val STROKE = 30.dp

private const val PALE = 0.62f
private val pale = (255f * PALE).let { white ->
    val kept = 1f - PALE
    ColorFilter.colorMatrix(
        ColorMatrix(floatArrayOf(kept, 0f, 0f, 0f, white, 0f, kept, 0f, 0f, white * 0.98f, 0f, 0f, kept, 0f, white * 0.93f, 0f, 0f, 0f, 1f, 0f)),
    )
}

@Composable
fun DoodleBoard() {
    val toys = LocalToys.current
    var tool by remember { mutableIntStateOf(MAGIC) }
    Box(Modifier.underTheBar()) {
        Box(Modifier.fillMaxSize()) {
            Crossfade(tool == MAGIC, animationSpec = tween(320), label = "paint page") { magic -> if (magic) MagicPages() else PaintSheet(tool) }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = BAR_SPACE).fillMaxWidth().padding(horizontal = 10.dp).padding(bottom = 6.dp).height(TRAY)
                .drawBehind { drawFeltRoundRect(trayColor, Offset.Zero, size, 24.dp.toPx(), 0.4f) }
                .padding(horizontal = 4.dp),
        ) {
            fun pick(next: Int, rate: Float) {
                tool = next
                toys.buzz.play(Feel.TAP)
                toys.sounds.play("tok", volume = 0.5f, rate = rate)
            }
            Tool(tool == MAGIC, Modifier.weight(1f), { pick(MAGIC, 1.2f) }) { drawMagicTile() }
            Tool(tool == RAINBOW, Modifier.weight(1f), { pick(RAINBOW, 0.85f) }) { drawPot(null, potClay) }
            pots.forEachIndexed { i, (ink, light) ->
                Tool(tool == i, Modifier.weight(1f), { pick(i, 0.9f + i * 0.06f) }) { drawPot(ink, light) }
            }
        }
    }
}

@Composable
private fun Tool(chosen: Boolean, modifier: Modifier, onPick: () -> Unit, draw: DrawScope.() -> Unit) {
    val lift by animateFloatAsState(if (chosen) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "tool")
    Canvas(
        modifier.fillMaxHeight().onEachDown { onPick() }.graphicsLayer {
            scaleX = 0.84f + lift * 0.26f
            scaleY = 0.84f + lift * 0.26f
            translationY = -lift * 9.dp.toPx()
        },
    ) { draw() }
}

private fun DrawScope.drawPot(ink: Color?, light: ColorFilter?) {
    val back = Art["tidy_basket"] ?: return
    val front = Art["tidy_basket_front"] ?: return
    val wide = size.width * 0.96f
    val tall = spriteSize(back, wide).height
    val foot = Offset(center.x, center.y + tall / 2)
    drawStanding(back, foot, wide, light = light)
    val paint = Rect(center.x - wide * 0.40f, foot.y - tall * 0.86f, center.x + wide * 0.40f, foot.y - tall * 0.40f)
    if (ink == null) {
        inks.forEachIndexed { i, color -> drawArc(color, i * 60f - 90f, 61f, true, paint.topLeft, paint.size) }
    } else {
        drawOval(lerp(ink, Color.White, 0.16f), paint.topLeft, paint.size)
    }
    drawOval(Color.White.copy(alpha = 0.4f), Offset(paint.left + paint.width * 0.2f, paint.top + paint.height * 0.18f), Size(paint.width * 0.26f, paint.height * 0.2f))
    drawStanding(front, foot, wide, light = light, shadow = 0f)
}

private fun DrawScope.drawMagicTile() {
    val image = Art["duck"] ?: return
    val box = size.width * 0.8f
    val foot = Offset(center.x, center.y + spriteSize(image, box).height / 2)
    val card = Size(size.width * 0.96f, size.width * 1.1f)
    val corner = center - Offset(card.width / 2, card.height / 2)
    drawFeltRoundRect(Color(0xFFDDEBCF), corner, card, card.width * 0.2f)
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, -size.height, center.x, size.height * 2)
    drawFeltRoundRect(Color(0xFF7DBB5C), corner, card, card.width * 0.2f)
    drawContext.canvas.restore()
    drawStanding(image, foot, box, light = pale)
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, -size.height, center.x, size.height * 2)
    drawStanding(image, foot, box, shadow = 0f)
    drawContext.canvas.restore()
}

private class Friend(val picture: String, val foot: Offset) {
    var awake by mutableStateOf(false)
    val colour = Animatable(0f)
    val hop = Animatable(0f)
}

@Composable
private fun MagicPages() {
    val prefs = LocalToys.current.prefs
    var turn by remember { mutableIntStateOf(prefs.nextTurn("paint_page")) }
    AnimatedContent(
        turn,
        transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) using SizeTransform(clip = false) },
        label = "magic page",
    ) { shown -> MagicPage(paintPages[shown % paintPages.size]) { turn = prefs.nextTurn("paint_page") } }
}

@Composable
private fun MagicPage(page: PaintPage, onDone: () -> Unit) {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val floaters = rememberFloaters()
    val place = rememberPlace(page.place, LocalLook.current.id)
    var area by remember { mutableStateOf(IntSize.Zero) }
    var version by remember { mutableIntStateOf(0) }
    val friends = remember { page.friends.shuffled(Random).zip(friendFeet, ::Friend) }
    val bloom = remember { Animatable(0f) }
    val reach = area.width * BRUSH
    val covered = with(LocalDensity.current) { (BAR_SPACE + TRAY + 6.dp).toPx() }
    val rubbed = remember(area) { Rubbed(area.width.toFloat(), area.height.toFloat(), cell = area.width / 18f + 1f) }
    val mask = remember(area) { if (area == IntSize.Zero) null else ImageBitmap(area.width / MASK_SCALE, area.height / MASK_SCALE) }
    val brush = remember(mask) { mask?.let(::Canvas) }
    val stroke = remember(area) {
        Paint().apply {
            color = Color.Black
            strokeCap = StrokeCap.Round
            if (reach > 0f) asFrameworkPaint().maskFilter = BlurMaskFilter(reach * 0.3f / MASK_SCALE, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val layer = remember { Paint() }

    fun box() = area.width * FRIEND_SIZE
    fun footOf(friend: Friend) = Offset(friend.foot.x * area.width, friend.foot.y * (area.height - covered))
    fun frameOf(friend: Friend) = footOf(friend).let { Rect(it.x - box() * 0.42f, it.y - box() * 0.9f, it.x + box() * 0.42f, it.y) }

    fun hop(friend: Friend) = scope.launch {
        friend.hop.snapTo(0f)
        friend.hop.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
    }

    fun finish() = scope.launch {
        delay(700)
        bloom.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        toys.cheer()
        repeat(2) {
            friends.forEachIndexed { i, friend ->
                launch {
                    delay(i * WAVE_GAP_MS)
                    floaters.burst(frameOf(friend).topCenter, Color(0xFFE88AA0), FloaterKind.HEART, count = 1)
                    hop(friend)
                }
            }
            delay(HOP_MS + friends.size * WAVE_GAP_MS + 200L)
        }
        delay(1_600)
        onDone()
    }

    fun wake(friend: Friend) {
        friend.awake = true
        scope.launch { friend.colour.animateTo(1f, tween(240)) }
        hop(friend)
        toys.sounds.play("plink_${friends.count { it.awake } * 2}", volume = 0.6f)
        toys.sayName(friend.picture)
        toys.buzz.play(Feel.animal(friend.picture))
        floaters.burst(frameOf(friend).topCenter, Color(0xFFF2C14B), FloaterKind.STAR)
        if (friends.all { it.awake }) finish()
    }

    fun rub(from: Offset, to: Offset) {
        val canvas = brush ?: return
        stroke.strokeWidth = reach * 2 / MASK_SCALE
        canvas.drawLine(from / MASK_SCALE.toFloat(), to / MASK_SCALE.toFloat() + Offset(0.1f, 0f), stroke)
        val steps = ((to - from).getDistance() / (reach * 0.5f)).toInt() + 1
        repeat(steps) { rubbed.rub(from + (to - from) * ((it + 1f) / steps), reach) }
        friends.filter { !it.awake && rubbed.share(frameOf(it)) >= AWAKE_AT }.forEach(::wake)
        version++
    }

    val handler = object : Fingers {
        val last = HashMap<PointerId, Offset>()
        val travelled = HashMap<PointerId, Float>()

        override fun down(id: PointerId, at: Offset) {
            last[id] = at
            val touched = friends.firstOrNull { it.awake && frameOf(it).contains(at) }
            if (touched != null) {
                hop(touched)
                toys.sayName(touched.picture)
                toys.buzz.play(Feel.animal(touched.picture))
            } else {
                toys.sounds.play("swish", volume = 0.35f, rate = 0.9f + Random.nextFloat() * 0.25f)
                toys.buzz.play(Feel.SOFT)
            }
            rub(at, at)
        }

        override fun move(id: PointerId, at: Offset) {
            val from = last[id] ?: return
            val step = (at - from).getDistance()
            if (step < 3f) return
            last[id] = at
            rub(from, at)
            val far = (travelled[id] ?: 0f) + step
            travelled[id] = if (far > PULSE_EVERY_PX) 0f.also { toys.buzz.pulse(10) } else far
        }

        override fun up(id: PointerId) {
            last.remove(id)
            travelled.remove(id)
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
        val backdrop = place ?: return@Canvas
        val painted = mask ?: return@Canvas
        version
        val whole = Rect(Offset.Zero, size)
        val box = box()
        drawFilling(backdrop, whole, cutTop = page.cutTop, light = pale)
        friends.forEach { friend -> if (friend.colour.value < 1f) Art[friend.picture]?.let { drawStanding(it, footOf(friend), box, light = pale, shadow = 0.12f) } }
        if (bloom.value < 1f) {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(whole, layer)
                drawImage(painted, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
                drawFilling(backdrop, whole, cutTop = page.cutTop, blend = BlendMode.SrcIn)
                friends.forEach { friend -> if (friend.colour.value < 1f) Art[friend.picture]?.let { drawStanding(it, footOf(friend), box, shadow = 0f, blend = BlendMode.SrcAtop) } }
                canvas.restore()
            }
        }
        if (bloom.value > 0f) drawFilling(backdrop, whole, cutTop = page.cutTop, alpha = bloom.value)
        friends.forEach { friend ->
            if (friend.colour.value > 0f) Art[friend.picture]?.let { drawStanding(it, footOf(friend), box, hopPose(friend.hop.value, 0.3f), alpha = friend.colour.value) }
        }
        drawFloaters(floaters, size.width * 0.09f)
    }
}

private class Streak(val color: Color, val from: Offset, val to: Offset) {
    val dark = dark(color)
    val light = lerp(color, Color.White, 0.16f)
    val ridge = lerp(color, dark, 0.45f)
}

private class Splat(val color: Color, val at: Offset, val size: Float, seed: Int) {
    val shape = Path()

    init {
        val rng = Random(seed)
        val points = List(SPLASH_POINTS) { i ->
            val reach = size * (if (i % 2 == 0) 0.82f + rng.nextFloat() * 0.1f else 0.95f + rng.nextFloat() * rng.nextFloat() * 0.95f)
            val angle = 2 * PI.toFloat() * (i + (rng.nextFloat() - 0.5f) * 0.55f) / SPLASH_POINTS
            at + Offset(cos(angle), sin(angle)) * reach
        }
        val first = (points.last() + points.first()) / 2f
        shape.moveTo(first.x, first.y)
        points.forEachIndexed { i, point ->
            val next = (point + points[(i + 1) % points.size]) / 2f
            shape.quadraticTo(point.x, point.y, next.x, next.y)
        }
        shape.close()
        repeat(4) {
            val angle = rng.nextFloat() * 2 * PI.toFloat()
            val middle = at + Offset(cos(angle), sin(angle)) * size * (1.45f + rng.nextFloat() * 0.35f)
            shape.addOval(Rect(middle, size * (0.08f + rng.nextFloat() * 0.1f)))
        }
    }

    private companion object {
        const val SPLASH_POINTS = 14
    }
}

private class Line(start: Offset, val rainbowFrom: Int?, val ink: Color, val splat: Splat) {
    val streaks = ArrayList<Streak>()
    var last = start
        private set
    private var end = start

    fun moveTo(at: Offset, piece: Float) {
        val middle = (last + at) / 2f
        val from = end
        val pieces = ((middle - from).getDistance() / piece).roundToInt().coerceIn(1, 24)
        repeat(pieces) { i ->
            val t = (i + 1f) / pieces
            add(from * ((1 - t) * (1 - t)) + last * (2 * t * (1 - t)) + middle * (t * t))
        }
        last = at
    }

    fun lift() = add(last)

    private fun add(to: Offset) {
        if (to == end) return
        streaks.add(Streak(rainbowFrom?.let { rainbow(it * RAINBOW_STEPS + streaks.size) } ?: ink, end, to))
        end = to
    }
}

private const val SWEEP_MS = 850
private const val SWEEP_TURNS = 7f

private class Unswept(private val swept: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rectangle(Rect(0f, 0f, size.width * (1f - (swept / 0.88f).coerceAtMost(1f)), size.height))
}

private const val RAINBOW_STEPS = 10
private const val PIECE = 0.18f

private fun rainbow(step: Int): Color {
    val from = inks[step / RAINBOW_STEPS % inks.size]
    val to = inks[(step / RAINBOW_STEPS + 1) % inks.size]
    return lerp(from, to, step % RAINBOW_STEPS / RAINBOW_STEPS.toFloat())
}

private fun dark(color: Color) = lerp(color, Color(0xFF3B1E14), 0.22f)

private fun DrawScope.drawSplat(splat: Splat) {
    drawContext.canvas.save()
    drawContext.canvas.translate(0f, splat.size * 0.09f)
    drawPath(splat.shape, dark(splat.color))
    drawContext.canvas.restore()
    drawPath(splat.shape, splat.color)
    drawOval(Color.White.copy(alpha = 0.35f), splat.at + Offset(-splat.size * 0.5f, -splat.size * 0.55f), Size(splat.size * 0.5f, splat.size * 0.28f))
}

private inline fun DrawScope.drawStreaks(line: Line, down: Float, width: Float, paint: (Streak) -> Color) {
    val shift = Offset(0f, down)
    line.streaks.forEach { drawLine(paint(it), it.from + shift, it.to + shift, width, StrokeCap.Round) }
}

private fun DrawScope.drawLine(line: Line, width: Float) {
    drawSplat(line.splat)
    drawStreaks(line, width * 0.07f, width) { it.dark }
    drawStreaks(line, 0f, width) { it.color }
    drawStreaks(line, -width * 0.2f, width * 0.24f) { it.light }
    drawStreaks(line, width * 0.24f, width * 0.1f) { it.ridge }
}

@Composable
private fun PaintSheet(tool: Int) {
    val toys = LocalToys.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val width = with(density) { STROKE.toPx() }
    val ink by rememberUpdatedState(tool)
    var area by remember { mutableStateOf(IntSize.Zero) }
    var version by remember { mutableIntStateOf(0) }
    val sweep = remember { Animatable(0f) }
    val dry = remember { mutableStateListOf<List<Line>>() }
    val wet = remember { LinkedHashMap<PointerId, Line>() }
    var strokes by remember { mutableIntStateOf(0) }

    fun wipe() {
        if (strokes == 0 || sweep.isRunning) return
        toys.sounds.play("wipe")
        toys.buzz.play(Feel.WIPE)
        scope.launch {
            sweep.animateTo(1f, tween(SWEEP_MS, easing = LinearEasing))
            dry.clear()
            strokes = 0
            sweep.snapTo(0f)
        }
    }

    DisposableEffect(Unit) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val shakes = ArrayDeque<Long>()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val g = sqrt(x * x + y * y + z * z)
                if (g > 19f) {
                    val now = SystemClock.uptimeMillis()
                    if (shakes.lastOrNull()?.let { now - it < 120 } == true) return
                    shakes.addLast(now)
                    while (shakes.isNotEmpty() && now - shakes.first() > 900) shakes.removeFirst()
                    if (shakes.size >= 3) {
                        shakes.clear()
                        wipe()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accel != null) sensors.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensors?.unregisterListener(listener) }
    }

    fun dryOut(line: Line) {
        val top = dry.lastOrNull()
        if (top == null || top.size == LINES_ON_A_SHEET) dry.add(listOf(line)) else dry[dry.lastIndex] = top + line
        if (dry.size > SHEETS) dry.removeAt(0)
    }

    val handler = object : Fingers {
        val travelled = HashMap<PointerId, Float>()

        override fun down(id: PointerId, at: Offset) {
            val first = Random.nextInt(inks.size).takeIf { ink == RAINBOW }
            val color = first?.let { inks[it] } ?: pots.getOrNull(ink)?.first ?: inks.first()
            wet[id] = Line(at, first, color, Splat(color, at, width * 0.82f, seed = strokes))
            strokes++
            toys.sounds.play("swish", volume = 0.35f, rate = 0.9f + (strokes % 5) * 0.05f)
            toys.buzz.play(Feel.SOFT)
            travelled[id] = 0f
            version++
        }

        override fun move(id: PointerId, at: Offset) {
            val line = wet[id] ?: return
            val step = (at - line.last).getDistance()
            if (step < width * PIECE) return
            line.moveTo(at, width * PIECE)
            val far = (travelled[id] ?: 0f) + step
            travelled[id] = if (far > PULSE_EVERY_PX) 0f.also { toys.buzz.pulse(10) } else far
            version++
        }

        override fun up(id: PointerId) {
            wet.remove(id)?.let { it.lift(); dryOut(it) }
            travelled.remove(id)
            version++
        }
    }

    Box(Modifier.fillMaxSize().padding(bottom = BAR_SPACE + TRAY + 14.dp).padding(horizontal = 10.dp).padding(top = 8.dp)) {
        Box(Modifier.fillMaxSize().drawBehind { drawFeltRoundRect(sheet, Offset.Zero, size, 26.dp.toPx(), 0.5f) }.clip(RoundedCornerShape(26.dp))) {
            dry.forEach { lines ->
                Canvas(Modifier.fillMaxSize().graphicsLayer { clip = true; shape = Unswept(sweep.value); compositingStrategy = CompositingStrategy.Offscreen }) {
                    lines.forEach { drawLine(it, width) }
                }
            }
            Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(area, handler)) {
                version
                wet.values.forEach { drawLine(it, width) }
            }
        }
        Sponge(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(72.dp).graphicsLayer {
                val t = sweep.value
                val away = (t * 8f).coerceAtMost(1f) * ((1f - t) * 8f).coerceIn(0f, 1f)
                translationX = -t.coerceAtMost(0.88f) * (area.width - size.width) * if (t > 0.88f) (1f - t) / 0.12f else 1f
                translationY = away * area.height * (0.42f - 0.42f * cos(t * SWEEP_TURNS * PI.toFloat()))
                scaleX = 1f + away * 0.7f
                scaleY = 1f + away * 0.7f
            },
        ) {
            wipe()
            if (strokes == 0) toys.buzz.play(Feel.SOFT)
        }
    }
}

@Composable
private fun Sponge(modifier: Modifier, onWipe: () -> Unit) {
    val wiggle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Canvas(
        modifier
            .graphicsLayer { rotationZ = wiggle.value * 14f }
            .onEachDown { scope.wiggle(wiggle); onWipe() },
    ) {
        val w = size.width * 0.86f
        val h = size.height * 0.62f
        drawFeltRoundRect(Color(0xFFF4D35E), Offset((size.width - w) / 2f, (size.height - h) / 2f), Size(w, h), h * 0.3f)
        repeat(4) { k ->
            drawCircle(Color(0xFFD9B23F), w * 0.06f, Offset(size.width * (0.28f + 0.15f * k), size.height * (0.42f + 0.1f * (k % 2))))
        }
    }
}
