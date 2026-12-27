package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Emoji
import dev.hoboware.boopbox.boards.SUGGESTED
import dev.hoboware.boopbox.boards.Sticker
import dev.hoboware.boopbox.boards.chatEmojis
import dev.hoboware.boopbox.boards.chatFriends
import dev.hoboware.boopbox.boards.nameOf
import dev.hoboware.boopbox.boards.reply
import dev.hoboware.boopbox.boards.suggest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class EmojisTest {
    private val files = File("src/main/assets/sticker").list().orEmpty().map { it.removeSuffix(".webp") }
    private val stickers = files.filterNot { it.endsWith("_face") }.map(Sticker::of)

    private fun emoji(word: String) = chatEmojis.first { it.word == word }

    private fun suggested(vararg words: String, shown: List<Sticker> = emptyList(), seed: Int = 1) =
        suggest(words.map(::emoji), stickers, shown, Random(seed))

    @Test
    fun everyEmojiBringsFourStickersThatShowIt() {
        chatEmojis.forEach { key ->
            val offered = suggested(key.word)
            assertEquals(key.word, SUGGESTED, offered.toSet().size)
            assertTrue(key.word, offered.all { key.word == it.friend || key.word == it.doing })
        }
    }

    @Test
    fun aFriendAndAThingTogetherComeFirst() {
        assertEquals(Sticker("dog", "heart"), suggested("dog", "heart").first())
        assertEquals(Sticker("dog", "heart"), suggested("heart", "dog").first())
        assertEquals(Sticker("cat", "cake"), suggested("cat", "apple", "cake").first())
    }

    @Test
    fun pressingTheSameEmojiAgainBringsNewStickers() {
        val first = suggested("frog")
        assertTrue(suggested("frog", shown = first, seed = 2).none { it in first })
    }

    @Test
    fun anEmptyMessageStillOffersFourDifferentFriends() {
        repeat(50) { seed ->
            val offered = suggest(emptyList(), stickers, emptyList(), Random(seed))
            assertEquals(SUGGESTED, offered.map { it.friend }.toSet().size)
            assertTrue(offered.none { it.doing == "sad" })
        }
    }

    @Test
    fun theFriendAnswersKindly() {
        fun answer(vararg doings: String) = reply("bear", doings.toList(), null, stickers, Random(1))
        assertEquals("heart", answer("sad").doing)
        assertEquals("party", answer("cake").doing)
        assertEquals("sleepy", answer("sleepy").doing)
        assertTrue((1..50).all { reply("bear", emptyList(), null, stickers, Random(it)).doing != "sad" })
    }

    @Test
    fun aSadMessageIsComfortedEvenRightAfterAHeart() {
        chatFriends.forEach { friend ->
            assertEquals("rainbow", reply(friend, listOf("sad"), Sticker(friend, "heart"), stickers, Random(1)).doing)
        }
    }

    @Test
    fun aHeartIsNeverAnsweredWithASleepyFriend() {
        chatFriends.forEach { friend ->
            assertEquals("laugh", reply(friend, listOf("heart"), Sticker(friend, "heart"), stickers, Random(1)).doing)
        }
    }

    @Test
    fun theFriendNeverSendsTheSameStickerTwiceInARow() {
        chatFriends.forEach { friend ->
            val first = reply(friend, listOf("heart"), null, stickers, Random(1))
            assertNotEquals(first, reply(friend, listOf("heart"), first, stickers, Random(1)))
        }
    }

    @Test
    fun everyStickerIsMadeOfEmojisOnTheKeyboard() {
        stickers.forEach { assertEquals(it.name, 2, it.emojis.size) }
        chatFriends.forEach { assertTrue(it, "${it}_face" in files) }
    }

    @Test
    fun everyEmojiSaysItsNameInEveryLanguage() {
        listOf("voice", "voice/ro", "voice/ru").forEach { folder ->
            val lines = File("src/main/assets/$folder").list().orEmpty().map { it.removeSuffix(".ogg") }.toSet()
            chatEmojis.forEach { key: Emoji -> assertNotNull("$folder ${key.word}", nameOf(key, lines::contains)) }
        }
    }

    @Test
    fun everyEmojiHasItsSound() {
        val sounds = File("src/main/assets/sound").list().orEmpty().map { it.removeSuffix(".ogg") }.toSet()
        chatEmojis.forEach { assertTrue(it.sound, it.sound in sounds) }
    }
}
