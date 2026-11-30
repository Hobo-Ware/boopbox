package dev.hoboware.boopbox.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private fun curve(steps: Int, f: (Float) -> Pair<Float, Float>) = (0..steps).map { f(it / steps.toFloat()) }

private fun sCurve(t: Float): Pair<Float, Float> {
    val r = 0.17f
    val (cy, from, to) = if (t < 0.5f) Triple(0.33f, -30.0, -270.0) else Triple(0.67f, -90.0, 150.0)
    val k = if (t < 0.5f) t * 2 else (t - 0.5f) * 2
    val a = Math.toRadians(from + (to - from) * k)
    return 0.5f + r * cos(a).toFloat() to cy + r * sin(a).toFloat()
}

internal val tracePaths: List<List<List<Pair<Float, Float>>>> = listOf(
    listOf(
        listOf(0.15f to 0.5f, 0.85f to 0.5f),
        listOf(0.5f to 0.15f, 0.5f to 0.85f),
        listOf(0.2f to 0.2f, 0.8f to 0.8f),
    ),
    listOf(
        listOf(0.1f to 0.6f, 0.3f to 0.35f, 0.5f to 0.6f, 0.7f to 0.35f, 0.9f to 0.6f),
        curve(40) { t -> 0.1f + 0.8f * t to 0.5f + 0.15f * sin(t * 4 * PI).toFloat() },
        listOf(0.2f to 0.2f, 0.2f to 0.8f, 0.8f to 0.8f),
    ),
    listOf(
        curve(48) { t -> 0.5f + 0.32f * cos(-PI / 2 + t * 2 * PI).toFloat() to 0.5f + 0.32f * sin(-PI / 2 + t * 2 * PI).toFloat() },
        curve(48) { t -> sCurve(t) },
        listOf(0.2f to 0.2f, 0.5f to 0.8f, 0.8f to 0.2f),
        curve(40) { t -> 0.2f + 0.6f * t to 0.75f - 0.5f * sin(t * PI).toFloat() },
    ),
)

internal fun nearestOnPath(points: List<Offset>, p: Offset): Pair<Float, Float> {
    var best = Float.MAX_VALUE
    var bestAt = 0f
    var walked = 0f
    val total = points.zipWithNext { a, b -> (b - a).getDistance() }.sum()
    points.zipWithNext { a, b ->
        val seg = b - a
        val len = seg.getDistance()
        val t = if (len == 0f) 0f else (((p - a).x * seg.x + (p - a).y * seg.y) / (len * len)).coerceIn(0f, 1f)
        val q = a + seg * t
        val d = (p - q).getDistance()
        if (d < best) { best = d; bestAt = (walked + len * t) / total }
        walked += len
    }
    return best to bestAt
}

@Composable
fun TraceBoard() {
    val toys = LocalToys.current
    val scope = rememberCoroutineScope()
    val ladder = rememberLadder("trace", top = 3) { if (it == Age.SCHOOL) 3 else 1 }
    var round by remember { mutableIntStateOf(0) }
    val shape = remember(round) { tracePaths[ladder.level - 1].random(Random) }
    var reached by remember(round) { mutableFloatStateOf(0f) }
    var solved by remember(round) { mutableStateOf(false) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val floaters = rememberFloaters()
    val toy = Art["car"]

    LaunchedEffect(round) { delay(350); toys.sayLine("trace_q") }

    fun points(): List<Offset> {
        val side = minOf(area.width, area.height).toFloat()
        val left = (area.width - side) / 2
        val top = (area.height - side) / 2
        return shape.map { (x, y) -> Offset(left + x * side, top + y * side) }
    }

    val handler = remember(area, round) {
        object : Fingers {
            var lastNote = 0
            var hinted = false
            override fun down(id: PointerId, at: Offset) = move(id, at)
            override fun move(id: PointerId, at: Offset) {
                if (solved || area.width == 0) return
                val pts = points()
                val (dist, along) = nearestOnPath(pts, at)
                val reach = minOf(area.width, area.height) * 0.1f
                if (dist > reach * 2f && reached > 0.08f && !hinted) {
                    hinted = true
                    ladder.miss()
                    toys.sayLine("trace_hint")
                }
                if (dist > reach || along > reached + 0.12f) return
                if (along > reached) reached = along
                val note = (reached * 8).toInt()
                if (note > lastNote) {
                    lastNote = note
                    toys.sounds.play("xylo_${note.coerceIn(1, 8)}", volume = 0.5f)
                    toys.buzz.pulse(10)
                }
                if (reached > 0.96f) {
                    solved = true
                    reached = 1f
                    ladder.endRound()
                    toys.cheer()
                    floaters.burst(pts.last(), Color(0xFFF2C14B), FloaterKind.STAR, count = 5)
                    scope.launch { delay(NEXT_ROUND_MS + 500); round++ }
                }
            }
            override fun up(id: PointerId) = Unit
        }
    }

    Canvas(Modifier.fillMaxSize().padding(24.dp).onSizeChanged { area = it }.fingers(area, handler)) {
        val pts = points()
        if (pts.size < 2) return@Canvas
        val width = size.minDimension * 0.13f
        val guide = androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
        drawPath(guide, Color(0xFFFFFAF2), style = Stroke(width, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawPath(guide, Color(0xFFB9A88F), style = Stroke(width * 0.12f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 0.3f, width * 0.35f))))
        val total = pts.zipWithNext { a, b -> (b - a).getDistance() }.sum()
        var left = total * reached
        val done = androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y) }
        var tip = pts[0]
        for ((a, b) in pts.zipWithNext()) {
            val len = (b - a).getDistance()
            if (left <= 0f) break
            tip = if (left >= len) b else a + (b - a) * (left / len)
            done.lineTo(tip.x, tip.y)
            left -= len
        }
        drawPath(done, Color(0xFF8CC269), style = Stroke(width * 0.8f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawFeltCircle(Color(0xFFF2C14B), width * 0.7f, pts.last())
        toy?.let { drawSprite(it, tip, width * 2.4f) }
        drawFloaters(floaters, width * 2f)
    }
}
