package dev.hoboware.boopbox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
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

enum class Finish(val textureScale: Float) {
    FELT(1f), CLAY(0.6f), WOOD(0.8f), PAPER(1.1f), CRAYON(1.1f);

    companion object {
        var current by mutableStateOf(FELT)
    }
}

private typealias Shape = DrawScope.(brush: Brush, alpha: Float, blend: BlendMode, style: DrawStyle) -> Unit

private fun DrawScope.drawFinished(color: Color, strength: Float, bounds: Rect, shape: Shape) {
    if (bounds.width <= 0f || bounds.height <= 0f) return
    val finish = Finish.current
    val reach = maxOf(bounds.width, bounds.height)
    val small = 1f - 0.75f * ((reach - 220f) / 600f).coerceIn(0f, 1f)
    if (finish == Finish.PAPER) {
        translate(reach * 0.025f + 1.5f, reach * 0.035f + 2f) { shape(SolidColor(Color.Black), 0.16f * color.alpha, BlendMode.SrcOver, Fill) }
    }
    shape(SolidColor(color), 1f, BlendMode.SrcOver, Fill)
    val texture = if (finish == Finish.FELT) strength else strength * (finish.textureScale * small).coerceIn(0.35f, 1f)
    feltBrush()?.let { shape(it, texture * color.alpha, BlendMode.Multiply, Fill) }
    if (finish == Finish.CLAY || finish == Finish.WOOD) {
        val light = Brush.radialGradient(
            listOf(Color.White.copy(alpha = if (finish == Finish.CLAY) 0.38f else 0.22f), Color.Transparent),
            center = Offset(bounds.left + bounds.width * 0.32f, bounds.top + bounds.height * 0.28f),
            radius = reach * 0.6f,
        )
        shape(light, color.alpha * small, BlendMode.SrcOver, Fill)
        val dark = Brush.radialGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.2f)),
            center = Offset(bounds.left + bounds.width * 0.42f, bounds.top + bounds.height * 0.38f),
            radius = reach * 0.75f,
        )
        shape(dark, color.alpha * small, BlendMode.SrcOver, Fill)
    }
    if (finish == Finish.CRAYON) {
        val width = (minOf(bounds.width, bounds.height) * 0.05f).coerceIn(2f, 9f)
        shape(SolidColor(lerp(color, Color(0xFF2A2522), 0.65f)), color.alpha, BlendMode.SrcOver, Stroke(width, join = StrokeJoin.Round))
    }
}

fun DrawScope.drawFeltCircle(color: Color, radius: Float, center: Offset, strength: Float = 0.55f) {
    drawFinished(color, strength, Rect(center, radius)) { brush, alpha, blend, style ->
        drawCircle(brush, radius, center, alpha = alpha, style = style, blendMode = blend)
    }
}

fun DrawScope.drawFeltRoundRect(color: Color, topLeft: Offset, size: Size, radius: Float, strength: Float = 0.55f) {
    val corner = androidx.compose.ui.geometry.CornerRadius(radius)
    drawFinished(color, strength, Rect(topLeft, size)) { brush, alpha, blend, style ->
        drawRoundRect(brush, topLeft, size, corner, alpha = alpha, style = style, blendMode = blend)
    }
}

fun DrawScope.drawFeltPath(path: androidx.compose.ui.graphics.Path, color: Color, strength: Float = 0.55f) {
    drawFinished(color, strength, path.getBounds()) { brush, alpha, blend, style ->
        drawPath(path, brush, alpha = alpha, style = style, blendMode = blend)
    }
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
