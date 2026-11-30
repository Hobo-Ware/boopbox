package dev.hoboware.boopbox.play

import dev.hoboware.boopbox.boards.Board
import java.time.LocalDate
import kotlin.random.Random

fun todaysBoards(shown: List<Board>, perDay: Int, day: Long = LocalDate.now().toEpochDay()): List<Board> {
    if (perDay <= 0 || shown.size <= perDay) return shown
    val picked = shown.shuffled(Random(day)).take(perDay).toSet()
    return shown.filter { it in picked }
}
