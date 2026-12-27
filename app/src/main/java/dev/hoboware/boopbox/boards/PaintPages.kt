package dev.hoboware.boopbox.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

internal const val FARM_SKY = 0.31f

internal class PaintPage(val place: String, val friends: List<String>, val cutTop: Float = 0f)

internal val paintPages = listOf(
    PaintPage("peek_farm", listOf("cow", "horse", "sheep", "pig", "duck"), cutTop = FARM_SKY),
    PaintPage("count_fish", listOf("duck", "fish_red", "turtle", "fish_yellow", "frog")),
    PaintPage("peek_forest", listOf("owl", "bear", "rabbit", "fox", "frog")),
    PaintPage("count_ladybug", listOf("butterfly", "ladybug", "bee", "caterpillar", "snail")),
    PaintPage("tidy_floor", listOf("cat", "elephant", "dog", "lion", "monkey")),
)

internal const val FRIEND_SIZE = 0.37f

internal val friendFeet = listOf(Offset(0.27f, 0.33f), Offset(0.73f, 0.43f), Offset(0.28f, 0.62f), Offset(0.74f, 0.73f), Offset(0.32f, 0.93f))

internal class Rubbed(private val width: Float, private val height: Float, private val cell: Float) {
    private val columns = (width / cell).toInt().coerceAtLeast(1)
    private val rows = (height / cell).toInt().coerceAtLeast(1)
    private val done = BooleanArray(columns * rows)

    private fun middleOf(column: Int, row: Int) = Offset((column + 0.5f) * width / columns, (row + 0.5f) * height / rows)

    fun rub(at: Offset, reach: Float) {
        for (row in 0 until rows) for (column in 0 until columns) {
            if ((middleOf(column, row) - at).getDistance() <= reach) done[row * columns + column] = true
        }
    }

    fun share(of: Rect): Float {
        var all = 0
        var rubbed = 0
        for (row in 0 until rows) for (column in 0 until columns) {
            if (!of.contains(middleOf(column, row))) continue
            all++
            if (done[row * columns + column]) rubbed++
        }
        return if (all == 0) 0f else rubbed / all.toFloat()
    }
}
