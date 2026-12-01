package dev.hoboware.boopbox

import dev.hoboware.boopbox.boards.animalTask
import dev.hoboware.boopbox.boards.animalsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class AnimalsBoardTest {
    private val assets = File("src/main/assets")

    @Test
    fun firstThreeLevelsKeepTodaysSixAnimals() {
        val farm = listOf("cow", "sheep", "pig", "duck", "horse", "dog")
        (1..3).forEach { assertEquals(farm, animalsFor(it)) }
    }

    @Test
    fun lastLevelAddsThreeAnimalsAfterTheFarm() {
        val all = animalsFor(4)
        assertEquals(9, all.size)
        assertEquals(all.size, all.toSet().size)
        assertEquals(animalsFor(1), all.take(6))
    }

    @Test
    fun everyAnimalHasItsPictureNameAndCall() {
        animalsFor(4).forEach {
            assertTrue(it, File(assets, "img/$it.webp").exists())
            assertTrue(it, File(assets, "voice/animal_$it.ogg").exists())
            assertTrue(it, File(assets, "sound/call_$it.ogg").exists())
        }
    }

    @Test
    fun glowOnlyOnFirstLevelAndSoundOnlyFromThird() {
        val rng = Random(1)
        assertTrue(animalTask(1, null, rng).glow)
        (2..4).forEach { assertFalse(animalTask(it, null, rng).glow) }
        (1..2).forEach { assertFalse(animalTask(it, null, rng).bySound) }
        (3..4).forEach { assertTrue(animalTask(it, null, rng).bySound) }
    }

    @Test
    fun askedAnimalIsOnTheBoardAndNeverRepeatsBackToBack() {
        val rng = Random(7)
        (1..4).forEach { level ->
            var previous: String? = null
            repeat(200) {
                val task = animalTask(level, previous, rng)
                assertTrue(task.animal in animalsFor(level))
                assertTrue(task.animal != previous)
                previous = task.animal
            }
        }
    }

    @Test
    fun lastLevelAsksForTheNewAnimalsToo() {
        val rng = Random(3)
        val asked = (1..300).map { animalTask(4, null, rng).animal }.toSet()
        assertEquals(animalsFor(4).toSet(), asked)
    }
}
