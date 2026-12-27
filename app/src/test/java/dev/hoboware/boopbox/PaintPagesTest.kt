package dev.hoboware.boopbox

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import dev.hoboware.boopbox.boards.FRIEND_SIZE
import dev.hoboware.boopbox.boards.Rubbed
import dev.hoboware.boopbox.boards.friendFeet
import dev.hoboware.boopbox.boards.paintPages
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.Places
import dev.hoboware.boopbox.ui.Look
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PaintPagesTest {
    private val assets = File("src/main/assets")

    @Test
    fun everyPageIsDrawnInEveryThemeAndEveryFriendIsNamed() {
        paintPages.forEach { page ->
            assertEquals(friendFeet.size, page.friends.toSet().size)
            Look.entries.forEach { look ->
                val folder = if (look == Look.FELT) "img" else "img/${look.id}"
                assertTrue("${page.place} ${look.id}", File(assets, Places.file(page.place, look.id)).exists())
                page.friends.forEach { assertTrue("$it ${look.id}", File(assets, "$folder/$it.webp").exists()) }
            }
            Language.entries.forEach { language ->
                val dir = assets.voiceDir(language)
                page.friends.forEach { friend ->
                    assertTrue("${language.id} $friend", listOf("animal_$friend", "noun_${friend.substringBefore('_')}").any { File(dir, "$it.ogg").exists() })
                }
            }
        }
    }

    @Test
    fun everyFriendFitsOnThePage() {
        friendFeet.forEach { assertTrue("$it", it.x - FRIEND_SIZE / 2 >= 0f && it.x + FRIEND_SIZE / 2 <= 1f && it.y <= 0.95f) }
    }

    @Test
    fun rubbingCountsOnlyWhereTheFingerWent() {
        val page = Rubbed(width = 700f, height = 1400f, cell = 40f)
        val left = Rect(0f, 0f, 350f, 700f)
        val right = Rect(350f, 700f, 700f, 1400f)
        assertEquals(0f, page.share(left))
        page.rub(Offset(175f, 350f), reach = 120f)
        assertTrue(page.share(left) in 0.1f..0.4f)
        assertEquals(0f, page.share(right))
        page.rub(Offset(175f, 350f), reach = 600f)
        assertEquals(1f, page.share(left))
    }

    @Test
    fun oneTapOnAFriendWakesIt() {
        val width = 720f
        val box = width * FRIEND_SIZE
        val foot = Offset(200f, 600f)
        val frame = Rect(foot.x - box * 0.42f, foot.y - box * 0.9f, foot.x + box * 0.42f, foot.y)
        val page = Rubbed(width, 1200f, cell = width / 18f + 1f)
        page.rub(frame.center, reach = width * 0.15f)
        assertTrue("${page.share(frame)}", page.share(frame) >= 0.42f)
    }
}
