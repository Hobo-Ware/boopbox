package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.chainStep
import dev.hoboware.boopbox.boards.feelingRound
import dev.hoboware.boopbox.boards.segment
import dev.hoboware.boopbox.boards.soundOutTask
import dev.hoboware.boopbox.boards.tileChoices
import dev.hoboware.boopbox.boards.trickyTask
import dev.hoboware.boopbox.play.SchoolWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.unit.dp
import kotlin.random.Random

class ReadingBoardsTest {
    private val langs = listOf("en", "ro", "ru")

    @Test
    fun segmentKeepsDigraphsTogether() {
        assertEquals(listOf("sh", "i", "p"), segment("ship", SchoolWords.tiles.getValue("en")))
        assertEquals(listOf("d", "u", "ck"), segment("duck", SchoolWords.tiles.getValue("en")))
    }

    @Test
    fun everyChainStepChangesExactlyOneTile() {
        for (lang in langs) for (chain in SchoolWords.chains.getValue(lang)) for (step in 1 until chain.size) {
            assertNotNull("$lang ${chain[step - 1]} -> ${chain[step]}", chainStep(lang, chain, step))
        }
    }

    @Test
    fun tileChoicesHoldTheRightTileOnce() {
        val rng = Random(21)
        for (lang in langs) for (chain in SchoolWords.chains.getValue(lang)) for (step in 1 until chain.size) {
            val s = chainStep(lang, chain, step)!!
            val options = tileChoices(s.to[s.slot], s.from[s.slot], lang, rng)
            assertEquals(3, options.toSet().size)
            assertTrue(s.to[s.slot] in options)
            assertFalse(s.from[s.slot] in options)
        }
    }

    @Test
    fun soundOutAndTrickyRoundsAreFair() {
        val rng = Random(22)
        for (lang in langs) repeat(100) {
            val level = 1 + it % 3
            for (task in listOf(soundOutTask(lang, level, rng), trickyTask(lang, level, rng))) {
                assertEquals(task.options.size, task.options.toSet().size)
                assertTrue(task.answer in task.options.indices)
            }
        }
    }

    @Test
    fun feelingRoundsNeverOfferTwoRightAnswers() {
        val rng = Random(23)
        repeat(300) {
            val (id, options) = feelingRound(rng)
            assertTrue(id in options)
            val near = SchoolWords.nearFeelings.filter { id in it.toList() }.flatMap { it.toList() }.filter { it != id }
            assertTrue(options.none { o -> o in near })
        }
    }

    @Test
    fun everySentenceHasItsReadingClips() {
        for (lang in langs) {
            val keys = SchoolWords.readKeys.getValue(lang)
            for (s in SchoolWords.sentences.getValue(lang)) for (raw in s.text.split(" ")) {
                val tok = raw.trim('.', ',', '!', '?', '«', '»').let { if (lang == "en" && it == "I") it else it.lowercase() }
                assertTrue("$lang $tok", tok in keys)
            }
        }
    }
}

class CompareAndBuilderTest {
    @Test
    fun comparePairsStayTwoDigitAndLevelThreeIsClose() {
        val rng = Random(41)
        repeat(500) {
            val level = 1 + it % 3
            val (a, b) = dev.hoboware.boopbox.boards.comparePair(level, rng)
            assertTrue("$a $b", a in 10..99 && b in 10..99)
            if (level == 1) assertTrue(a <= 20 && b <= 20)
            if (level == 3 && a != b) assertTrue("$a $b", a / 10 == b / 10 || (a % 10) * 10 + a / 10 == b)
        }
    }

    @Test
    fun builderBankHoldsEveryTileOfTheWord() {
        val rng = Random(42)
        for (lang in listOf("en", "ro", "ru")) assertTrue(lang, dev.hoboware.boopbox.boards.builderWords(lang, 1).size >= 4)
        for (lang in listOf("en", "ro", "ru")) for (level in 1..3) for (id in dev.hoboware.boopbox.boards.builderWords(lang, level)) {
            val target = segment(SchoolWords.words.getValue(lang).getValue(id), SchoolWords.tiles.getValue(lang))
            val bank = dev.hoboware.boopbox.boards.builderBank(target, lang, rng)
            assertTrue("$lang $id", target.size <= 5 && bank.size in (target.size + 1)..(target.size + 2))
            val side = dev.hoboware.boopbox.boards.builderTileSize(bank.size)
            assertTrue("$lang $id", side * bank.size + 6.dp * (bank.size - 1) <= 328.dp && side >= 36.dp)
            target.groupingBy { it }.eachCount().forEach { (t, n) -> assertTrue(bank.count { it == t } >= n) }
        }
    }
}
