package dev.hoboware.boopbox.boards

import kotlin.random.Random

internal class Emoji(val glyph: String, val word: String, val sound: String, val isFriend: Boolean = false)

internal class EmojiShelf(val icon: String, val emojis: List<Emoji>)

private fun friend(glyph: String, word: String, sound: String = "call_$word") = Emoji(glyph, word, sound, isFriend = true)

internal val emojiShelves = listOf(
    EmojiShelf(
        "🐶",
        listOf(
            friend("🐶", "dog"), friend("🐱", "cat"), friend("🐰", "bunny", "pop_3"), friend("🐻", "bear", "drum_low"),
            friend("🦁", "lion"), friend("🐸", "frog"), friend("🐷", "pig"), friend("🐮", "cow"),
            friend("🐥", "chick"), friend("🐵", "monkey", "pop_2"), friend("🐘", "elephant", "whoosh"), friend("🐧", "penguin", "pop_4"),
        ),
    ),
    EmojiShelf(
        "😀",
        listOf(
            Emoji("❤️", "heart", "heart"), Emoji("😂", "laugh", "chime"), Emoji("😴", "sleepy", "swish"),
            Emoji("🥳", "party", "popcorn_1"), Emoji("😢", "sad", "plink_1"), Emoji("😮", "wow", "plink_5"),
        ),
    ),
    EmojiShelf(
        "🍦",
        listOf(
            Emoji("🍦", "icecream", "pop_2"), Emoji("🎂", "cake", "chime"), Emoji("🍎", "apple", "pop_2"),
            Emoji("🍌", "banana", "pop_4"), Emoji("🍓", "strawberry", "pop_1"), Emoji("🍉", "watermelon", "pop_3"),
            Emoji("🍕", "pizza", "pop_2"), Emoji("🍪", "cookie", "pop_1"),
        ),
    ),
    EmojiShelf(
        "🌈",
        listOf(
            Emoji("🌈", "rainbow", "chime"), Emoji("☀️", "sun", "chime"), Emoji("🌙", "moon", "swish"),
            Emoji("⭐", "star", "plink_9"), Emoji("❄️", "snowflake", "plink_10"), Emoji("🌸", "flower", "plink_8"),
            Emoji("☂️", "umbrella", "swish"), Emoji("🦋", "butterfly", "swish"),
        ),
    ),
    EmojiShelf(
        "🚗",
        listOf(
            Emoji("🎈", "balloon", "pop_4"), Emoji("🚗", "car", "zip"), Emoji("🎵", "music", "xylo_5"),
            Emoji("🚂", "train", "whoosh"), Emoji("⛵", "boat", "swish"), Emoji("🚀", "rocket", "whoosh"),
            Emoji("🪁", "kite", "swish"), Emoji("⚽", "ball", "tok"), Emoji("🥁", "drum", "drum_low"),
            Emoji("🎁", "gift", "popcorn_1"), Emoji("🛁", "bath", "blow"), Emoji("📖", "book", "slide"),
            Emoji("👑", "crown", "chime"), Emoji("📞", "phone", "ring"),
        ),
    ),
)

internal val chatEmojis = emojiShelves.flatMap { it.emojis }

private val emojiByWord = chatEmojis.associateBy { it.word }

internal val chatFriends = chatEmojis.filter { it.isFriend }.map { it.word }

internal const val SUGGESTED = 4

internal data class Sticker(val friend: String, val doing: String) {
    val name get() = "${friend}_$doing"
    val emojis get() = listOfNotNull(emojiByWord[friend], emojiByWord[doing])

    companion object {
        fun of(name: String) = Sticker(name.substringBefore('_'), name.substringAfter('_'))
    }
}

internal fun suggest(message: List<Emoji>, stickers: List<Sticker>, shown: List<Sticker>, rng: Random): List<Sticker> {
    val last = message.lastOrNull() ?: return stickers.filter { it.doing != "sad" }.shuffled(rng).distinctBy { it.friend }.take(SUGGESTED)
    val partner = message.lastOrNull { it.isFriend != last.isFriend }
    fun Sticker.has(emoji: Emoji) = if (emoji.isFriend) friend == emoji.word else doing == emoji.word
    val fitting = stickers.filter { it.has(last) }.shuffled(rng).sortedBy { it in shown }
    val both = fitting.filter { partner != null && it.has(partner) }
    return (both + fitting).distinct().take(SUGGESTED)
}

private val kindReplies = mapOf(
    "sad" to listOf("heart", "rainbow"),
    "heart" to listOf("heart", "laugh"),
    "sleepy" to listOf("sleepy", "heart"),
    "laugh" to listOf("laugh", "party"),
    "cake" to listOf("party", "cake"),
    "party" to listOf("cake", "party"),
    "gift" to listOf("wow", "party"),
    "crown" to listOf("wow", "party"),
)

private val quietMoods = setOf("sad", "sleepy")

internal fun reply(friend: String, doings: List<String>, previous: Sticker?, stickers: List<Sticker>, rng: Random): Sticker {
    val own = stickers.filter { it.friend == friend && it != previous }
    val wanted = doings.lastOrNull()?.let { kindReplies[it] ?: listOf(it, "wow") }.orEmpty()
    return wanted.firstNotNullOfOrNull { mood -> own.firstOrNull { it.doing == mood } }
        ?: own.filterNot { it.doing in quietMoods }.random(rng)
}
