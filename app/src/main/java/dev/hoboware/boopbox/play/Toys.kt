package dev.hoboware.boopbox.play

import androidx.compose.runtime.staticCompositionLocalOf

class Toys(val sounds: Sounds, val buzz: Buzz, val prefs: Prefs, val plays: PlayLog) {
    fun hush() {
        sounds.stopAll()
        buzz.stop()
    }

    fun sayName(picture: String) {
        val sound = "call_$picture"
        val name = listOf("animal_$picture", "noun_${picture.substringBefore('_')}").firstOrNull(sounds::has)
        if (sounds.has(sound)) sounds.call(sound, volume = 0.8f)
        if (name != null) sounds.say(name, interrupt = !sounds.has(sound), afterMs = sounds.lengthOf(sound))
    }
}

val LocalToys = staticCompositionLocalOf<Toys> { error("Toys not provided") }
