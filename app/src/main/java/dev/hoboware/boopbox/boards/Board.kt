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
    COUNT("count", "ladybug", Color(0xFFD5EAD9), "Counting ladybugs", setOf(T)),
    COUNTING("counting", "ladybug", Color(0xFFD5EAD9), "Count with me", setOf(P)),
    MEMORY("memory", "cards", Color(0xFFE9DDF3), "Find the pairs", setOf(P)),
    SORT("sort", "basket", Color(0xFFF7E3C6), "Colour sort", setOf(T)),
    PATTERN("pattern", "beads", Color(0xFFDCEBF5), "What comes next", setOf(P)),
    MORE("more", "scale", Color(0xFFD6EDE6), "Which has more", setOf(P)),
    ADD("add", "abacus", Color(0xFFF6E0CF), "Adding up", setOf(S)),
    TAKE("take", "apple", Color(0xFFF4D9D9), "Take away", setOf(S)),
    MISSING("missing", "caterpillar", Color(0xFFE1EFD0), "Missing number", setOf(S)),
    TYPE("type", "typewriter", Color(0xFFD3EAE6), "Typing", setOf(T)),
    ANIMALS("animals", "cow", Color(0xFFDDEBC8), "Animal friends", setOf(T)),
    PEEKABOO("peekaboo", "blanket", Color(0xFFF7DDCA), "Peekaboo", setOf(T)),
    FEELINGS("feelings", "facebase", Color(0xFFFBEFC8), "Feelings", setOf(T)),
    SHAPES("shapes", "star", Color(0xFFD4E5F3), "Shapes and colours", setOf(T)),
    MUSIC("music", "xylophone", Color(0xFFE5DCF1), "Xylophone", setOf(T)),
    TOUCH("touch", "heart", Color(0xFFF7D8DE), "Feel it: hold and stroke", setOf(T)),
    TRAILS("trails", "car", Color(0xFFE2EFD6), "Feel it: drag along", setOf(T)),
    SWITCHES("switches", "switches", Color(0xFFF1E6D2), "Switches and knobs", setOf(T)),
    PUZZLE("puzzle", "puzzle", Color(0xFFF6E3CC), "Picture puzzle", setOf(T)),
    GEARS("gears", "gears", Color(0xFFE0ECEA), "Spinning gears", setOf(T)),
    HOUSE("house", "house", Color(0xFFD3DBEF), "Light switch house", setOf(T)),
    BUBBLES("bubbles", "bubble", Color(0xFF9FCBDD), "Bubbles", setOf(T)),
    DOODLE("doodle", "crayon", Color(0xFFF5ECDF), "Finger paint", setOf(T, P)),
    FISHING("fishing", "fish", Color(0xFFBFE3F0), "Go fishing", setOf(T, P)),
    PHONE("phone", "phone", Color(0xFFF3E3CD), "Pretend phone", setOf(T)),
    QUICK("quick", "dice", Color(0xFFDCE6F7), "Quick dots", setOf(P)),
    PATH("path", "frog", Color(0xFFDFF0D2), "Number path", setOf(P)),
    FINDSHAPE("findshape", "star", Color(0xFFD4E5F3), "Find the shape", setOf(P)),
    TRACE("trace", "car", Color(0xFFF5ECDF), "Follow the road", setOf(P)),
    RHYME("rhyme", "cat", Color(0xFFF7E3C6), "Rhyme time", setOf(P)),
    FIRSTSOUND("firstsound", "dog", Color(0xFFDCEBF5), "First sounds", setOf(P)),
    LETTERSOUND("lettersound", "letterblocks", Color(0xFFF6E0CF), "Letter sounds", setOf(P)),
    HOMES("homes", "nest", Color(0xFFDDEBC8), "Who lives here", setOf(P)),
    SITUATIONS("situations", "facebase", Color(0xFFFBEFC8), "How do they feel", setOf(P)),
    MAKETEN("maketen", "beads", Color(0xFFF6E0CF), "Make ten", setOf(S)),
    TENSONES("tensones", "abacus", Color(0xFFDCEBF5), "Tens and ones", setOf(S)),
    CLOCK("clock", "clock", Color(0xFFE5DCF1), "Clock", setOf(S)),
    MACHINE("machine", "gears", Color(0xFFE0ECEA), "Number machine", setOf(S)),
    CALCULATOR("calculator", "calculator", Color(0xFFE8F3E0), "Calculator", setOf(S)),
    MEASURE("measure", "scale", Color(0xFFF7E3C6), "Measure", setOf(S)),
    BUG("bug", "ladybug", Color(0xFFDFF0D2), "Bug coder", setOf(S)),
    TANGRAM("tangram", "puzzle", Color(0xFFF6E3CC), "Shape puzzles", setOf(S)),
    COMPOSER("composer", "xylophone", Color(0xFFE5DCF1), "Make a tune", setOf(S)),
    MISSINGSUM("missingsum", "apple", Color(0xFFF4D9D9), "Sum puzzles", setOf(S)),
    SOUNDOUT("soundout", "letterblocks", Color(0xFFF6E3CC), "Sound it out", setOf(S)),
    CHAIN("chain", "pen", Color(0xFFE1EFD0), "Word chains", setOf(S)),
    READMATCH("readmatch", "book", Color(0xFFDCEBF5), "Read and match", setOf(S)),
    TRICKY("tricky", "magnifier", Color(0xFFF4D9D9), "Tricky words", setOf(S)),
    STORY("story", "book", Color(0xFFF7E3C6), "Stories", setOf(S)),
    LIFECYCLE("lifecycle", "butterfly", Color(0xFFDFF0D2), "Life cycles", setOf(S)),
    SINKFLOAT("sinkfloat", "boat", Color(0xFFDCEBF5), "Sink or float", setOf(S)),
    FEELSCHOOL("feelschool", "calm_hug", Color(0xFFF6E0CF), "Feelings and calm", setOf(S)),
    BUILDER("builder", "letterblocks", Color(0xFFE5DCF1), "Word builder", setOf(S)),
    COMPARE("compare", "seesaw", Color(0xFFE0ECEA), "Bigger or smaller", setOf(S)),
    TUNE("tune", "drum", Color(0xFFEDE0F3), "Copy my tune", setOf(P)),
}

fun boardsFor(age: Age): List<Board> = Board.entries.filter { age in it.ages }

fun shownBoards(age: Age, hidden: Set<String>): List<Board> =
    boardsFor(age).filter { it.id !in hidden }.ifEmpty { boardsFor(age).take(1) }

fun DrawScope.drawBoardIcon(board: Board, center: Offset, box: Float) {
    Art[board.icon]?.let { drawSprite(it, center, box * 0.78f, shadow = false) }
    if (board == Board.FEELINGS || board == Board.SITUATIONS) drawFeelingFace(Feeling.HAPPY, center, box * 0.66f, 0f)
}

@Composable
fun BoardContent(board: Board) {
    when (board) {
        Board.COUNT -> CountBoard()
        Board.COUNTING -> CountWithMeBoard()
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
        Board.FISHING -> FishBoard()
        Board.PHONE -> PhoneBoard()
        Board.QUICK -> QuickDotsBoard()
        Board.PATH -> NumberPathBoard()
        Board.TUNE -> TuneBoard()
        Board.BUILDER -> WordBuilderBoard()
        Board.COMPARE -> CompareBoard()
        Board.SOUNDOUT -> SoundItOutBoard()
        Board.CHAIN -> WordChainBoard()
        Board.READMATCH -> ReadMatchBoard()
        Board.TRICKY -> TrickyWordsBoard()
        Board.STORY -> StoryBoard()
        Board.LIFECYCLE -> LifeCycleBoard()
        Board.SINKFLOAT -> SinkFloatBoard()
        Board.FEELSCHOOL -> SchoolFeelingsBoard()
        Board.MISSINGSUM -> MissingSumBoard()
        Board.COMPOSER -> ComposerBoard()
        Board.MEASURE -> MeasureBoard()
        Board.BUG -> BugCoderBoard()
        Board.TANGRAM -> TangramBoard()
        Board.MAKETEN -> MakeTenBoard()
        Board.TENSONES -> TensOnesBoard()
        Board.CLOCK -> ClockBoard()
        Board.MACHINE -> NumberMachineBoard()
        Board.CALCULATOR -> CalculatorBoard()
        Board.RHYME -> RhymeBoard()
        Board.FIRSTSOUND -> FirstSoundBoard()
        Board.LETTERSOUND -> LetterSoundBoard()
        Board.HOMES -> HomesBoard()
        Board.SITUATIONS -> SituationsBoard()
        Board.TRACE -> TraceBoard()
        Board.FINDSHAPE -> FindShapeBoard()
    }
}
