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
    private val loops = HashMap<String, Int>()
    private val spoken = java.util.concurrent.ConcurrentHashMap<String, Int>()
    private val spokenLengths = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private var language: String? = null

    fun load() {
        loadFolder("sound", ids, lengths)
        useLanguage(prefs.language)
    }

    @Synchronized
    fun useLanguage(id: String) {
        if (id == language) return
        spoken.values.forEach(pool::unload)
        spoken.clear()
        spokenLengths.clear()
        language = id
        loadFolder(if (id == Prefs.DEFAULT_LANGUAGE) "voice" else "voice/$id", spoken, spokenLengths)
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
    var resting = false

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
        if (!prefs.voice || prefs.soundLevel == Prefs.SOUND_OFF || fade < 0.05f || resting) return
        val line = names.toList()
        if (waiting.any { it.line == line }) return
        val now = android.os.SystemClock.uptimeMillis()
        val asked = voiceStartTime(current, line, now, afterMs, interrupt)
        if (asked == null) {
            if (interrupt) dropWaiting { true }
            return
        }
        main.removeCallbacksAndMessages(SAY_TOKEN)
        dropWaiting { it.at >= asked }
        val at = maxOf(asked, waiting.maxOfOrNull { it.endsAt } ?: 0L)
        if (at <= now) return begin(line, gapMs, now)
        val next = Waiting(line, at, at + lengthOf(line, gapMs))
        waiting += next
        main.postAtTime({ waiting -= next; begin(line, gapMs, at) }, next, at)
    }

    private fun begin(line: List<String>, gapMs: Long, at: Long) {
        main.removeCallbacksAndMessages(LINE_TOKEN)
        if (voiceStream != 0) pool.stop(voiceStream)
        var delay = 0L
        for (name in line) {
            main.postAtTime({ voiceStream = start(name, 1f, voiceGain) }, LINE_TOKEN, at + delay)
            delay += lengthOf(name) + gapMs
        }
        current = Spoken(line, at, at + delay)
    }

    private fun lengthOf(line: List<String>, gapMs: Long) = line.sumOf { lengthOf(it) + gapMs }

    private fun dropWaiting(which: (Waiting) -> Boolean) {
        val dropped = waiting.filter(which)
        dropped.forEach(main::removeCallbacksAndMessages)
        waiting -= dropped.toSet()
    }

    private class Waiting(val line: List<String>, val at: Long, val endsAt: Long)

    private var current: Spoken? = null
    private val waiting = mutableListOf<Waiting>()
    private var lastCall: String? = null
    private var callEndsAt = 0L

    fun call(name: String, volume: Float = 1f) {
        val now = android.os.SystemClock.uptimeMillis()
        val busyUntil = if (waiting.isNotEmpty()) Long.MAX_VALUE else maxOf(callEndsAt, current?.endsAt ?: 0L)
        if (callRepeats(lastCall, busyUntil, name, now)) return
        hush()
        val gain = volume * effectGain
        if (gain <= 0f) return
        callStream = start(name, 1f, gain)
        lastCall = name
        callEndsAt = now + lengthOf(name)
    }

    fun hush() {
        dropWaiting { true }
        main.removeCallbacksAndMessages(SAY_TOKEN)
        main.removeCallbacksAndMessages(LINE_TOKEN)
        current = null
        lastCall = null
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
        val SAY_TOKEN = Any()
        val LINE_TOKEN = Any()
    }
}
