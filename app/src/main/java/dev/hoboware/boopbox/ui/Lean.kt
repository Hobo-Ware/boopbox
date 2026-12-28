package dev.hoboware.boopbox.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.hoboware.boopbox.boards.Board
import dev.hoboware.boopbox.boards.drawBoardIcon
import dev.hoboware.boopbox.play.Feel
import dev.hoboware.boopbox.play.LocalToys
import kotlin.math.acos
import kotlin.math.sqrt

internal const val LOW_BELOW_DEGREES = 35f
internal const val LIFTED_FROM_DEGREES = 45f
internal const val LOW_FOR_MS = 5_000L
private const val SMOOTHING = 0.2f

internal data class Gravity(val x: Float, val y: Float, val z: Float) {
    fun towards(next: Gravity, share: Float) = Gravity(
        x = x + (next.x - x) * share,
        y = y + (next.y - y) * share,
        z = z + (next.z - z) * share,
    )
}

/** Degrees the screen is raised: 0 lying flat and facing up, 90 upright, 180 facing the floor. */
internal fun Gravity.lean(): Float {
    val pull = sqrt(x * x + y * y + z * z)
    if (pull == 0f) return 90f
    return Math.toDegrees(acos((z / pull).coerceIn(-1f, 1f)).toDouble()).toFloat()
}

internal data class Hold(val lowSince: Long? = null, val low: Boolean = false) {
    fun after(lean: Float, now: Long): Hold = when {
        low -> if (lean >= LIFTED_FROM_DEGREES) Hold() else this
        lean >= LOW_BELOW_DEGREES -> Hold()
        lowSince == null -> Hold(lowSince = now)
        now - lowSince >= LOW_FOR_MS -> Hold(low = true)
        else -> this
    }
}

@Composable
internal fun rememberHeldLow(watching: Boolean): Boolean {
    val context = LocalContext.current
    var low by remember { mutableStateOf(false) }
    DisposableEffect(watching) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val accel = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var gravity: Gravity? = null
            private var hold = Hold()

            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                val read = Gravity(x, y, z)
                val steady = gravity?.towards(read, SMOOTHING) ?: read
                gravity = steady
                hold = hold.after(steady.lean(), SystemClock.elapsedRealtime())
                low = hold.low
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (watching && accel != null) sensors.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensors?.unregisterListener(listener)
            low = false
        }
    }
    return low && watching
}

private const val LIFT_LOOP_MS = 3_200
private const val LYING_TILT = 68f

@Composable
internal fun LiftOverlay(low: Boolean, board: Board) {
    val dark by animateFloatAsState(if (low) 1f else 0f, tween(if (low) 1200 else 250), label = "held low")
    if (dark == 0f) return
    val buzz = LocalToys.current.buzz
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val tilt by rememberInfiniteTransition(label = "lift").animateFloat(
        LYING_TILT, 0f,
        infiniteRepeatable(
            keyframes {
                durationMillis = LIFT_LOOP_MS
                LYING_TILT at 700
                0f at 1700
                0f at 2700
                LYING_TILT at LIFT_LOOP_MS using LinearEasing
            },
            RepeatMode.Restart,
        ),
        label = "lift tilt",
    )
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = dark }
            .background(Color.Black)
            .then(
                if (low) Modifier.onEachDown {
                    buzz.play(Feel.SOFT)
                    scope.hop(press)
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.size(width = 130.dp, height = 240.dp).graphicsLayer {
                rotationX = tilt
                cameraDistance = 9f
                alpha = 0.55f + 0.35f * press.value
                scaleX = 1f + 0.12f * press.value
                scaleY = scaleX
            },
        ) {
            val edge = 7.dp.toPx()
            val corner = CornerRadius(24.dp.toPx())
            drawRoundRect(Palette.night, cornerRadius = corner)
            drawRoundRect(
                Palette.paper,
                topLeft = Offset(edge / 2, edge / 2),
                size = Size(size.width - edge, size.height - edge),
                cornerRadius = corner,
                style = Stroke(edge),
            )
            drawBoardIcon(board, center, size.width * 0.8f)
        }
    }
}
