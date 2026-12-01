package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.PUZZLE_STAGES
import dev.hoboware.boopbox.boards.nextPuzzleStage
import dev.hoboware.boopbox.boards.puzzleGrid
import org.junit.Assert.assertEquals
import org.junit.Test

class PuzzleBoardTest {
    @Test
    fun firstThreeLevelsAreTodaysGrids() {
        assertEquals(listOf(1 to 2, 2 to 2, 2 to 3), (0..2).map { puzzleGrid(it) })
    }

    @Test
    fun laterLevelsAreNineAndTwelvePieces() {
        assertEquals(3 to 3, puzzleGrid(3))
        assertEquals(3 to 4, puzzleGrid(4))
        assertEquals(5, PUZZLE_STAGES)
    }

    @Test
    fun levelsOnlyAddPieces() {
        val sizes = (0 until PUZZLE_STAGES).map { puzzleGrid(it).let { (r, c) -> r * c } }
        assertEquals(sizes.sorted(), sizes)
        assertEquals(sizes.size, sizes.toSet().size)
    }

    @Test
    fun outOfRangeStagesStayOnTheLadder() {
        assertEquals(puzzleGrid(0), puzzleGrid(-3))
        assertEquals(puzzleGrid(PUZZLE_STAGES - 1), puzzleGrid(99))
    }

    @Test
    fun aFinishedPictureStepsUpAndARoughOneStepsDown() {
        assertEquals(1, nextPuzzleStage(0, misses = 0, pieces = 2))
        assertEquals(1, nextPuzzleStage(0, misses = 2, pieces = 2))
        assertEquals(PUZZLE_STAGES - 1, nextPuzzleStage(PUZZLE_STAGES - 1, misses = 0, pieces = 12))
        assertEquals(2, nextPuzzleStage(3, misses = 10, pieces = 9))
        assertEquals(0, nextPuzzleStage(0, misses = 9, pieces = 2))
    }
}
