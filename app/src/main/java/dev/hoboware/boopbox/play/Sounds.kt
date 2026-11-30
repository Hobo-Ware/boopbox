package dev.hoboware.boopbox.play

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import kotlin.math.roundToInt

class Sounds(private val context: Context, private val prefs: Prefs) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = HashMap<String, Int>()
    private val lengths = HashMap<String, Long>()
    private val main = Handler(Looper.getMainLooper())
    private var voiceStream = 0
    private var callStream = 0
    private var lastSaid = emptyList<String>()
    private val loops = HashMap<String, Int>()
    private val spoken = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val spokenLengths = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private var language = Prefs.DEFAULT_LANGUAGE

    fun load() {
        for (folder in listOf("sound", "voice")) loadFolder(folder, ids, lengths)
        useLanguage(prefs.language)
    }

    @Synchronized
    fun useLanguage(id: String) {
        if (id == language) return
        spoken.values.forEach(pool::unload)
        spoken.clear()
        spokenLengths.clear()
        if (id != Prefs.DEFAULT_LANGUAGE) loadFolder("voice/$id", spoken, spokenLengths)
        language = id
    }

    private fun loadFolder(folder: String, into: MutableMap<String, Int>, lengthsInto: MutableMap<String, Long>) {
        val files = context.assets.list(folder).orEmpty().filter { it.endsWith(".ogg") }
        for (file in files) {
            val name = file.removeSuffix(".ogg")
            context.assets.openFd("$folder/$file").use { fd ->
                into[name] = pool.load(fd, 1)
                lengthsInto[name] = durationOf(fd)
            }
        }
    }

    private fun durationOf(fd: android.content.res.AssetFileDescriptor): Long = runCatching {
        val extractor = MediaExtractor()
        extractor.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
        val micros = extractor.getTrackFormat(0).getLong(MediaFormat.KEY_DURATION)
        extractor.release()
        micros / 1000
    }.getOrDefault(600L)

    fun has(name: String) = spoken.containsKey(name) || name in ids

    fun lengthOf(name: String) = spokenLengths[name] ?: lengths[name] ?: 0L

    @Volatile
    var fade = 1f

    private val effectGain get() = fade * when (prefs.soundLevel) {
        Prefs.SOUND_OFF -> 0f
        Prefs.SOUND_SOFT -> SOFT_EFFECT_GAIN
        else -> 1f
    }

    private val voiceGain get() = fade * if (prefs.soundLevel == Prefs.SOUND_SOFT) SOFT_VOICE_GAIN else 1f

    fun play(name: String, rate: Float = 1f, volume: Float = 1f): Int {
        val gain = volume * effectGain
        if (gain <= 0f) return 0
        return start(name, rate, gain)
    }

    private fun start(name: String, rate: Float, gain: Float): Int {
        val id = spoken[name] ?: ids[name] ?: return 0
        return pool.play(id, gain, gain, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun say(vararg names: String, gapMs: Long = 60L, interrupt: Boolean = false, afterMs: Long = 0L) {
        if (!prefs.voice || prefs.soundLevel == Prefs.SOUND_OFF || fade < 0.05f) return
        val now = android.os.SystemClock.uptimeMillis()
        val repeat = names.toList() == lastSaid
        if (!interrupt && repeat && now < quietUntil) return
        main.removeCallbacksAndMessages(SAY_TOKEN)
        if (voiceStream != 0) pool.stop(voiceStream)
        lastSaid = names.toList()
        var delay = afterMs
        for (name in names) {
            main.postAtTime({ voiceStream = start(name, 1f, voiceGain) }, SAY_TOKEN, now + delay)
            delay += lengthOf(name) + gapMs
        }
        quietUntil = now + delay + VOICE_REST_MS
    }

    private var quietUntil = 0L

    fun call(name: String, volume: Float = 1f) {
        hush()
        val gain = volume * effectGain
        if (gain > 0f) callStream = start(name, 1f, gain)
    }

    fun hush() {
        main.removeCallbacksAndMessages(SAY_TOKEN)
        if (voiceStream != 0) pool.stop(voiceStream)
        if (callStream != 0) pool.stop(callStream)
        voiceStream = 0
        callStream = 0
    }

    fun later(delayMs: Long, block: () -> Unit) {
        main.postAtTime(block, SAY_TOKEN, android.os.SystemClock.uptimeMillis() + delayMs)
    }

    fun loop(name: String, volume: Float = 1f) {
        if (name in loops) return
        val id = ids[name] ?: return
        val gain = volume * effectGain
        if (gain <= 0f) return
        loops[name] = pool.play(id, gain, gain, 2, -1, 1f)
    }

    fun stopLoop(name: String) {
        loops.remove(name)?.let(pool::stop)
    }

    fun stopAll() {
        hush()
        lastSaid = emptyList()
        loops.values.forEach(pool::stop)
        loops.clear()
        pool.autoPause()
        pool.autoResume()
    }

    fun applyCeiling(fraction: Float) {
        val audio = context.getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (max * fraction).roundToInt().coerceIn(1, max)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
    }

    fun release() {
        stopAll()
        pool.release()
    }

    private companion object {
        const val MAX_STREAMS = 8
        const val SOFT_EFFECT_GAIN = 0.45f
        const val SOFT_VOICE_GAIN = 0.75f
        const val VOICE_REST_MS = 1500L
        val SAY_TOKEN = Any()
    }
}
