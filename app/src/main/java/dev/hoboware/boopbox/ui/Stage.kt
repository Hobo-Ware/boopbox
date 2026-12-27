package dev.hoboware.boopbox.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal class Pose(val lift: Float = 0f, val squash: Float = 0f, val tilt: Float = 0f, val slide: Float = 0f)

private const val CROUCH_UNTIL = 0.16f
private const val LAND_AT = 0.68f
private const val CROUCH = 0.13f

internal fun hopPose(t: Float, height: Float): Pose = when {
    t <= 0f || t >= 1f -> Pose()
    t < CROUCH_UNTIL -> Pose(squash = CROUCH * sin(t / CROUCH_UNTIL * PI.toFloat() / 2))
    t < LAND_AT -> {
        val air = (t - CROUCH_UNTIL) / (LAND_AT - CROUCH_UNTIL)
        Pose(lift = height * 4f * air * (1f - air), squash = CROUCH * (1f - air * 5f).coerceIn(-0.55f, 1f) * (1f - air))
    }
    else -> {
        val rest = (t - LAND_AT) / (1f - LAND_AT)
        Pose(squash = CROUCH * (1f - rest) * sin(rest * 2.5f * PI.toFloat()))
    }
}

private const val SHADOW_PX = 96

private val softShadow: ImageBitmap by lazy {
    val bitmap = ImageBitmap(SHADOW_PX, SHADOW_PX)
    val size = Size(SHADOW_PX.toFloat(), SHADOW_PX.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), size) {
        val fade = Brush.radialGradient(0f to Color.Black, 0.45f to Color.Black.copy(alpha = 0.62f), 1f to Color.Transparent)
        drawRect(fade)
    }
    bitmap
}

internal fun DrawScope.drawSoftShadow(center: Offset, width: Float, height: Float, alpha: Float) {
    drawImage(
        softShadow,
        dstOffset = IntOffset((center.x - width / 2).roundToInt(), (center.y - height / 2).roundToInt()),
        dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)),
        alpha = alpha.coerceIn(0f, 1f),
    )
}

internal fun spriteSize(image: ImageBitmap, box: Float): Size {
    val scale = minOf(box / image.width, box / image.height)
    return Size(image.width * scale, image.height * scale)
}

internal fun DrawScope.drawStanding(
    image: ImageBitmap,
    foot: Offset,
    box: Float,
    pose: Pose = Pose(),
    light: ColorFilter? = null,
    shadow: Float = 0.42f,
    alpha: Float = 1f,
    flip: Boolean = false,
    pivotAtMiddle: Boolean = false,
    blend: BlendMode = BlendMode.SrcOver,
) {
    val size = spriteSize(image, box)
    if (shadow > 0f) {
        val away = (pose.lift * 1.6f).coerceIn(0f, 0.75f)
        val at = Offset(foot.x + pose.slide * box, foot.y - size.height * 0.015f)
        drawSoftShadow(at, size.width * (1.12f - away * 0.4f), size.width * 0.3f * (1f - away * 0.4f), shadow * alpha * (1f - away))
    }
    withTransform({
        translate(foot.x + pose.slide * box, foot.y - pose.lift * size.height)
        rotate(pose.tilt, if (pivotAtMiddle) Offset(0f, -size.height / 2) else Offset.Zero)
        scale((1f + pose.squash * 0.7f) * (if (flip) -1f else 1f), 1f - pose.squash, Offset.Zero)
    }) {
        drawImage(
            image,
            dstOffset = IntOffset((-size.width / 2).roundToInt(), (-size.height).roundToInt()),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            alpha = alpha.coerceIn(0f, 1f),
            colorFilter = light,
            blendMode = blend,
            filterQuality = FilterQuality.Medium,
        )
    }
}

internal fun lit(light: Color): ColorFilter? = if (light == Color.White) null else ColorFilter.tint(light, BlendMode.Modulate)

internal fun DrawScope.drawFilling(
    image: ImageBitmap,
    into: Rect,
    alpha: Float = 1f,
    light: ColorFilter? = null,
    blend: BlendMode = BlendMode.SrcOver,
    cutTop: Float = 0f,
) {
    val cut = image.height * cutTop
    val tall = image.height - cut
    val scale = maxOf(into.width / image.width, into.height / tall)
    val shown = Size(into.width / scale, into.height / scale)
    drawImage(
        image,
        srcOffset = IntOffset(((image.width - shown.width) / 2).roundToInt(), (cut + (tall - shown.height) / 2).roundToInt()),
        srcSize = IntSize(shown.width.roundToInt().coerceAtMost(image.width), shown.height.roundToInt().coerceAtMost(image.height)),
        dstOffset = IntOffset(into.left.roundToInt(), into.top.roundToInt()),
        dstSize = IntSize(into.width.roundToInt(), into.height.roundToInt()),
        alpha = alpha,
        colorFilter = light,
        blendMode = blend,
        filterQuality = FilterQuality.Medium,
    )
}

internal fun DrawScope.drawStretched(image: ImageBitmap, into: Rect, light: ColorFilter?, shadow: Float = 0.42f) {
    if (shadow > 0f) drawSoftShadow(into.center + Offset(0f, into.height * 0.06f), into.width * 1.12f, into.height * 1.12f, shadow)
    drawImage(
        image,
        dstOffset = IntOffset(into.left.roundToInt(), into.top.roundToInt()),
        dstSize = IntSize(into.width.roundToInt(), into.height.roundToInt()),
        colorFilter = light,
        filterQuality = FilterQuality.Medium,
    )
}

internal fun Modifier.underTheBar() = layout { measurable, constraints ->
    val bar = BAR_SPACE.roundToPx()
    val scene = measurable.measure(constraints.copy(minHeight = constraints.maxHeight + bar, maxHeight = constraints.maxHeight + bar))
    layout(scene.width, constraints.maxHeight) { scene.place(0, 0) }
}

internal fun DrawScope.drawBackdrop(place: ImageBitmap, alpha: Float = 1f) =
    drawFilling(place, Rect(Offset.Zero, Size(size.width, size.height + BAR_SPACE.toPx())), alpha)
