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
    var sessionMinutes by mutableStateOf(store.getInt(KEY_SESSION, 0))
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

    fun updateSessionMinutes(value: Int) {
        sessionMinutes = value
        store.edit().putInt(KEY_SESSION, value).apply()
    }

    fun toggleBoard(id: String) {
        hiddenBoards = if (id in hiddenBoards) hiddenBoards - id else hiddenBoards + id
        store.edit().putStringSet(KEY_HIDDEN, hiddenBoards).apply()
    }

    private companion object {
        const val KEY_VOLUME = "volume"
        const val KEY_VIBRATION = "vibration"
        const val KEY_SESSION = "session_minutes"
        const val KEY_HIDDEN = "hidden_boards"
    }
}
