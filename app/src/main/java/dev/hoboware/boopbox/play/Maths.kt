package dev.hoboware.boopbox.play

import kotlin.math.abs
import kotlin.random.Random

data class Question(val a: Int, val b: Int, val answer: Int, val choices: List<Int>)

data class Compare(val left: Int, val right: Int)

data class Gap(val run: List<Int>, val hole: Int, val choices: List<Int>)

data class Pattern(val cells: List<Int>, val answer: Int, val choices: List<Int>)

object Maths {
    const val CHOICES = 3

    fun choices(answer: Int, low: Int, high: Int, random: Random, count: Int = CHOICES): List<Int> {
        val near = (low..high).filter { it != answer }.shuffled(random).sortedBy { abs(it - answer) }.take(count - 1)
        return (near + answer).shuffled(random)
    }

    private fun topFor(level: Int) = when (level) {
        1 -> 5
        2, 3 -> 10
        else -> 20
    }

    fun addition(level: Int, random: Random): Question {
        val top = topFor(level)
        val total = random.nextInt(2, top + 1)
        val a = random.nextInt(1, total)
        return Question(a, total - a, total, choices(total, 1, top, random))
    }

    fun takeAway(level: Int, random: Random): Question {
        val top = topFor(level)
        val a = random.nextInt(2, top + 1)
        val b = random.nextInt(1, a)
        return Question(a, b, a - b, choices(a - b, 0, top, random))
    }

    fun compare(level: Int, random: Random): Compare {
        val (top, gap) = when (level) {
            1 -> 5 to 3
            2 -> 8 to 2
            3 -> 10 to 1
            else -> 20 to 1
        }
        while (true) {
            val left = random.nextInt(1, top + 1)
            val right = random.nextInt(1, top + 1)
            if (abs(left - right) >= gap) return Compare(left, right)
        }
    }

    fun missing(level: Int, random: Random, length: Int = 5): Gap {
        val step = when (level) {
            1, 2 -> 1
            3 -> 2
            else -> if (random.nextBoolean()) 5 else 10
        }
        val top = when (level) {
            1 -> 10
            2, 3 -> 20
            else -> if (step == 5) 50 else 100
        }
        val starts = (0..top - step * (length - 1)).filter { it % step == 0 && (level > 1 || it >= 1) }
        val start = starts[random.nextInt(starts.size)]
        val run = List(length) { start + it * step }
        val holeAt = random.nextInt(1, length)
        val hole = run[holeAt]
        val wrong = listOf(hole - step, hole + step, hole + 2 * step, hole - 2 * step, hole - 1, hole + 1)
            .filter { it >= 0 && it != hole && it in Speech.numbers }
            .distinct()
            .shuffled(random)
            .take(CHOICES - 1)
        return Gap(run, holeAt, (wrong + hole).shuffled(random))
    }

    private fun unitFor(level: Int) = when (level) {
        1 -> listOf(0, 1)
        2 -> listOf(0, 1, 2)
        3 -> listOf(0, 0, 1)
        4 -> listOf(0, 1, 1)
        else -> listOf(0, 0, 1, 1)
    }

    fun pattern(level: Int, kinds: Int, random: Random, cells: Int = 8): Pattern {
        val unit = unitFor(level)
        val picked = (0 until kinds).shuffled(random)
        val row = List(cells) { picked[unit[it % unit.size]] }
        val answer = row.last()
        val others = picked.filter { it != answer }
        val inPattern = others.filter { it in row }
        val decoys = (inPattern + others.filter { it !in row }).take(CHOICES - 1)
        return Pattern(row.dropLast(1), answer, (decoys + answer).shuffled(random))
    }
}

object Speech {
    val numbers: Set<Int> = (0..20).toSet() + setOf(25, 30, 35, 40, 45, 50, 60, 70, 80, 90, 100)

    fun number(n: Int): String? = if (n in numbers) "n$n" else null
}
