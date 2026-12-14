package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Rect
import dev.hoboware.boopbox.boards.blankCells
import dev.hoboware.boopbox.boards.puzzleLevel
import dev.hoboware.boopbox.boards.puzzleScenes
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PuzzleBoardTest {
    private val assets = File("src/main/assets")
    private fun grid(level: Int) = puzzleLevel(level).let { it.rows to it.cols }

    @Test
    fun theFirstFiveLevelsAreTodaysAnimalGrids() {
        assertEquals(listOf(1 to 2, 2 to 2, 2 to 3, 3 to 3, 3 to 4), (1..5).map { grid(it) })
        (1..5).forEach {
            assertTrue(!puzzleLevel(it).scene)
            assertEquals(0.22f, puzzleLevel(it).guide, 0f)
        }
    }

    @Test
    fun newLevelsUseScenesThenMorePiecesThenLessHelp() {
        assertEquals(listOf(3 to 4, 4 to 4, 4 to 4), (6..8).map { grid(it) })
        assertTrue((6..8).all { puzzleLevel(it).scene })
        assertTrue(puzzleLevel(8).guide < puzzleLevel(7).guide / 2)
    }

    @Test
    fun toddlersNeverGetMoreThanTwelvePieces() {
        assertTrue((1..Climb.PUZZLE.toddlerTop).all { grid(it).let { (r, c) -> r * c } <= 12 })
    }

    @Test
    fun everyScenePieceHasSomethingOnIt() {
        val height = 0.8f
        puzzleScenes.forEach { scene ->
            listOf(3 to 4, 4 to 4).forEach { (rows, cols) ->
                (0 until rows).forEach { r ->
                    (0 until cols).forEach { c ->
                        val cell = Rect(c / cols.toFloat(), r * height / rows, (c + 1f) / cols, (r + 1) * height / rows)
                        val best = scene.props.maxOf { prop ->
                            val half = prop.width / 2
                            val shared = cell.intersect(Rect(prop.x - half, prop.y * height - half, prop.x + half, prop.y * height + half))
                            if (shared.width <= 0f || shared.height <= 0f) 0f else shared.width * shared.height
                        }
                        assertTrue("${scene.star} $rows x $cols, row $r col $c", best > cell.width * cell.height * 0.2f)
                    }
                }
            }
        }
    }

    @Test
    fun noPictureAppearsTwiceInAScene() {
        puzzleScenes.forEach { scene -> assertEquals(scene.props.size, scene.props.map { it.picture }.toSet().size) }
    }

    @Test
    fun everySceneIsDrawnInEveryThemeAndHasACall() {
        puzzleScenes.forEach { scene ->
            (scene.props.map { it.picture } + scene.star).forEach { name ->
                listOf("", "clay/", "wood/", "paper/", "crayon/").forEach { assertTrue("$it$name", File(assets, "img/$it$name.webp").exists()) }
            }
            assertTrue(scene.star, File(assets, "sound/call_${scene.star}.ogg").exists() || Language.entries.all { File(assets.voiceDir(it), "call_${scene.star}.ogg").exists() })
        }
        assertEquals(5, Look.entries.size)
    }

    @Test
    fun onlyCellsWithNothingOnThemAreBlank() {
        val middle = blankCells(3, 4) { x, y -> x in 0.26f..0.74f && y in 0.34f..0.66f }
        assertEquals(10, middle.size)
        assertTrue((1 to 1) !in middle && (1 to 2) !in middle)
        assertEquals(emptySet<Pair<Int, Int>>(), blankCells(2, 2) { _, _ -> true })
    }
}
