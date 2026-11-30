package dev.hoboware.boopbox.boards

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class Board(val id: String, val icon: String, val color: Color, val label: String) {
    COUNT("count", "ladybug", Color(0xFFD5EAD9), "Counting ladybugs"),
    TYPE("type", "typewriter", Color(0xFFD3EAE6), "Typing"),
    ANIMALS("animals", "cow", Color(0xFFDDEBC8), "Animal friends"),
    PEEKABOO("peekaboo", "blanket", Color(0xFFF7DDCA), "Peekaboo"),
    FEELINGS("feelings", "facebase", Color(0xFFFBEFC8), "Feelings"),
    SHAPES("shapes", "star", Color(0xFFD4E5F3), "Shapes and colours"),
    MUSIC("music", "xylophone", Color(0xFFE5DCF1), "Xylophone"),
    TOUCH("touch", "heart", Color(0xFFF7D8DE), "Feel it: hold and stroke"),
    TRAILS("trails", "car", Color(0xFFE2EFD6), "Feel it: drag along"),
    SWITCHES("switches", "switches", Color(0xFFF1E6D2), "Switches and knobs"),
    PUZZLE("puzzle", "puzzle", Color(0xFFF6E3CC), "Picture puzzle"),
    GEARS("gears", "gears", Color(0xFFE0ECEA), "Spinning gears"),
    HOUSE("house", "house", Color(0xFFD3DBEF), "Light switch house"),
    BUBBLES("bubbles", "bubble", Color(0xFF9FCBDD), "Bubbles"),
    DOODLE("doodle", "crayon", Color(0xFFF5ECDF), "Finger paint"),
    PHONE("phone", "phone", Color(0xFFF3E3CD), "Pretend phone"),
}

@Composable
fun BoardContent(board: Board) {
    when (board) {
        Board.COUNT -> CountBoard()
        Board.TYPE -> TypeBoard()
        Board.ANIMALS -> AnimalsBoard()
        Board.PEEKABOO -> PeekabooBoard()
        Board.FEELINGS -> FeelingsBoard()
        Board.SHAPES -> ShapesBoard()
        Board.MUSIC -> MusicBoard()
        Board.TOUCH -> TouchBoard()
        Board.TRAILS -> TrailsBoard()
        Board.SWITCHES -> SwitchBoard()
        Board.PUZZLE -> PuzzleBoard()
        Board.GEARS -> GearsBoard()
        Board.HOUSE -> HouseBoard()
        Board.BUBBLES -> BubblesBoard()
        Board.DOODLE -> DoodleBoard()
        Board.PHONE -> PhoneBoard()
    }
}
