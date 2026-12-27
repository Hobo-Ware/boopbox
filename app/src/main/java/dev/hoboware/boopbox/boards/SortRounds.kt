package dev.hoboware.boopbox.boards

import androidx.compose.ui.graphics.Color
import dev.hoboware.boopbox.play.Climb
import dev.hoboware.boopbox.ui.lit
import kotlin.random.Random

internal class Paint(val name: String, val color: Color) {
    val tint by lazy { lit(color) }
}

private val red = Paint("red", Color(0xFFE2553F))
private val blue = Paint("blue", Color(0xFF5B9BD5))
private val yellow = Paint("yellow", Color(0xFFF6D04D))
private val green = Paint("green", Color(0xFF6BA96B))

private val sortPaints = listOf(red, blue, yellow, green, Paint("orange", Color(0xFFF39237)), Paint("purple", Color(0xFF8E63C7)))

internal fun sortPalette(level: Int): List<Paint> = sortPaints.take(if (level <= 3) 4 else 6)

internal fun sortCounts(level: Int): Pair<Int, Int> = when (level) {
    1 -> 2 to 4
    2 -> 3 to 6
    3 -> 4 to 8
    4 -> 5 to 10
    else -> 6 to 12
}

internal enum class SortShape(val word: String) {
    CIRCLE("shape_circle"),
    SQUARE("shape_square"),
    STAR("shape_star"),
    HEART("shape_heart"),
}

internal enum class Family(val sample: String) {
    ANIMAL("lion"),
    FOOD("pear"),
    VEHICLE("ship"),
}

internal sealed interface Mark {
    data class Toy(val kind: String, val paint: Paint) : Mark
    data class Blob(val shape: SortShape, val paint: Paint) : Mark
    data class Outline(val shape: SortShape) : Mark
    data class Picture(val name: String) : Mark
}

internal class Thing(val bin: Int, val mark: Mark, val words: List<String>)

internal class Bin(val paint: Paint?, val mark: Mark?)

internal enum class SortRule { TOYS, COLOUR_OF_THINGS, FAMILY, SHAPE, COLOUR_AND_SHAPE, COLOUR_OF_SHAPES }

internal class SortRound(val rule: SortRule, val bins: List<Bin>, val things: List<Thing>)

internal class Named(val picture: String, val word: String)

internal val thingsByColour: Map<Paint, List<Named>> = mapOf(
    red to listOf(Named("strawberry", "emoji_strawberry"), Named("apple", "emoji_apple"), Named("car", "noun_car"), Named("ladybug", "emoji_ladybug")),
    yellow to listOf(Named("banana", "emoji_banana"), Named("duck", "animal_duck"), Named("star", "noun_star"), Named("sun", "noun_sun"), Named("chick", "animal_chick")),
    green to listOf(Named("frog", "animal_frog"), Named("leaf", "noun_leaf")),
    blue to listOf(Named("whale", "noun_whale"), Named("fish", "noun_fish")),
)

internal val thingsByFamily: Map<Family, List<Named>> = mapOf(
    Family.ANIMAL to listOf(
        Named("cow", "animal_cow"), Named("pig", "animal_pig"), Named("sheep", "animal_sheep"),
        Named("horse", "animal_horse"), Named("dog", "animal_dog"), Named("cat", "animal_cat"),
    ),
    Family.FOOD to listOf(Named("apple", "emoji_apple"), Named("banana", "emoji_banana"), Named("strawberry", "emoji_strawberry")),
    Family.VEHICLE to listOf(Named("car", "noun_car"), Named("bus", "noun_bus"), Named("van", "noun_van")),
)

private val rulesThatChange = listOf(SortRule.COLOUR_OF_SHAPES, SortRule.SHAPE, SortRule.FAMILY)

internal fun sortRule(level: Int, last: SortRule?, rng: Random): SortRule = when {
    level <= Climb.SORT.classicTop -> SortRule.TOYS
    level == 6 -> SortRule.COLOUR_OF_THINGS
    level == 7 -> SortRule.FAMILY
    level == 8 -> SortRule.SHAPE
    level == 9 -> SortRule.COLOUR_AND_SHAPE
    else -> rulesThatChange.filter { it != last }.random(rng)
}

private fun blob(bin: Int, shape: SortShape, paint: Paint) =
    Thing(bin, Mark.Blob(shape, paint), listOf("color_${paint.name}", shape.word))

internal val tidyToys = listOf("ball", "block", "car", "bear", "boat", "hat").map { "tidy_$it" }

internal fun toyKinds(level: Int): Int = level.coerceIn(1, tidyToys.size)

private fun named(bin: Int, it: Named) = Thing(bin, Mark.Picture(it.picture), listOf(it.word))

internal fun sortRound(level: Int, last: SortRule?, rng: Random): SortRound {
    val rule = sortRule(level, last, rng)
    return when (rule) {
        SortRule.TOYS -> {
            val (colours, toys) = sortCounts(level)
            val paints = sortPalette(level).shuffled(rng).take(colours)
            val kinds = tidyToys.shuffled(rng).take(toyKinds(level))
            SortRound(rule, paints.map { Bin(it, null) }, List(toys) { i ->
                val paint = paints[i % colours]
                val kind = kinds[(i / colours + i % colours) % kinds.size]
                Thing(i % colours, Mark.Toy(kind, paint), listOf("color_${paint.name}"))
            }.shuffled(rng))
        }
        SortRule.COLOUR_OF_THINGS -> {
            val paints = thingsByColour.keys.shuffled(rng)
            SortRound(rule, paints.map { Bin(it, null) }, paints.flatMapIndexed { i, paint ->
                thingsByColour.getValue(paint).shuffled(rng).take(2).map { named(i, it) }
            }.shuffled(rng))
        }
        SortRule.FAMILY -> {
            val families = Family.entries.shuffled(rng)
            SortRound(rule, families.map { Bin(null, Mark.Picture(it.sample)) }, families.flatMapIndexed { i, family ->
                thingsByFamily.getValue(family).shuffled(rng).take(3).map { named(i, it) }
            }.shuffled(rng))
        }
        SortRule.SHAPE, SortRule.COLOUR_OF_SHAPES -> {
            val shapes = SortShape.entries.shuffled(rng)
            val paints = listOf(red, blue, yellow, green).shuffled(rng)
            val byShape = rule == SortRule.SHAPE
            val bins = if (byShape) shapes.map { Bin(null, Mark.Outline(it)) } else paints.map { Bin(it, null) }
            SortRound(rule, bins, shapes.flatMapIndexed { s, shape ->
                listOf(s, (s + 1) % paints.size).map { p -> blob(if (byShape) s else p, shape, paints[p]) }
            }.shuffled(rng))
        }
        SortRule.COLOUR_AND_SHAPE -> {
            val shapes = SortShape.entries.shuffled(rng).take(2)
            val paints = listOf(red, blue, yellow, green).shuffled(rng).take(2)
            val pairs = paints.flatMap { paint -> shapes.map { shape -> paint to shape } }
            SortRound(rule, pairs.map { (paint, shape) -> Bin(paint, Mark.Blob(shape, paint)) }, pairs.flatMapIndexed { i, (paint, shape) ->
                List(2) { blob(i, shape, paint) }
            }.shuffled(rng))
        }
    }
}
