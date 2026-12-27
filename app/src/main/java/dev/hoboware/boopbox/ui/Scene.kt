package dev.hoboware.boopbox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import dev.hoboware.boopbox.play.rememberPlace

@Composable
internal fun Scene(place: String, cutTop: Float = 0f, content: @Composable () -> Unit) {
    val backdrop = rememberPlace(place, LocalLook.current.id)
    Box(Modifier.underTheBar()) {
        Canvas(Modifier.fillMaxSize()) { backdrop?.let { drawFilling(it, Rect(Offset.Zero, size), cutTop = cutTop) } }
        Box(Modifier.fillMaxSize().padding(bottom = BAR_SPACE)) { content() }
    }
}
