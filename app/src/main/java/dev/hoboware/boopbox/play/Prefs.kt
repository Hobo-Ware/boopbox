package dev.hoboware.boopbox.play

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    var darkWhenLow by mutableStateOf(store.getBoolean(KEY_DARK_WHEN_LOW, false))
        private set
    var boardsPerDay by mutableStateOf(store.getInt(KEY_PER_DAY, 0))
        private set
    var timeUp by mutableStateOf(store.getString(KEY_TIME_UP, TIME_UP_FADE).orEmpty())
        private set
    var age by mutableStateOf(Age.of(store.getString(KEY_AGE, Age.TODDLER.id).orEmpty()))
        private set
    var look by mutableStateOf(store.getString(KEY_LOOK, DEFAULT_LOOK).orEmpty())
        private set
    var language by mutableStateOf(store.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE).orEmpty())
        private set
    var childName by mutableStateOf(store.getString(KEY_CHILD_NAME, "").orEmpty())
        private set
    var emojiKeys by mutableStateOf(store.getBoolean(KEY_EMOJI_KEYS, false))
        private set
    var levelEdits by mutableIntStateOf(0)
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

    fun updateTimeUp(value: String) {
        timeUp = value
        store.edit().putString(KEY_TIME_UP, value).apply()
    }

    fun updateDarkWhenLow(value: Boolean) {
        darkWhenLow = value
        store.edit().putBoolean(KEY_DARK_WHEN_LOW, value).apply()
    }

    fun updateBoardsPerDay(value: Int) {
        boardsPerDay = value
        store.edit().putInt(KEY_PER_DAY, value).apply()
    }

    fun updateAge(value: Age) {
        age = value
        store.edit().putString(KEY_AGE, value.id).apply()
    }

    fun updateLook(id: String) {
        look = id
        store.edit().putString(KEY_LOOK, id).apply()
    }

    fun updateChildName(value: String) {
        childName = value.take(LONGEST_NAME)
        store.edit().putString(KEY_CHILD_NAME, childName).apply()
    }

    fun updateEmojiKeys(value: Boolean) {
        emojiKeys = value
        store.edit().putBoolean(KEY_EMOJI_KEYS, value).apply()
    }

    fun updateLanguage(id: String) {
        language = id
        store.edit().putString(KEY_LANGUAGE, id).apply()
    }

    fun level(game: String, age: Age): Int? =
        store.getInt("level_${age.id}_$game", 0).takeIf { it > 0 }

    fun updateLevel(game: String, age: Age, value: Int) {
        store.edit().putInt("level_${age.id}_$game", value).apply()
    }

    fun goodRounds(game: String, age: Age) = store.getInt("good_${age.id}_$game", 0)

    fun updateClimb(game: String, age: Age, level: Int, goodRounds: Int) {
        store.edit().putInt("level_${age.id}_$game", level).putInt("good_${age.id}_$game", goodRounds).apply()
    }

    fun editLevel(game: String, age: Age, value: Int) {
        updateClimb(game, age, level = value, goodRounds = 0)
        levelEdits++
    }

    fun nextTurn(game: String): Int {
        val turn = store.getInt("turn_$game", 0)
        store.edit().putInt("turn_$game", turn + 1).apply()
        return turn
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
        private const val KEY_TIME_UP = "time_up"
        private const val KEY_DARK_WHEN_LOW = "dark_when_low"
        const val TIME_UP_FADE = "fade"
        const val TIME_UP_MOON = "moon"
        private const val KEY_HIDDEN = "hidden_boards"
        private const val KEY_PER_DAY = "boards_per_day"
        private const val KEY_AGE = "age"
        private const val KEY_LOOK = "look"
        const val DEFAULT_LOOK = "felt"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CHILD_NAME = "child_name"
        private const val KEY_EMOJI_KEYS = "emoji_keys"
        const val LONGEST_NAME = 8
        const val DEFAULT_LANGUAGE = "en"
    }
}
