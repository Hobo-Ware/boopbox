package dev.hoboware.boopbox.play

import android.os.SystemClock
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.Callable
import java.util.concurrent.Executors

private const val STILL_PLAYING_MS = 8_000L
private const val NEW_VISIT_AFTER_MS = 60_000L
private const val QUICK_LOOK_SECONDS = 5
private const val FIELDS = 6

data class Visit(
    val start: LocalDateTime,
    val board: String,
    val age: String,
    val level: Int?,
    val seconds: Int,
    val touches: Int,
)

internal fun Visit.toLine() = listOf(start, board, age, level ?: "", seconds, touches).joinToString(",")

internal fun visitOf(line: String): Visit? {
    val fields = line.split(",")
    if (fields.size != FIELDS) return null
    return Visit(
        start = runCatching { LocalDateTime.parse(fields[0]) }.getOrNull() ?: return null,
        board = fields[1],
        age = fields[2],
        level = fields[3].toIntOrNull(),
        seconds = fields[4].toIntOrNull() ?: return null,
        touches = fields[5].toIntOrNull() ?: return null,
    )
}

internal data class OpenVisit(
    val board: String,
    val age: Age,
    val level: Int?,
    val start: LocalDateTime,
    val lastTouchAt: Long,
    val playedMs: Long = 0L,
    val touches: Int = 1,
) {
    fun continues(board: String, age: Age, now: Long) =
        this.board == board && this.age == age && now - lastTouchAt < NEW_VISIT_AFTER_MS

    fun touched(now: Long, newTouch: Boolean) = copy(
        lastTouchAt = now,
        playedMs = playedMs + (now - lastTouchAt).coerceAtMost(STILL_PLAYING_MS),
        touches = if (newTouch) touches + 1 else touches,
    )

    fun closed() = Visit(start, board, age.id, level, seconds = ((playedMs + 999L) / 1000L).toInt().coerceAtLeast(1), touches = touches)
}

data class BoardPlay(val board: String, val seconds: Int, val visits: Int, val longest: Int, val days: Int)

internal fun playTotals(visits: List<Visit>, since: LocalDate? = null): List<BoardPlay> = visits
    .filter { it.seconds >= QUICK_LOOK_SECONDS && (since == null || it.start.toLocalDate() >= since) }
    .groupBy { it.board }
    .map { (board, all) ->
        BoardPlay(
            board = board,
            seconds = all.sumOf { it.seconds },
            visits = all.size,
            longest = all.maxOf { it.seconds },
            days = all.distinctBy { it.start.toLocalDate() }.size,
        )
    }
    .sortedByDescending { it.seconds }

class PlayLog(private val file: File) {
    private val disk = Executors.newSingleThreadExecutor()
    private var open: OpenVisit? = null

    fun touch(board: String, age: Age, newTouch: Boolean, level: () -> Int?) {
        val now = SystemClock.elapsedRealtime()
        val visit = open
        if (visit != null && visit.continues(board, age, now)) {
            open = visit.touched(now, newTouch)
            return
        }
        if (!newTouch) return
        close()
        open = OpenVisit(board, age, level(), LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), lastTouchAt = now)
    }

    fun close() {
        val line = open?.closed()?.toLine() ?: return
        open = null
        disk.execute { file.appendText(line + "\n") }
    }

    fun text(): String = disk.submit(Callable { if (file.exists()) file.readText() else "" }).get()

    fun visits(): List<Visit> = text().lines().mapNotNull(::visitOf)
}
