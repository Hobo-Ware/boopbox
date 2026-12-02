package dev.hoboware.boopbox.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import dev.hoboware.boopbox.R
import dev.hoboware.boopbox.play.Language
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.sin

private val fredoka = FontFamily(Font(R.font.fredoka))
private val roundedWide = FontFamily(Font(R.font.rounded_wide))

val Rounded: FontFamily get() = if (Language.current.wideFont) roundedWide else fredoka

fun rounded(size: TextUnit, color: androidx.compose.ui.graphics.Color = Palette.ink) =
    TextStyle(fontFamily = Rounded, fontSize = size, color = color)

val Wobbly = spring<Float>(dampingRatio = 0.28f, stiffness = 320f)
val Bouncy = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)

fun wobbleOffset(wobble: Float, amplitude: Float, frequency: Float) = wobble * amplitude * sin(wobble * frequency)

fun CoroutineScope.wiggle(anim: Animatable<Float, *>) = launch {
    anim.snapTo(1f)
    anim.animateTo(0f, Wobbly)
}

fun CoroutineScope.hop(anim: Animatable<Float, *>) = launch {
    anim.animateTo(1f, tween(140))
    anim.animateTo(0f, Bouncy)
}
