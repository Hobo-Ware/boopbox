package dev.hoboware.boopbox.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.ui.drawSprite
import kotlin.math.roundToInt

internal class Prop(val picture: String, val x: Float, val y: Float, val width: Float)

internal class PuzzleScene(val star: String, val sky: Color, val ground: Color, val horizon: Float, val props: List<Prop>)

internal val puzzleScenes = listOf(
    PuzzleScene(
        "cow", Color(0xFFBFE0EE), Color(0xFFA9CF8F), horizon = 0.56f,
        listOf(
            Prop("sun", 0.12f, 0.14f, 0.19f), Prop("cloud", 0.38f, 0.14f, 0.2f), Prop("bird", 0.63f, 0.14f, 0.16f), Prop("butterfly", 0.87f, 0.14f, 0.18f),
            Prop("tree", 0.12f, 0.46f, 0.26f), Prop("barn", 0.87f, 0.46f, 0.27f),
            Prop("daisy", 0.12f, 0.86f, 0.17f), Prop("hen", 0.37f, 0.87f, 0.19f), Prop("pig", 0.64f, 0.87f, 0.2f), Prop("ladybug", 0.88f, 0.85f, 0.15f),
            Prop("cow", 0.5f, 0.5f, 0.42f),
        ),
    ),
    PuzzleScene(
        "duck", Color(0xFFCDE8D4), Color(0xFF8CC5E8), horizon = 0.42f,
        listOf(
            Prop("cloud", 0.12f, 0.14f, 0.2f), Prop("sun", 0.37f, 0.14f, 0.18f), Prop("butterfly", 0.63f, 0.14f, 0.18f), Prop("tree", 0.88f, 0.2f, 0.24f),
            Prop("frog", 0.13f, 0.5f, 0.22f), Prop("swan", 0.87f, 0.53f, 0.24f),
            Prop("fish", 0.12f, 0.86f, 0.18f), Prop("fish_yellow", 0.38f, 0.88f, 0.17f), Prop("crayfish", 0.63f, 0.87f, 0.19f), Prop("fish_pink", 0.88f, 0.86f, 0.18f),
            Prop("duck", 0.5f, 0.5f, 0.42f),
        ),
    ),
    PuzzleScene(
        "bee", Color(0xFFF7E3C6), Color(0xFFB5D69B), horizon = 0.6f,
        listOf(
            Prop("cloud", 0.12f, 0.14f, 0.2f), Prop("butterfly", 0.38f, 0.13f, 0.18f), Prop("sun", 0.63f, 0.14f, 0.18f), Prop("bird", 0.88f, 0.14f, 0.18f),
            Prop("rose", 0.12f, 0.48f, 0.23f), Prop("flowerpot", 0.88f, 0.48f, 0.23f),
            Prop("snail", 0.12f, 0.86f, 0.19f), Prop("poppy", 0.38f, 0.87f, 0.18f), Prop("caterpillar", 0.63f, 0.88f, 0.2f), Prop("mole", 0.88f, 0.86f, 0.19f),
            Prop("bee", 0.5f, 0.5f, 0.42f),
        ),
    ),
)

internal fun paintScene(scene: PuzzleScene, size: Size): ImageBitmap {
    val bitmap = ImageBitmap(size.width.roundToInt(), size.height.roundToInt())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), size) {
        drawRect(scene.sky)
        drawRect(scene.ground, Offset(0f, size.height * scene.horizon), Size(size.width, size.height * (1f - scene.horizon)))
        scene.props.forEach { prop ->
            Art[prop.picture]?.let { drawSprite(it, Offset(size.width * prop.x, size.height * prop.y), size.width * prop.width, shadow = false) }
        }
    }
    return bitmap
}
