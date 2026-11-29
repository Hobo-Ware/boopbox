package dev.hoboware.boopbox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.play.Art
import kotlin.math.min
import kotlin.math.roundToInt

fun Modifier.felt(color: Color, texture: Float = 0.55f): Modifier = drawBehind {
    drawRect(color)
    drawFeltTexture(texture)
}

fun DrawScope.drawFeltTexture(strength: Float) {
    val brush = feltBrush() ?: return
    drawRect(brush, alpha = strength, blendMode = BlendMode.Multiply)
}

private var feltBrushFor: ImageBitmap? = null
private var feltBrushCache: ShaderBrush? = null

private fun feltBrush(): ShaderBrush? {
    val tile = Art["felt"] ?: return null
    if (feltBrushFor !== tile) {
        feltBrushCache = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        feltBrushFor = tile
    }
    return feltBrushCache
}

fun DrawScope.drawFeltCircle(color: Color, radius: Float, center: Offset, strength: Float = 0.55f) {
    drawCircle(color, radius, center)
    val brush = feltBrush() ?: return
    drawCircle(brush, radius, center, alpha = strength * color.alpha, blendMode = BlendMode.Multiply)
}

fun DrawScope.drawFeltRoundRect(color: Color, topLeft: Offset, size: Size, radius: Float, strength: Float = 0.55f) {
    val corner = androidx.compose.ui.geometry.CornerRadius(radius)
    drawRoundRect(color, topLeft, size, corner)
    val brush = feltBrush() ?: return
    drawRoundRect(brush, topLeft, size, corner, alpha = strength * color.alpha, blendMode = BlendMode.Multiply)
}

fun DrawScope.drawFeltPath(path: androidx.compose.ui.graphics.Path, color: Color, strength: Float = 0.55f) {
    drawPath(path, color)
    val brush = feltBrush() ?: return
    drawPath(path, brush, alpha = strength * color.alpha, blendMode = BlendMode.Multiply)
}

fun DrawScope.drawSprite(
    image: ImageBitmap,
    center: Offset,
    box: Float,
    alpha: Float = 1f,
    shadow: Boolean = true,
    lift: Float = 0f,
) {
    val scale = min(box / image.width, box / image.height)
    val w = image.width * scale
    val h = image.height * scale
    if (shadow) {
        val shadowWidth = w * (0.62f - lift * 0.18f)
        drawOval(
            color = Color(0xFF3B2A1E).copy(alpha = 0.16f * alpha * (1f - lift * 0.5f)),
            topLeft = Offset(center.x - shadowWidth / 2, center.y + h / 2 - h * 0.07f),
            size = Size(shadowWidth, h * 0.11f),
        )
    }
    drawImage(
        image = image,
        dstOffset = IntOffset((center.x - w / 2).roundToInt(), (center.y - h / 2 - lift * h * 0.25f).roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}

@Composable
fun Sprite(name: String, modifier: Modifier = Modifier, shadow: Boolean = true) {
    val image = Art[name]
    Canvas(modifier) {
        if (image != null) drawSprite(image, center, min(size.width, size.height) * 0.92f, shadow = shadow)
    }
}

@Composable
fun FeltBox(color: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val feltModifier = remember(color) { Modifier.felt(color) }
    Box(modifier.then(feltModifier), content = content)
}
