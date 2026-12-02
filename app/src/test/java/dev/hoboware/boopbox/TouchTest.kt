package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.ui.keptInside
import org.junit.Assert.assertEquals
import org.junit.Test

class TouchTest {
    private val board = IntSize(700, 1000)

    @Test
    fun aPieceInsideTheBoardStaysWhereItIs() {
        assertEquals(Offset(300f, 400f), Offset(300f, 400f).keptInside(board, 50f))
    }

    @Test
    fun aPieceDraggedPastTheBottomStopsAboveTheBoardBar() {
        assertEquals(Offset(300f, 950f), Offset(300f, 1400f).keptInside(board, 50f))
    }

    @Test
    fun aPieceDraggedPastEverySideStaysWhole() {
        assertEquals(Offset(50f, 80f), Offset(-200f, -30f).keptInside(board, 50f, 80f))
        assertEquals(Offset(650f, 920f), Offset(900f, 2000f).keptInside(board, 50f, 80f))
    }

    @Test
    fun aBoardSmallerThanThePieceCentresIt() {
        assertEquals(Offset(20f, 500f), Offset(5f, 600f).keptInside(IntSize(40, 1000), 50f, 500f))
    }
}
