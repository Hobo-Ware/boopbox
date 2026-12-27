package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import dev.hoboware.boopbox.boards.PuzzleCut
import dev.hoboware.boopbox.boards.TraySlots
import dev.hoboware.boopbox.boards.knobMargin
import dev.hoboware.boopbox.boards.puzzleLevel
import dev.hoboware.boopbox.boards.puzzleScenes
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PuzzleBoardTest {
    private val assets = File("src/main/assets")
    private fun grid(level: Int) = puzzleLevel(level).let { it.rows to it.cols }

    @Test
    fun levelsAddPiecesThenTakeHelpAway() {
        assertEquals(listOf(1 to 2, 2 to 2, 2 to 3, 3 to 3, 3 to 4, 3 to 4, 4 to 4, 4 to 4), (1..8).map { grid(it) })
        assertTrue(puzzleLevel(6).guide < puzzleLevel(5).guide)
        assertTrue(puzzleLevel(8).guide < puzzleLevel(7).guide / 2)
    }

    @Test
    fun toddlersNeverGetMoreThanTwelvePieces() {
        assertTrue((1..Climb.PUZZLE.toddlerTop).all { grid(it).let { (r, c) -> r * c } <= 12 })
    }

    @Test
    fun everyPictureIsBusyAndStarsSomeoneInIt() {
        puzzleScenes.forEach { scene ->
            val pictures = scene.cast.map { it.picture }
            assertTrue("${scene.place} has ${pictures.size}", pictures.size in 6..9)
            assertEquals(scene.place, pictures.size, pictures.toSet().size)
            assertTrue(scene.place, scene.star in pictures)
        }
        assertEquals(puzzleScenes.size, puzzleScenes.map { it.place }.toSet().size)
    }

    @Test
    fun everyoneStandsInsideThePicture() {
        puzzleScenes.forEach { scene ->
            scene.cast.forEach {
                val name = "${scene.place} ${it.picture}"
                assertTrue(name, it.x - it.size * 0.4f > -0.03f && it.x + it.size * 0.4f < 1.03f)
                assertTrue(name, it.foot <= 0.99f && it.foot - it.size / 0.8f > -0.02f)
            }
        }
    }

    @Test
    fun everyPlaceAndFriendIsDrawnInEveryTheme() {
        puzzleScenes.forEach { scene ->
            Look.entries.forEach { look ->
                assertTrue("${scene.place} ${look.id}", File(assets, Places.file(scene.place, look.id)).exists())
                val folder = if (look == Look.FELT) "img" else "img/${look.id}"
                scene.cast.forEach { assertTrue("${it.picture} ${look.id}", File(assets, "$folder/${it.picture}.webp").exists()) }
            }
        }
    }

    @Test
    fun everyoneInAPictureSaysTheirNameInEveryLanguage() {
        val missing = puzzleScenes.flatMap { it.cast }.map { it.picture }.toSet().flatMap { picture ->
            Language.entries.map { language -> assets.voiceDir(language) }
                .filterNot { dir -> File(dir, "animal_$picture.ogg").exists() || File(dir, "noun_${picture.substringBefore('_')}.ogg").exists() }
                .map { "${it.name} $picture" }
        }
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun knobsOnlyJoinNeighboursAndAlwaysFitThem() {
        repeat(20) { seed ->
            val cut = PuzzleCut(3, 4, Random(seed))
            for (r in 0 until 3) for (c in 0 until 4) {
                val here = cut.knobs(r, c)
                assertEquals(r == 0, here.top == 0)
                assertEquals(c == 0, here.left == 0)
                assertEquals(r == 2, here.bottom == 0)
                assertEquals(c == 3, here.right == 0)
                if (c < 3) assertEquals(0, here.right + cut.knobs(r, c + 1).left)
                if (r < 2) assertEquals(0, here.bottom + cut.knobs(r + 1, c).top)
            }
        }
    }

    @Test
    fun trayPiecesNeverOverlapEachOtherOrThePicture() {
        val area = IntSize(720, 1358)
        val frame = Rect(Offset(43f, 61f), Size(634f, 507f))
        (1..8).forEach { level ->
            val (rows, cols) = grid(level)
            val cell = Size(frame.width / cols, frame.height / rows)
            val slots = TraySlots(area, frame, rows * cols, cell)
            val piece = Size(cell.width + knobMargin(cell), cell.height + knobMargin(cell)) * slots.pieceScale
            val rects = (0 until rows * cols).map { Rect(slots.at(it) - Offset(piece.width / 2, piece.height / 2), piece) }
            rects.forEachIndexed { i, a ->
                assertTrue("level $level", a.top > frame.bottom && a.bottom <= area.height && a.left >= 0f && a.right <= area.width)
                rects.drop(i + 1).forEach { b -> assertTrue("level $level", !a.deflate(0.5f).overlaps(b.deflate(0.5f))) }
            }
        }
    }
}
