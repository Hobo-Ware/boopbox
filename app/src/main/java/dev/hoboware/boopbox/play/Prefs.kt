package dev.hoboware.boopbox.play

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Prefs(context: Context) {
    private val store = context.getSharedPreferences("boopbox", Context.MODE_PRIVATE)

    var volume by mutableStateOf(store.getFloat(KEY_VOLUME, 0.5f))
        private set
    var vibration by mutableStateOf(store.getBoolean(KEY_VIBRATION, true))
        private set
    var soundLevel by mutableStateOf(store.getInt(KEY_SOUND_LEVEL, SOUND_SOFT))
        private set
    var voice by mutableStateOf(store.getBoolean(KEY_VOICE, true))
        private set
    var sessionMinutes by mutableStateOf(store.getInt(KEY_SESSION, 0))
        private set
    var boardsPerDay by mutableStateOf(store.getInt(KEY_PER_DAY, 0))
        private set
    var hiddenBoards by mutableStateOf(store.getStringSet(KEY_HIDDEN, emptySet()).orEmpty().toSet())
        private set

    fun updateVolume(value: Float) {
        volume = value.coerceIn(0.1f, 1f)
        store.edit().putFloat(KEY_VOLUME, volume).apply()
    }

    fun updateVibration(value: Boolean) {
        vibration = value
        store.edit().putBoolean(KEY_VIBRATION, value).apply()
    }

    fun updateSoundLevel(value: Int) {
        soundLevel = value.coerceIn(SOUND_OFF, SOUND_NORMAL)
        store.edit().putInt(KEY_SOUND_LEVEL, soundLevel).apply()
    }

    fun updateVoice(value: Boolean) {
        voice = value
        store.edit().putBoolean(KEY_VOICE, value).apply()
    }

    fun updateSessionMinutes(value: Int) {
        sessionMinutes = value
        store.edit().putInt(KEY_SESSION, value).apply()
    }

    fun updateBoardsPerDay(value: Int) {
        boardsPerDay = value
        store.edit().putInt(KEY_PER_DAY, value).apply()
    }

    fun toggleBoard(id: String) {
        hiddenBoards = if (id in hiddenBoards) hiddenBoards - id else hiddenBoards + id
        store.edit().putStringSet(KEY_HIDDEN, hiddenBoards).apply()
    }

    companion object {
        const val SOUND_OFF = 0
        const val SOUND_SOFT = 1
        const val SOUND_NORMAL = 2
        private const val KEY_SOUND_LEVEL = "sound_level"
        private const val KEY_VOICE = "voice"
        private const val KEY_VOLUME = "volume"
        private const val KEY_VIBRATION = "vibration"
        private const val KEY_SESSION = "session_minutes"
        private const val KEY_HIDDEN = "hidden_boards"
        private const val KEY_PER_DAY = "boards_per_day"
    }
}
