package dev.hoboware.boopbox.boards

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.Outcome
import dev.hoboware.boopbox.play.rememberClimber
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltRoundRect
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.rememberFloaters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class FishColor(val picture: String, val word: String, val paint: Color) {
    BLUE("fish", "color_blue", Color(0xFF3F8FD2)),
    RED("fish_red", "color_red", Color(0xFFE2553F)),
    YELLOW("fish_yellow", "color_yellow", Color(0xFFF6D04D)),
    GREEN("fish_green", "color_green", Color(0xFF6BA96B)),
    PINK("fish_pink", "color_pink", Color(0xFFEE8FA0)),
    PURPLE("fish_purple", "color_purple", Color(0xFF8E63C7)),
}

private const val SWIM_LAP_MS = 9000
private const val SWIM_REACH = 0.05f

internal class FishLevel(
    val count: Int,
    val reach: Float,
    val lapMs: Int,
    val catchReach: Float,
    val laps: List<Int> = listOf(1),
    val rise: Float = 0f,
    val weeds: Boolean = false,
    val shy: Int = 0,
    val bowls: Int = 1,
)

private const val SLOW_LAP_MS = SWIM_LAP_MS * 2
private val ownSpeeds = listOf(2, 3, 4)

internal fun fishLevel(level: Int) = when (level) {
    1 -> FishLevel(6, SWIM_REACH, SWIM_LAP_MS, 0.6f)
    2 -> FishLevel(8, SWIM_REACH, SWIM_LAP_MS, 0.6f)
    3 -> FishLevel(8, SWIM_REACH * 2f, SWIM_LAP_MS * 3 / 4, 0.6f)
    4 -> FishLevel(10, SWIM_REACH * 2f, SWIM_LAP_MS / 2, 0.45f)
    5 -> FishLevel(12, SWIM_REACH * 2f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds)
    6 -> FishLevel(12, SWIM_REACH * 2f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds, rise = 0.035f)
    7 -> FishLevel(10, SWIM_REACH * 3f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds, rise = 0.035f, weeds = true)
    8 -> FishLevel(10, SWIM_REACH * 2f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds, rise = 0.035f, shy = 4)
    9 -> FishLevel(8, SWIM_REACH * 2f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds, rise = 0.035f, bowls = 2)
    else -> FishLevel(9, SWIM_REACH * 3f, SLOW_LAP_MS, 0.45f, laps = ownSpeeds, rise = 0.035f, weeds = true, shy = 3, bowls = 3)
}

internal fun fishColors(level: FishLevel, rng: Random): List<FishColor> {
    val colors = if (level.bowls == 1) FishColor.entries.shuffled(rng) else bowlColors.shuffled(rng).take(level.bowls)
    return List(level.count) { colors[it % colors.size] }
}

private val bowlColors = listOf(FishColor.RED, FishColor.BLUE, FishColor.YELLOW)

private const val RUSHING = 0.9f

internal fun isRushing(moved: Float, unit: Float, elapsedMs: Long) =
    elapsedMs > 0 && moved / unit / elapsedMs * 1000f > RUSHING

internal class BowlLayout(val cols: Int, val step: Float)

internal fun bowlLayout(total: Int) = when {
    total <= 8 -> BowlLayout(4, 0.19f)
    total <= 10 -> BowlLayout(5, 0.155f)
    else -> BowlLayout(6, 0.13f)
}

private class Fish(val color: FishColor, val home: Offset, val seed: Float, val lap: Int, shy: Boolean) {
    var willDart = shy
    val dart = Animatable(0f)
    var bowl by mutableIntStateOf(0)
    var inBowl by mutableStateOf(false)
    var inNet by mutableStateOf(false)
    var slot by mutableIntStateOf(-1)
    val fly = Animatable(0f)
    var from = Offset.Zero
    var to = Offset.Zero
    val hop = Animatable(0f)
}

private class Splash(val at: Offset) {
    val grow = Animatable(0f)
}

private const val MAX_SPLASHES = 6

@Composable
fun FishBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    val climber = rememberClimber(Climb.FISHING)
    val swimming = remember(round) { fishLevel(climber.level) }
    var misses by remember(round) { mutableIntStateOf(0) }
    val fish = remember(round) {
        val colors = fishColors(swimming, Random)
        scatterSpots(swimming.count, Random, minGap = if (swimming.count > 10) 0.03f else 0.05f).mapIndexed { i, (x, y) ->
            Fish(colors[i], Offset(x, y * 0.62f + 0.02f), Random.nextFloat() * 6f, swimming.laps[i % swimming.laps.size], shy = i < swimming.shy)
        }
    }
    val bowlOwners = remember(round) { fish.map { it.color }.distinct().take(swimming.bowls) }
    var solved by remember(round) { mutableStateOf(false) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var net by remember { mutableStateOf<Offset?>(null) }
    val splashes = remember { mutableStateListOf<Splash>() }
    val floaters = rememberFloaters()
    val waves = rememberInfiniteTransition(label = "water")
    val bob by waves.animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart), label = "bob",
    )
    val swim by waves.animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(swimming.lapMs, easing = LinearEasing), RepeatMode.Restart), label = "swim",
    )

    val w = area.width.toFloat()
    val h = area.height.toFloat()
    val unit = minOf(w, h)
    val fishBox = unit * 0.2f
    val bowlBox = unit * if (swimming.bowls == 1) 0.46f else if (swimming.bowls == 2) 0.42f else 0.32f
    val bowls = List(swimming.bowls) { Offset(w * (it + 0.5f) / swimming.bowls, h - bowlBox * 0.56f) }
    val fishInBowl = fishBox * 0.5f * bowlBox / (unit * 0.46f)

    fun home(f: Fish) = Offset(
        (f.home.x + sin(swim * f.lap + f.seed) * swimming.reach + f.dart.value).coerceIn(0.11f, 0.89f) * w,
        (f.home.y + sin(swim * (f.lap + 1) + f.seed) * swimming.rise).coerceAtLeast(0.08f) * h,
    )
    fun bowlAt(at: Offset, reach: Float) = bowls.indices.filter { (at - bowls[it]).getDistance() < bowlBox * reach }.minByOrNull { (at - bowls[it]).getDistance() }
    fun netHead(at: Offset) = Offset(at.x, at.y - fishBox * NET_REACH)
    fun carried() = fish.firstOrNull { it.inNet }
    fun slotAt(bowl: Int, i: Int): Offset {
        val layout = bowlLayout(fish.size)
        val col = i % layout.cols
        val row = i / layout.cols
        return Offset(bowls[bowl].x + (col - (layout.cols - 1) / 2f) * bowlBox * layout.step, bowls[bowl].y + bowlBox * (0.1f + row * 0.16f))
    }
    fun inBowl() = fish.filter { it.inBowl }

    fun release(bowl: Int) {
        val last = inBowl().filter { it.bowl == bowl }.maxByOrNull { it.slot } ?: return
        last.inBowl = false
        last.from = slotAt(last.bowl, last.slot)
        last.to = home(last)
        last.slot = -1
        toys.sounds.play("whoosh", volume = 0.5f)
        toys.buzz.play(Feel.SOFT)
        scope.launch { last.fly.snapTo(0f); last.fly.animateTo(1f, tween(650)) }
    }

    fun splash(at: Offset) {
        val ring = Splash(at)
        if (splashes.size >= MAX_SPLASHES) splashes.removeAt(0)
        splashes.add(ring)
        toys.sounds.play("blow", volume = 0.35f, rate = 1.3f + Random.nextFloat() * 0.3f)
        scope.launch {
            ring.grow.animateTo(1f, tween(700))
            splashes.remove(ring)
        }
    }

    fun scoop(f: Fish) {
        f.inNet = true
        toys.sounds.play("whoosh", volume = 0.4f, rate = 1.2f)
        toys.buzz.play(Feel.SOFT)
        toys.sounds.say(f.color.word, interrupt = true)
    }

    fun celebrate() {
        solved = true
        scope.launch {
            delay(500)
            inBowl().sortedBy { it.slot }.forEachIndexed { i, f ->
                toys.sounds.play("plink_${(i + 1).coerceIn(1, 10)}", volume = 0.5f)
                launch { f.hop.snapTo(0f); f.hop.animateTo(1f, tween(380)) }
                delay(170)
            }
            bowls.forEach { floaters.burst(it, Color(0xFF9FD8F2), FloaterKind.HEART, count = 4) }
            toys.cheer(afterMs = 200)
            delay(NEXT_ROUND_MS + 600)
            climber.finish(if (misses > fish.size / 2) Outcome.ROUGH else Outcome.GOOD)
            round++
        }
    }

    fun letGo(f: Fish, from: Offset) {
        f.inNet = false
        f.from = from
        f.to = home(f)
        toys.sounds.play("whoosh", volume = 0.4f, rate = 0.8f)
        scope.launch { f.fly.snapTo(0f); f.fly.animateTo(1f, tween(650)) }
    }

    fun bounce(f: Fish, bowl: Int) {
        misses++
        toys.notQuite()
        letGo(f, bowls[bowl])
    }

    fun drop(f: Fish, from: Offset, bowl: Int) {
        f.inNet = false
        f.inBowl = true
        f.bowl = bowl
        f.slot = (inBowl().filter { it.bowl == bowl }.map { it.slot }.maxOrNull() ?: -1) + 1
        f.from = from
        f.to = slotAt(bowl, f.slot)
        val n = inBowl().size
        toys.sounds.play("blow", volume = 0.55f, rate = 0.9f + Random.nextFloat() * 0.2f)
        toys.buzz.play(Feel.POP)
        scope.launch {
            f.fly.snapTo(0f)
            f.fly.animateTo(1f, tween(650))
            toys.sounds.play("plink_${n.coerceIn(1, 10)}", volume = 0.5f)
            floaters.burst(f.to, Color(0xFF9FD8F2), FloaterKind.STAR, count = 2)
            if (fish.all { it.inBowl } && !solved) celebrate()
        }
    }

    val handler = remember(round, area) {
        object : Fingers {
            var holder: PointerId? = null
            var last = Offset.Zero
            var lastAt = 0L
            fun startle(at: Offset) {
                fish.firstOrNull { it.willDart && !it.inBowl && !it.fly.isRunning && (home(it) - netHead(at)).getDistance() < fishBox }?.let { f ->
                    f.willDart = false
                    toys.sounds.play("whoosh", volume = 0.4f, rate = 1.5f)
                    val away = if (home(f).x < w / 2f) DART else -DART
                    scope.launch { f.dart.animateTo(away, tween(320)) }
                }
            }
            fun sweep(at: Offset) {
                net = at
                val inNet = carried()
                if (inNet != null) {
                    val bowl = bowlAt(netHead(at), 0.42f) ?: bowlAt(at, 0.42f) ?: return
                    if (swimming.bowls == 1 || bowlOwners[bowl] == inNet.color) drop(inNet, netHead(at), bowl) else bounce(inNet, bowl)
                    return
                }
                fish.firstOrNull {
                    !it.inBowl && !it.fly.isRunning && !it.dart.isRunning &&
                        minOf((home(it) - netHead(at)).getDistance(), (home(it) - at).getDistance()) < fishBox * swimming.catchReach
                }?.let { scoop(it) }
            }
            override fun down(id: PointerId, at: Offset) {
                if (solved || holder != null) return
                bowlAt(at, 0.45f)?.let { release(it); return }
                holder = id
                last = at
                lastAt = SystemClock.uptimeMillis()
                splash(at)
                sweep(at)
            }
            override fun move(id: PointerId, at: Offset) {
                if (id != holder || solved) return
                val now = SystemClock.uptimeMillis()
                if (carried() == null && isRushing((at - last).getDistance(), unit, now - lastAt)) startle(at)
                last = at
                lastAt = now
                sweep(at)
            }
            override fun up(id: PointerId) {
                if (id != holder) return
                holder = null
                val at = net
                net = null
                val inNet = carried()
                if (inNet != null && at != null) {
                    misses++
                    letGo(inNet, netHead(at))
                }
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        if (area.width == 0) return@Canvas
        drawRipples(w, h, bowls[0].y - bowlBox * 0.5f, bob)
        splashes.forEach { drawSplash(it.at, it.grow.value, fishBox) }
        Art["fishbowl"]?.let { picture -> bowls.forEach { drawSprite(picture, it, bowlBox) } }
        if (swimming.bowls > 1) {
            bowls.forEachIndexed { i, at ->
                drawFeltRoundRect(bowlOwners[i].paint, Offset(at.x - bowlBox * 0.4f, at.y + bowlBox * 0.36f), Size(bowlBox * 0.8f, bowlBox * 0.14f), bowlBox * 0.07f)
            }
        }
        fish.filter { !it.inNet }.forEach { f ->
            val picture = Art[f.color.picture] ?: Art["fish"] ?: return@forEach
            val t = f.fly.value
            val paddle = if (f.inBowl) Offset(sin(swim * 2f + f.seed) * bowlBox * 0.03f, -sin(f.hop.value * Math.PI.toFloat()) * bowlBox * 0.22f) else Offset.Zero
            val resting = (if (f.inBowl) slotAt(f.bowl, f.slot) else home(f)) + paddle
            val p = if (f.fly.isRunning) {
                val line = f.from + (f.to - f.from) * t
                Offset(line.x, line.y - sin(t * Math.PI.toFloat()) * unit * 0.22f)
            } else resting
            val size = if (f.inBowl && !f.fly.isRunning) fishInBowl else if (f.fly.isRunning) fishBox * (if (f.inBowl) 1f - 0.5f * t else 0.5f + 0.5f * t) else fishBox
            val sway = if (f.fly.isRunning) 0f else sin(bob + f.seed)
            val swimmingRight = if (f.inBowl) cos(swim * 2f + f.seed) > 0f else cos(swim * f.lap + f.seed) > 0f
            if (!f.inBowl && !f.fly.isRunning) drawBubbles(p, size, bob, f.seed)
            scale(if (swimmingRight) -1f else 1f, 1f, p) {
                rotate(sway * 6f + if (f.fly.isRunning) t * 30f else 0f, p) {
                    drawSprite(picture, Offset(p.x, p.y + sway * unit * 0.01f), size, shadow = !f.inBowl)
                }
            }
        }
        if (swimming.weeds) weedSpots.forEach { (x, y) -> drawWeed(Offset(w * x, h * y), fishBox * 1.5f, bob) }
        net?.let { at ->
            Art["net"]?.let {
                val middle = Offset(at.x, at.y - fishBox * NET_LENGTH / 2f)
                rotate(180f, middle) { drawSprite(it, middle, fishBox * NET_LENGTH, shadow = false) }
            }
            carried()?.let { f ->
                val picture = Art[f.color.picture] ?: Art["fish"] ?: return@let
                val head = netHead(at)
                rotate(-60f + sin(bob * 4f) * 12f, head) { drawSprite(picture, head, fishBox * 0.75f, shadow = false) }
            }
        }
        drawFloaters(floaters, fishBox * 0.3f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRipples(w: Float, h: Float, bottom: Float, bob: Float) {
    val ink = Color.White.copy(alpha = 0.35f)
    val stroke = Stroke(w * 0.006f, cap = StrokeCap.Round)
    repeat(5) { row ->
        val y = bottom * (0.12f + row * 0.2f)
        val path = Path()
        var x = w * (0.08f + (row % 2) * 0.3f)
        val len = w * 0.12f
        path.moveTo(x, y)
        x += len
        path.quadraticTo(x - len / 2, y - h * 0.008f * (1f + sin(bob + row)), x, y)
        drawPath(path, ink, style = stroke)
        val x2 = w * (0.62f - (row % 2) * 0.2f)
        val path2 = Path().apply { moveTo(x2, y + h * 0.04f); quadraticTo(x2 + len / 2, y + h * 0.04f - h * 0.008f * (1f + sin(bob - row)), x2 + len, y + h * 0.04f) }
        drawPath(path2, ink, style = stroke)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSplash(at: Offset, t: Float, box: Float) {
    val fade = 1f - t
    drawCircle(Color.White.copy(alpha = 0.6f * fade), box * (0.15f + 0.5f * t), at, style = Stroke(box * 0.04f * fade + 1f))
    drawCircle(Color.White.copy(alpha = 0.4f * fade), box * (0.05f + 0.3f * t), at, style = Stroke(box * 0.03f * fade + 1f))
    repeat(5) { i ->
        val angle = -Math.PI.toFloat() * (0.15f + 0.175f * i)
        val reach = box * 0.45f * t
        val drop = Offset(at.x + cos(angle) * reach, at.y + sin(angle) * reach + box * 0.6f * t * t)
        drawCircle(Color(0xFFDDF3FB).copy(alpha = fade), box * 0.035f, drop)
    }
}

private val unitWeed = listOf(0f to 1f, -0.26f to 0.72f, 0.26f to 0.8f).map { (x, tall) ->
    Path().apply {
        moveTo(x, 0f)
        cubicTo(x - 0.22f, -tall * 0.3f, x + 0.22f, -tall * 0.65f, x, -tall)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWeed(foot: Offset, tall: Float, bob: Float) {
    rotate(sin(bob + foot.x) * 4f, foot) {
        translate(foot.x, foot.y) {
            scale(tall, tall, Offset.Zero) {
                unitWeed.forEach { drawPath(it, weedGreen, style = weedStroke) }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBubbles(fish: Offset, box: Float, bob: Float, seed: Float) {
    repeat(2) { i ->
        val phase = ((bob / 6.283f + seed * 0.37f + i * 0.5f) % 1f + 1f) % 1f
        val at = Offset(fish.x + box * (0.3f + sin(phase * 9f + seed) * 0.05f), fish.y - box * (0.1f + phase * 0.6f))
        drawCircle(Color.White.copy(alpha = 0.75f * (1f - phase)), box * (0.04f + phase * 0.04f), at, style = Stroke(box * 0.016f))
    }
}

private val weedGreen = Color(0xFF3F8A5A)
private val weedStroke = Stroke(0.19f, cap = StrokeCap.Round)
private val weedSpots = listOf(0.22f to 0.3f, 0.76f to 0.4f, 0.4f to 0.64f)
private const val DART = 0.28f
private const val NET_LENGTH = 1.9f
private const val NET_REACH = 0.95f
