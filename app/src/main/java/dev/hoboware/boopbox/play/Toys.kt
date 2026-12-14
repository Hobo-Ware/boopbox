package dev.hoboware.boopbox.play

import androidx.compose.runtime.staticCompositionLocalOf

class Toys(val sounds: Sounds, val buzz: Buzz, val prefs: Prefs, val plays: PlayLog) {
    fun hush() {
        sounds.stopAll()
        buzz.stop()
    }
}

val LocalToys = staticCompositionLocalOf<Toys> { error("Toys not provided") }
