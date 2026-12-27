package dev.hoboware.boopbox.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.ui.Pose
import dev.hoboware.boopbox.ui.drawFilling
import dev.hoboware.boopbox.ui.drawStanding
import dev.hoboware.boopbox.ui.lit

internal enum class Stance(val shadow: Float) { STANDS(0.42f), FLOATS(0f) }

internal class Actor(val picture: String, val x: Float, val foot: Float, val size: Float, val stance: Stance = Stance.STANDS, val flip: Boolean = false)

internal class PuzzleScene(val place: String, val star: String, val cast: List<Actor>, val light: Color = Color.White)

private fun floats(picture: String, x: Float, foot: Float, size: Float, flip: Boolean = false) =
    Actor(picture, x, foot, size, Stance.FLOATS, flip)

internal val puzzleScenes = listOf(
    PuzzleScene(
        "farm", "cow",
        listOf(
            floats("bird", 0.5f, 0.27f, 0.11f), Actor("horse", 0.63f, 0.7f, 0.25f), Actor("cow", 0.43f, 0.82f, 0.31f),
            Actor("sheep", 0.85f, 0.94f, 0.23f), Actor("pig", 0.62f, 0.96f, 0.2f), Actor("hen", 0.18f, 0.93f, 0.17f), Actor("chick", 0.31f, 0.97f, 0.1f),
        ),
    ),
    PuzzleScene(
        "sea", "whale_side",
        listOf(
            floats("whale_side", 0.5f, 0.56f, 0.38f), floats("fish_yellow", 0.2f, 0.36f, 0.15f), floats("fish_red", 0.8f, 0.3f, 0.15f, flip = true),
            floats("turtle", 0.75f, 0.66f, 0.18f), floats("fish_pink", 0.13f, 0.16f, 0.12f, flip = true), floats("fish_purple", 0.55f, 0.16f, 0.12f),
            Actor("octopus", 0.52f, 0.95f, 0.22f), Actor("crayfish", 0.74f, 0.96f, 0.14f),
        ),
        light = Color(0xFFE2F4F6),
    ),
    PuzzleScene(
        "savanna", "lion",
        listOf(
            Actor("giraffe", 0.7f, 0.78f, 0.4f), Actor("elephant", 0.49f, 0.77f, 0.3f), Actor("zebra", 0.91f, 0.77f, 0.24f), Actor("lion", 0.22f, 0.94f, 0.29f),
            Actor("hippo", 0.75f, 0.96f, 0.2f), Actor("monkey", 0.48f, 0.97f, 0.17f), floats("bird", 0.55f, 0.2f, 0.1f),
        ),
    ),
    PuzzleScene(
        "town", "dog",
        listOf(
            Actor("bus", 0.24f, 0.88f, 0.29f), Actor("car", 0.55f, 0.92f, 0.26f), Actor("van", 0.84f, 0.88f, 0.27f),
            Actor("dog", 0.42f, 0.98f, 0.15f), Actor("cat", 0.7f, 0.98f, 0.14f), floats("balloon", 0.74f, 0.27f, 0.17f), floats("bird", 0.2f, 0.17f, 0.1f),
        ),
    ),
    PuzzleScene(
        "pond", "duck",
        listOf(
            floats("butterfly", 0.3f, 0.32f, 0.12f), Actor("swan", 0.63f, 0.63f, 0.22f), Actor("duck", 0.43f, 0.78f, 0.27f),
            Actor("frog", 0.8f, 0.9f, 0.21f), Actor("chick", 0.6f, 0.86f, 0.12f), Actor("rabbit", 0.14f, 0.96f, 0.21f), floats("bee", 0.7f, 0.25f, 0.1f),
        ),
    ),
    PuzzleScene(
        "forest", "owl",
        listOf(
            Actor("owl", 0.5f, 0.71f, 0.23f), Actor("bear", 0.25f, 0.89f, 0.29f), Actor("fox", 0.76f, 0.9f, 0.27f),
            Actor("mouse", 0.42f, 0.95f, 0.16f), Actor("mole", 0.59f, 0.97f, 0.16f), Actor("rabbit", 0.08f, 0.96f, 0.2f),
        ),
        light = Color(0xFFC9D2F0),
    ),
    PuzzleScene(
        "beach", "monkey",
        listOf(
            floats("boat", 0.44f, 0.6f, 0.2f), floats("ship", 0.68f, 0.52f, 0.1f), Actor("monkey", 0.38f, 0.92f, 0.26f), Actor("elephant", 0.62f, 0.95f, 0.25f),
            Actor("crayfish", 0.88f, 0.95f, 0.14f), Actor("duck", 0.13f, 0.95f, 0.17f), floats("kite", 0.56f, 0.24f, 0.17f),
        ),
    ),
    PuzzleScene(
        "garden", "bee",
        listOf(
            floats("bee", 0.42f, 0.42f, 0.18f), floats("butterfly", 0.6f, 0.36f, 0.15f, flip = true), Actor("rabbit", 0.52f, 0.86f, 0.24f),
            Actor("snail", 0.22f, 0.95f, 0.18f), Actor("ladybug", 0.72f, 0.95f, 0.13f), Actor("gnome", 0.89f, 0.95f, 0.24f), Actor("caterpillar", 0.39f, 0.97f, 0.13f),
        ),
    ),
    PuzzleScene(
        "snow", "snowman",
        listOf(
            Actor("snowman", 0.58f, 0.8f, 0.31f), Actor("bear", 0.36f, 0.87f, 0.27f), Actor("penguin", 0.78f, 0.88f, 0.23f), Actor("rabbit", 0.93f, 0.95f, 0.18f),
            Actor("fox", 0.14f, 0.96f, 0.22f), Actor("mouse", 0.57f, 0.97f, 0.13f),
        ),
    ),
    PuzzleScene(
        "party", "pig",
        listOf(
            Actor("pig", 0.3f, 0.83f, 0.24f), Actor("bear", 0.49f, 0.77f, 0.24f), Actor("sheep", 0.72f, 0.82f, 0.23f), Actor("cake", 0.51f, 0.95f, 0.21f),
            Actor("dog", 0.89f, 0.95f, 0.21f), Actor("cat", 0.13f, 0.97f, 0.19f), floats("balloon", 0.88f, 0.5f, 0.21f), floats("butterfly", 0.2f, 0.42f, 0.14f),
        ),
    ),
    PuzzleScene(
        "sky", "bird",
        listOf(
            floats("balloon", 0.2f, 0.52f, 0.27f), floats("bird", 0.5f, 0.6f, 0.25f), floats("kite", 0.8f, 0.55f, 0.28f), floats("butterfly", 0.62f, 0.27f, 0.14f),
            floats("sun", 0.87f, 0.23f, 0.2f), floats("bee", 0.36f, 0.24f, 0.13f), Actor("cow", 0.2f, 0.96f, 0.2f), Actor("sheep", 0.82f, 0.96f, 0.17f), Actor("pig", 0.62f, 0.98f, 0.13f),
        ),
    ),
    PuzzleScene(
        "playroom", "cat",
        listOf(
            Actor("bear", 0.35f, 0.84f, 0.29f), Actor("cat", 0.57f, 0.88f, 0.26f), Actor("letterblocks", 0.88f, 0.8f, 0.22f), Actor("drum", 0.15f, 0.95f, 0.2f),
            Actor("car", 0.41f, 0.97f, 0.16f), Actor("doll", 0.76f, 0.95f, 0.24f),
        ),
    ),
)

internal fun Actor.footIn(frame: Rect) = Offset(frame.left + frame.width * x, frame.top + frame.height * foot)

internal fun DrawScope.drawScene(scene: PuzzleScene, place: ImageBitmap, frame: Rect, alpha: Float = 1f, poseOf: (Int) -> Pose = { Pose() }) {
    drawFilling(place, frame, alpha)
    val light = lit(scene.light)
    scene.cast.withIndex().sortedBy { it.value.foot + if (it.value.stance == Stance.FLOATS) 0f else 1f }.forEach { (i, actor) ->
        val image = Art[actor.picture] ?: return@forEach
        drawStanding(image, actor.footIn(frame), actor.size * frame.width, poseOf(i), light, actor.stance.shadow, alpha, actor.flip)
    }
}

internal fun paintScene(scene: PuzzleScene, place: ImageBitmap, size: Size): ImageBitmap =
    paint(size) { drawScene(scene, place, Rect(Offset.Zero, size)) }
