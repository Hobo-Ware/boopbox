package dev.hoboware.boopbox.boards

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import dev.hoboware.boopbox.play.Age
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.ui.drawSprite

private val T = Age.TODDLER
private val P = Age.PRESCHOOL
private val S = Age.SCHOOL

enum class Board(val id: String, val icon: String, val color: Color, val label: String, val ages: Set<Age>) {
    COUNT("count", "ladybug", Color(0xFFD5EAD9), "Counting ladybugs", setOf(T, P)),
    MEMORY("memory", "cards", Color(0xFFE9DDF3), "Find the pairs", setOf(P, S)),
    SORT("sort", "basket", Color(0xFFF7E3C6), "Colour sort", setOf(P)),
    PATTERN("pattern", "beads", Color(0xFFDCEBF5), "What comes next", setOf(P, S)),
    MORE("more", "scale", Color(0xFFD6EDE6), "Which has more", setOf(P, S)),
    ADD("add", "abacus", Color(0xFFF6E0CF), "Adding up", setOf(S)),
    TAKE("take", "apple", Color(0xFFF4D9D9), "Take away", setOf(S)),
    MISSING("missing", "caterpillar", Color(0xFFE1EFD0), "Missing number", setOf(S)),
    TYPE("type", "typewriter", Color(0xFFD3EAE6), "Typing", setOf(T, P, S)),
    ANIMALS("animals", "cow", Color(0xFFDDEBC8), "Animal friends", setOf(T, P)),
    PEEKABOO("peekaboo", "blanket", Color(0xFFF7DDCA), "Peekaboo", setOf(T)),
    FEELINGS("feelings", "facebase", Color(0xFFFBEFC8), "Feelings", setOf(T, P)),
    SHAPES("shapes", "star", Color(0xFFD4E5F3), "Shapes and colours", setOf(T, P)),
    MUSIC("music", "xylophone", Color(0xFFE5DCF1), "Xylophone", setOf(T, P, S)),
    TOUCH("touch", "heart", Color(0xFFF7D8DE), "Feel it: hold and stroke", setOf(T)),
    TRAILS("trails", "car", Color(0xFFE2EFD6), "Feel it: drag along", setOf(T, P)),
    SWITCHES("switches", "switches", Color(0xFFF1E6D2), "Switches and knobs", setOf(T, P)),
    PUZZLE("puzzle", "puzzle", Color(0xFFF6E3CC), "Picture puzzle", setOf(T, P, S)),
    GEARS("gears", "gears", Color(0xFFE0ECEA), "Spinning gears", setOf(T, P, S)),
    HOUSE("house", "house", Color(0xFFD3DBEF), "Light switch house", setOf(T, P)),
    BUBBLES("bubbles", "bubble", Color(0xFF9FCBDD), "Bubbles", setOf(T, P)),
    DOODLE("doodle", "crayon", Color(0xFFF5ECDF), "Finger paint", setOf(T, P, S)),
    PHONE("phone", "phone", Color(0xFFF3E3CD), "Pretend phone", setOf(T, P)),
}

fun boardsFor(age: Age): List<Board> = Board.entries.filter { age in it.ages }

fun shownBoards(age: Age, hidden: Set<String>): List<Board> =
    boardsFor(age).filter { it.id !in hidden }.ifEmpty { boardsFor(age).take(1) }

fun DrawScope.drawBoardIcon(board: Board, center: Offset, box: Float) {
    Art[board.icon]?.let { drawSprite(it, center, box * 0.78f, shadow = false) }
    if (board == Board.FEELINGS) drawFeelingFace(Feeling.HAPPY, center, box * 0.66f, 0f)
}

@Composable
fun BoardContent(board: Board) {
    when (board) {
        Board.COUNT -> CountBoard()
        Board.MEMORY -> MemoryBoard()
        Board.SORT -> SortBoard()
        Board.PATTERN -> PatternBoard()
        Board.MORE -> MoreBoard()
        Board.ADD -> AddBoard()
        Board.TAKE -> TakeBoard()
        Board.MISSING -> MissingBoard()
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
