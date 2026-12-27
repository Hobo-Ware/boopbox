package dev.hoboware.boopbox.boards

import androidx.compose.ui.geometry.Offset
import kotlin.random.Random

internal class Cover(val picture: String, val solidDownTo: Float = 0.96f, val size: Float = 1f)

internal class PeekPlace(val id: String, val covers: List<Cover>, val animals: List<String>)

private val shrub = Cover("shrub")
private val crate = Cover("crate")

internal val peekPlaces = listOf(
    PeekPlace(
        "peek_farm",
        listOf(Cover("haybale"), shrub, Cover("barrel", size = 0.88f), crate, Cover("flowerbed"), Cover("wheelbarrow", solidDownTo = 0.6f)),
        listOf("cow", "pig", "sheep", "duck", "horse", "dog", "cat"),
    ),
    PeekPlace(
        "peek_forest",
        listOf(shrub, Cover("stump"), Cover("toadstool", solidDownTo = 0.55f), Cover("boulder"), Cover("fern", solidDownTo = 0.8f), Cover("log", solidDownTo = 0.55f)),
        listOf("owl", "frog", "fox", "rabbit", "bear", "mouse", "bee"),
    ),
    PeekPlace(
        "peek_playroom",
        listOf(Cover("toychest"), Cover("cushion"), Cover("hamper"), Cover("giftbox", size = 0.88f), Cover("blocks"), crate),
        listOf("cat", "dog", "bear", "monkey", "lion", "rabbit", "duck", "elephant"),
    ),
)

internal class PeekRound(val spots: Int, val hiding: Int = spots, val showing: Float) {
    val size = if (spots > 5) 0.9f else 1f
}

internal fun peekRound(level: Int) = when (level) {
    1 -> PeekRound(spots = 3, showing = 0.46f)
    2 -> PeekRound(spots = 4, showing = 0.4f)
    3 -> PeekRound(spots = 5, showing = 0.33f)
    4 -> PeekRound(spots = 6, showing = 0.26f)
    else -> PeekRound(spots = 6, hiding = 4, showing = 0f)
}

internal fun peekSpots(count: Int): List<Offset> = when (count) {
    3 -> listOf(Offset(0.3f, 0.55f), Offset(0.68f, 0.75f), Offset(0.32f, 0.96f))
    4 -> listOf(Offset(0.29f, 0.55f), Offset(0.72f, 0.64f), Offset(0.28f, 0.82f), Offset(0.7f, 0.96f))
    5 -> listOf(Offset(0.27f, 0.54f), Offset(0.74f, 0.56f), Offset(0.5f, 0.75f), Offset(0.26f, 0.96f), Offset(0.75f, 0.95f))
    else -> listOf(Offset(0.27f, 0.54f), Offset(0.74f, 0.56f), Offset(0.26f, 0.75f), Offset(0.73f, 0.77f), Offset(0.27f, 0.96f), Offset(0.74f, 0.97f))
}

internal fun nearness(foot: Float) = 0.84f + 0.16f * ((foot - 0.45f) / 0.5f).coerceIn(0f, 1f)

internal fun hideAnimals(place: PeekPlace, round: PeekRound, rng: Random): List<Pair<Cover, String?>> {
    val hidden = place.animals.shuffled(rng).take(round.hiding) + List(round.spots - round.hiding) { null }
    return place.covers.shuffled(rng).take(round.spots).zip(hidden.shuffled(rng))
}

internal fun hidingTilt(rng: Random) = (rng.nextFloat() - 0.5f) * 10f
