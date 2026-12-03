package dev.hoboware.boopbox.play

data class Spoken(val line: List<String>, val startedAt: Long, val endsAt: Long)

const val REPEAT_REST_MS = 400L
const val VOICE_REST_MS = 1500L
const val MIN_HEARD_MS = 1500L

fun voiceStartTime(current: Spoken?, line: List<String>, now: Long, afterMs: Long = 0L, interrupt: Boolean = false): Long? {
    val asked = now + afterMs
    if (current == null) return asked
    val rest = if (interrupt) REPEAT_REST_MS else VOICE_REST_MS
    if (line == current.line && now < current.endsAt + rest) return null
    if (now >= current.endsAt) return asked
    return maxOf(asked, minOf(current.endsAt, current.startedAt + MIN_HEARD_MS))
}

fun callRepeats(lastCall: String?, busyUntil: Long, name: String, now: Long): Boolean =
    name == lastCall && now < busyUntil
