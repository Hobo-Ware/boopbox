package dev.hoboware.boopbox.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize

fun Modifier.onEachDown(key: Any? = Unit, onDown: (Offset) -> Unit): Modifier = pointerInput(key) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            for (change in event.changes) {
                if (change.changedToDown()) {
                    change.consume()
                    onDown(change.position)
                }
            }
        }
    }
}

interface Fingers {
    fun down(id: PointerId, at: Offset) {}
    fun move(id: PointerId, at: Offset) {}
    fun up(id: PointerId) {}
}

fun Modifier.fingers(key: Any? = Unit, handler: Fingers): Modifier = pointerInput(key) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            for (change in event.changes) {
                when {
                    change.changedToDown() -> handler.down(change.id, change.position)
                    change.changedToUp() -> handler.up(change.id)
                    change.pressed -> handler.move(change.id, change.position)
                }
                change.consume()
            }
        }
    }
}

fun Modifier.onAnyDown(onDown: () -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            if (event.changes.any { it.pressed && !it.previousPressed }) onDown()
        }
    }
}

fun Offset.keptInside(area: IntSize, halfWidth: Float, halfHeight: Float = halfWidth): Offset = Offset(
    within(x, area.width.toFloat(), halfWidth),
    within(y, area.height.toFloat(), halfHeight),
)

private fun within(value: Float, length: Float, half: Float) =
    if (length <= half * 2f) length / 2f else value.coerceIn(half, length - half)
