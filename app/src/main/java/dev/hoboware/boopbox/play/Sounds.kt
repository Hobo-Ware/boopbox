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

class Sounds(private val context: Context) {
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
    private val loops = HashMap<String, Int>()

    fun load() {
        for (folder in listOf("sound", "voice")) {
            val files = context.assets.list(folder).orEmpty().filter { it.endsWith(".ogg") }
            for (file in files) {
                val path = "$folder/$file"
                val name = file.removeSuffix(".ogg")
                context.assets.openFd(path).use { fd ->
                    ids[name] = pool.load(fd, 1)
                    lengths[name] = durationOf(fd)
                }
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

    fun has(name: String) = name in ids

    fun lengthOf(name: String) = lengths[name] ?: 0L

    fun play(name: String, rate: Float = 1f, volume: Float = 1f): Int {
        val id = ids[name] ?: return 0
        return pool.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun say(vararg names: String, gapMs: Long = 60L) {
        main.removeCallbacksAndMessages(SAY_TOKEN)
        if (voiceStream != 0) pool.stop(voiceStream)
        var delay = 0L
        for (name in names) {
            val at = android.os.SystemClock.uptimeMillis() + delay
            main.postAtTime({ voiceStream = play(name) }, SAY_TOKEN, at)
            delay += lengthOf(name) + gapMs
        }
    }

    fun later(delayMs: Long, block: () -> Unit) {
        main.postAtTime(block, SAY_TOKEN, android.os.SystemClock.uptimeMillis() + delayMs)
    }

    fun loop(name: String, volume: Float = 1f) {
        if (name in loops) return
        val id = ids[name] ?: return
        loops[name] = pool.play(id, volume, volume, 2, -1, 1f)
    }

    fun stopLoop(name: String) {
        loops.remove(name)?.let(pool::stop)
    }

    fun stopAll() {
        main.removeCallbacksAndMessages(SAY_TOKEN)
        loops.values.forEach(pool::stop)
        loops.clear()
        if (voiceStream != 0) pool.stop(voiceStream)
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
        val SAY_TOKEN = Any()
    }
}
