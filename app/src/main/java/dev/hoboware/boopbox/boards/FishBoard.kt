package dev.hoboware.boopbox.boards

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.rememberLadder
import dev.hoboware.boopbox.ui.FloaterKind
import dev.hoboware.boopbox.ui.Fingers
import dev.hoboware.boopbox.ui.drawFeltCircle
import dev.hoboware.boopbox.ui.drawFloaters
import dev.hoboware.boopbox.ui.drawSprite
import dev.hoboware.boopbox.ui.fingers
import dev.hoboware.boopbox.ui.rememberFloaters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class FishColor(val picture: String, val word: String) {
    BLUE("fish", "color_blue"),
    RED("fish_red", "color_red"),
    YELLOW("fish_yellow", "color_yellow"),
    GREEN("fish_green", "color_green"),
    PINK("fish_pink", "color_pink"),
    PURPLE("fish_purple", "color_purple"),
}

internal val fishPutLines = listOf("fish_put_1", "fish_put_2", "fish_put_3", "fish_put_4", "fish_put_5", "fish_put_6")

internal fun fishTarget(level: Int, rng: Random): Int = when (level) {
    1 -> rng.nextInt(1, 4)
    2 -> rng.nextInt(2, 6)
    else -> rng.nextInt(3, 7)
}

private const val MAX_FISH = 8
private const val SWIM_LAP_MS = 9000
private const val SWIM_REACH = 0.05f

internal class FishLevel(val count: Int, val reach: Float, val lapMs: Int, val catchReach: Float)

internal const val FISH_STAGES = 4

internal fun fishLevel(stage: Int) = when (stage) {
    0 -> FishLevel(6, SWIM_REACH, SWIM_LAP_MS, 0.6f)
    1 -> FishLevel(8, SWIM_REACH, SWIM_LAP_MS, 0.6f)
    2 -> FishLevel(8, SWIM_REACH * 2f, SWIM_LAP_MS * 3 / 4, 0.6f)
    else -> FishLevel(10, SWIM_REACH * 2f, SWIM_LAP_MS / 2, 0.45f)
}

internal fun nextFishStage(stage: Int) = (stage + 1).coerceAtMost(FISH_STAGES - 1)

internal class BowlLayout(val cols: Int, val step: Float)

internal fun bowlLayout(total: Int) = if (total <= 8) BowlLayout(4, 0.19f) else BowlLayout(5, 0.155f)

private class Fish(val color: FishColor, val home: Offset, val seed: Float) {
    var inBowl by mutableStateOf(false)
    var inNet by mutableStateOf(false)
    var slot by mutableIntStateOf(-1)
    val fly = Animatable(0f)
    var from = Offset.Zero
    var to = Offset.Zero
}

@Composable
fun FishBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val counting = toys.prefs.age != Age.TODDLER
    val ladder = rememberLadder("fishing", top = 3) { 1 }
    val prefs = toys.prefs
    var round by remember { mutableIntStateOf(0) }
    var stage by remember { mutableIntStateOf(((prefs.level("fishing_toddler", prefs.age) ?: 1) - 1).coerceIn(0, FISH_STAGES - 1)) }
    val swimming = fishLevel(if (counting) 0 else stage)
    val target = remember(round) { if (counting) fishTarget(ladder.level, Random) else 0 }
    val fish = remember(round) {
        val count = if (counting) (target + Random.nextInt(2, 4)).coerceAtMost(MAX_FISH) else swimming.count
        val colors = FishColor.entries.shuffled()
        scatterSpots(count, Random, minGap = 0.05f).mapIndexed { i, (x, y) ->
            Fish(colors[i % colors.size], Offset(x, y * 0.62f + 0.02f), Random.nextFloat() * 6f)
        }
    }
    var solved by remember(round) { mutableStateOf(false) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var net by remember { mutableStateOf<Offset?>(null) }
    val floaters = rememberFloaters()
    val waves = rememberInfiniteTransition(label = "water")
    val bob by waves.animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart), label = "bob",
    )
    val swim by waves.animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(swimming.lapMs, easing = LinearEasing), RepeatMode.Restart), label = "swim",
    )

    LaunchedEffect(round) {
        if (counting) {
            delay(350)
            toys.sayLine(fishPutLines[target - 1], "fish_tick")
        }
    }

    val w = area.width.toFloat()
    val h = area.height.toFloat()
    val unit = minOf(w, h)
    val fishBox = unit * 0.2f
    val bowlBox = unit * 0.46f
    val bowl = Offset(w * 0.5f, h - bowlBox * 0.56f)
    val tick = Offset(w - unit * 0.13f, h - unit * 0.13f)
    val tickR = unit * 0.085f

    fun home(f: Fish) = Offset((f.home.x + sin(swim + f.seed) * swimming.reach).coerceIn(0.11f, 0.89f) * w, f.home.y * h)
    fun netHead(at: Offset) = Offset(at.x, at.y - fishBox * NET_REACH)
    fun carried() = fish.firstOrNull { it.inNet }
    fun slotAt(i: Int): Offset {
        val layout = bowlLayout(fish.size)
        val col = i % layout.cols
        val row = i / layout.cols
        return Offset(bowl.x + (col - (layout.cols - 1) / 2f) * bowlBox * layout.step, bowl.y + bowlBox * (0.1f + row * 0.16f))
    }
    fun inBowl() = fish.filter { it.inBowl }

    fun release() {
        val last = inBowl().maxByOrNull { it.slot } ?: return
        last.inBowl = false
        last.from = slotAt(last.slot)
        last.to = home(last)
        last.slot = -1
        toys.sounds.play("whoosh", volume = 0.5f)
        toys.buzz.play(Feel.SOFT)
        scope.launch { last.fly.snapTo(0f); last.fly.animateTo(1f, tween(650)) }
    }

    fun scoop(f: Fish) {
        f.inNet = true
        toys.sounds.play("whoosh", volume = 0.4f, rate = 1.2f)
        toys.buzz.play(Feel.SOFT)
    }

    fun letGo(f: Fish, from: Offset) {
        f.inNet = false
        f.from = from
        f.to = home(f)
        toys.sounds.play("whoosh", volume = 0.4f, rate = 0.8f)
        scope.launch { f.fly.snapTo(0f); f.fly.animateTo(1f, tween(650)) }
    }

    fun drop(f: Fish, from: Offset) {
        f.inNet = false
        f.inBowl = true
        f.slot = (inBowl().map { it.slot }.maxOrNull() ?: -1) + 1
        f.from = from
        f.to = slotAt(f.slot)
        val n = inBowl().size
        toys.sounds.play("blow", volume = 0.55f, rate = 0.9f + Random.nextFloat() * 0.2f)
        toys.buzz.play(Feel.POP)
        if (counting) toys.sayNumber(n) else toys.sounds.say(f.color.word, interrupt = true)
        scope.launch {
            f.fly.snapTo(0f)
            f.fly.animateTo(1f, tween(650))
            toys.sounds.play("plink_${n.coerceIn(1, 10)}", volume = 0.5f)
            floaters.burst(f.to, Color(0xFF9FD8F2), FloaterKind.STAR, count = 2)
            if (!counting && fish.all { it.inBowl }) {
                solved = true
                toys.cheer(afterMs = 500)
                delay(NEXT_ROUND_MS + 600)
                stage = nextFishStage(stage)
                prefs.updateLevel("fishing_toddler", prefs.age, stage + 1)
                round++
            }
        }
    }

    fun check() {
        val n = inBowl().size
        toys.buzz.play(Feel.TAP)
        when {
            n == target -> {
                solved = true
                ladder.endRound()
                toys.sayNumber(n)
                toys.cheer(afterMs = 700)
                floaters.burst(bowl, Color(0xFFF2C14B), FloaterKind.STAR, count = 5)
                scope.launch { delay(NEXT_ROUND_MS + 400); round++ }
            }
            n < target -> { ladder.miss(); toys.notQuite(); Prompt.later(scope, 300) { toys.sayLine("fish_more") } }
            else -> { ladder.miss(); toys.notQuite(); Prompt.later(scope, 300) { toys.sayLine("fish_less") } }
        }
    }

    val handler = remember(round, area) {
        object : Fingers {
            var holder: PointerId? = null
            fun sweep(at: Offset) {
                net = at
                val inNet = carried()
                if (inNet != null) {
                    if ((netHead(at) - bowl).getDistance() < bowlBox * 0.42f || (at - bowl).getDistance() < bowlBox * 0.42f) drop(inNet, netHead(at))
                    return
                }
                fish.firstOrNull { !it.inBowl && !it.fly.isRunning && (home(it) - netHead(at)).getDistance() < fishBox * swimming.catchReach }?.let { scoop(it) }
            }
            override fun down(id: PointerId, at: Offset) {
                if (solved || holder != null) return
                when {
                    counting && (at - tick).getDistance() < tickR * 1.3f -> check()
                    (at - bowl).getDistance() < bowlBox * 0.45f -> release()
                    else -> { holder = id; sweep(at) }
                }
            }
            override fun move(id: PointerId, at: Offset) { if (id == holder && !solved) sweep(at) }
            override fun up(id: PointerId) {
                if (id != holder) return
                holder = null
                val at = net
                net = null
                val inNet = carried()
                if (inNet != null && at != null) letGo(inNet, netHead(at))
            }
        }
    }

    Canvas(Modifier.fillMaxSize().onSizeChanged { area = it }.fingers(handler, handler)) {
        if (area.width == 0) return@Canvas
        drawRipples(w, h, bowl.y - bowlBox * 0.5f, bob)
        Art["fishbowl"]?.let { drawSprite(it, bowl, bowlBox) }
        fish.filter { !it.inNet }.forEach { f ->
            val picture = Art[f.color.picture] ?: Art["fish"] ?: return@forEach
            val t = f.fly.value
            val resting = if (f.inBowl) slotAt(f.slot) else home(f)
            val p = if (f.fly.isRunning) {
                val line = f.from + (f.to - f.from) * t
                Offset(line.x, line.y - sin(t * Math.PI.toFloat()) * unit * 0.22f)
            } else resting
            val size = if (f.inBowl && !f.fly.isRunning) fishBox * 0.5f else if (f.fly.isRunning) fishBox * (if (f.inBowl) 1f - 0.5f * t else 0.5f + 0.5f * t) else fishBox
            val sway = if (f.fly.isRunning) 0f else sin(bob + f.seed)
            val swimmingRight = !f.inBowl && cos(swim + f.seed) > 0f
            scale(if (swimmingRight) -1f else 1f, 1f, p) {
                rotate(sway * 6f + if (f.fly.isRunning) t * 30f else 0f, p) {
                    drawSprite(picture, Offset(p.x, p.y + sway * unit * 0.01f), size, shadow = !f.inBowl)
                }
            }
        }
        if (counting) drawTick(tick, tickR)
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTick(at: Offset, r: Float) {
    drawFeltCircle(Color(0xFFA8D58A), r, at)
    val mark = Path().apply {
        moveTo(at.x - r * 0.45f, at.y + r * 0.02f)
        lineTo(at.x - r * 0.1f, at.y + r * 0.38f)
        lineTo(at.x + r * 0.48f, at.y - r * 0.36f)
    }
    drawPath(mark, Color(0xFF2E4A2A), style = Stroke(r * 0.2f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

private const val NET_LENGTH = 1.9f
private const val NET_REACH = 0.95f
