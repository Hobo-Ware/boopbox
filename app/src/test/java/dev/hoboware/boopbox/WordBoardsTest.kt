package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.Cue
import dev.hoboware.boopbox.boards.firstSoundTask
import dev.hoboware.boopbox.boards.homeTask
import dev.hoboware.boopbox.boards.letterTask
import dev.hoboware.boopbox.boards.rhymeTask
import dev.hoboware.boopbox.boards.situationTask
import dev.hoboware.boopbox.play.Language
import dev.hoboware.boopbox.play.Words
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class WordBoardsTest {
    private val assets = File("src/main/assets")
    private val langs = Language.entries.map { it.id }

    private fun picture(cue: Cue) = (cue as Cue.Picture).id

    @Test
    fun rhymeAnswersRhymeAndWrongOnesDoNot() {
        val rng = Random(7)
        for (lang in langs) repeat(300) { round ->
            val task = rhymeTask(lang, 1 + round % 3, rng)
            val shown = picture(task.shown)
            val group = Words.rhymes.getValue(lang).first { shown in it }
            val ids = task.options.map(::picture)
            assertEquals(ids.size, ids.toSet().size)
            assertTrue(ids[task.answer] in group)
            ids.filterIndexed { i, _ -> i != task.answer }.forEach { wrong ->
                assertFalse("$lang $shown vs $wrong", wrong in group)
                val near = Words.nearRhymes.getValue(lang)
                val wrongGroups = Words.rhymes.getValue(lang).filter { wrong in it }
                wrongGroups.forEach { g ->
                    assertFalse("$lang too close: $shown $wrong", near.any { (a, b) -> (a in group && b in g) || (b in group && a in g) })
                }
            }
        }
    }

    @Test
    fun firstSoundAnswersShareTheSound() {
        val rng = Random(8)
        for (lang in langs) repeat(300) { round ->
            val task = firstSoundTask(lang, 1 + round % 3, rng)
            val shown = picture(task.shown)
            val sounds = Words.firstSounds.getValue(lang)
            val ids = task.options.map(::picture)
            assertTrue(sounds.values.any { shown in it && ids[task.answer] in it })
            ids.filterIndexed { i, _ -> i != task.answer }.forEach { wrong ->
                assertFalse(sounds.values.any { shown in it && wrong in it })
            }
        }
    }

    @Test
    fun letterRoundsPickTheLettersWord() {
        val rng = Random(9)
        for (language in Language.entries) repeat(200) { round ->
            val task = letterTask(language, 1 + round % 3, rng)
            val glyph = (task.shown as Cue.Glyph).text
            val ids = task.options.map(::picture)
            assertTrue(Words.letterSounds.getValue(language.id).any { it.first == glyph && it.second == ids[task.answer] })
        }
    }

    @Test
    fun homesBabiesAndFeelingsHaveOneRightAnswer() {
        val rng = Random(10)
        repeat(300) { round ->
            val home = homeTask(1 + round % 3, rng)
            assertEquals(home.options.size, home.options.toSet().size)
            val feel = situationTask(1 + round % 3, rng)
            assertEquals(feel.options.size, feel.options.toSet().size)
        }
    }

    @Test
    fun everyWordHasItsPictureAndVoice() {
        val missing = mutableListOf<String>()
        for (language in Language.entries) {
            val lang = language.id
            val voice = if (lang == "en") "voice" else "voice/$lang"
            val voiced = lang in setOf("en", "ro", "ru")
            val used = Words.rhymes.getValue(lang).flatten() + Words.firstSounds.getValue(lang).values.flatten() +
                Words.letterSounds.getValue(lang).map { it.second } + (Words.homes + Words.babies).flatMap { listOf(it.first, it.second) }
            used.toSet().forEach { id ->
                if (!File(assets, "img/$id.webp").exists()) missing += "img/$id"
                if (voiced && !File(assets, "$voice/noun_$id.ogg").exists()) missing += "$voice/noun_$id"
            }
            Words.letterSounds.getValue(lang).forEach { (glyph, _) ->
                val key = language.letters.firstOrNull { it.glyph == glyph }?.key ?: glyph.lowercase()
                if (voiced && !File(assets, "$voice/lname_$key.ogg").exists()) missing += "$voice/lname_$key"
            }
            Words.situations.forEach { if (voiced && !File(assets, "$voice/sit_${it.id}.ogg").exists()) missing += "$voice/sit_${it.id}" }
        }
        Words.situations.forEach { if (!File(assets, "img/sit_${it.id}.webp").exists()) missing += "img/sit_${it.id}" }
        assertTrue("missing: ${missing.toSet().take(20)} (${missing.toSet().size})", missing.isEmpty())
    }
}

class LetterNearTest {
    @Test
    fun nearLettersAreNeverOfferedTogether() {
        val rng = kotlin.random.Random(31)
        for (lang in dev.hoboware.boopbox.play.Language.entries) repeat(200) {
            val task = dev.hoboware.boopbox.boards.letterTask(lang, 3, rng)
            val ids = task.options.map { (it as dev.hoboware.boopbox.boards.Cue.Picture).id }.toSet()
            val pairs = mapOf("en" to setOf("sun"), "ru" to setOf("elephant", "balloon"), "ro" to setOf("sun", "mouse"))
            val clash = pairs[lang.id]
            val answer = (task.options[task.answer] as dev.hoboware.boopbox.boards.Cue.Picture).id
            if (clash != null && clash.size == 2 && answer in clash) org.junit.Assert.assertFalse("${lang.id} $ids", ids.containsAll(clash))
        }
    }
}
