package dev.hoboware.boopbox.play

class Situation(val id: String, val feeling: String)

object Words {
    val rhymes: Map<String, List<List<String>>> = mapOf(
        "en" to listOf(listOf("cat", "hat"), listOf("dog", "frog"), listOf("bee", "tree"), listOf("star", "car"), listOf("moon", "spoon", "balloon"), listOf("house", "mouse"), listOf("snake", "cake"), listOf("boat", "coat"), listOf("bear", "pear", "chair"), listOf("sock", "clock"), listOf("phone", "bone")),
        "ro" to listOf(listOf("moon", "plum", "strawberry"), listOf("house", "table"), listOf("car", "hen", "bee"), listOf("balloon", "phone", "xylophone"), listOf("lion", "kite", "rainbow"), listOf("clock", "nose"), listOf("egg", "box"), listOf("puppy", "ring", "pig"), listOf("daisy", "sun"), listOf("cat", "ant"), listOf("dog", "bread")),
        "ru" to listOf(listOf("cat", "spoon"), listOf("bear", "book"), listOf("tree", "bee"), listOf("elephant", "phone", "bread"), listOf("banana", "drum"), listOf("spider", "onion"), listOf("house", "gnome"), listOf("fox", "sausage"), listOf("balloon", "torch"), listOf("hippo", "mole", "mouth"), listOf("ring", "egg"), listOf("horse", "chocolate")),
    )
    val firstSounds: Map<String, Map<String, List<String>>> = mapOf(
        "en" to mapOf("s" to listOf("sun", "sock", "snake", "snail"), "m" to listOf("moon", "mouse", "monkey", "mouth"), "f" to listOf("fish", "fox", "foot", "phone"), "l" to listOf("lion", "lamb", "ladybug"), "r" to listOf("rabbit", "ring", "rainbow"), "sh" to listOf("sheep", "ship", "shoe"), "h" to listOf("hat", "house", "horse", "hen"), "k" to listOf("cat", "car", "cake", "kite"), "b" to listOf("bee", "bear", "boat", "banana", "bone"), "ch" to listOf("chair", "chick", "chocolate")),
        "ro" to mapOf("s" to listOf("sun", "chair", "star"), "sh" to listOf("mouse", "snake", "sock"), "m" to listOf("apple", "car", "table", "snail"), "l" to listOf("lion", "moon", "spoon"), "f" to listOf("daisy", "butterfly", "ant"), "v" to listOf("cow", "fox", "ship"), "k" to listOf("house", "horse", "dog", "box", "book"), "ch" to listOf("clock", "onion", "chocolate"), "p" to listOf("cat", "pig", "bread", "fish"), "b" to listOf("balloon", "banana", "frog", "ladybug")),
        "ru" to mapOf("s" to listOf("elephant", "owl", "dog", "sun"), "sh" to listOf("balloon", "hat", "chocolate"), "m" to listOf("mouse", "car", "ant"), "l" to listOf("moon", "spoon", "onion", "boat"), "n" to listOf("nose", "sock", "foot"), "r" to listOf("daisy", "rainbow", "fish"), "z" to listOf("rabbit", "star", "snake"), "k" to listOf("cat", "cow", "book", "hen"), "b" to listOf("banana", "drum", "butterfly", "shoe")),
    )
    val letterSounds: Map<String, List<Pair<String, String>>> = mapOf(
        "en" to listOf("S" to "sun", "A" to "apple", "T" to "table", "P" to "pig", "N" to "nose", "C" to "cat", "H" to "hat", "R" to "rabbit", "M" to "moon", "D" to "dog", "F" to "fish", "B" to "bee"),
        "ro" to listOf("A" to "bee", "M" to "apple", "N" to "nose", "U" to "bear", "I" to "ring", "R" to "duck", "C" to "house", "O" to "egg", "S" to "sun", "L" to "lion", "P" to "cat", "Ș" to "mouse"),
        "ru" to listOf("А" to "watermelon", "О" to "cloud", "У" to "duck", "М" to "mouse", "С" to "elephant", "Ш" to "balloon", "Л" to "moon", "Н" to "nose", "Р" to "fish", "К" to "cat", "Т" to "cake", "Б" to "banana"),
    )
    val nearRhymes: Map<String, List<Pair<String, String>>> = mapOf(
        "en" to listOf("dog" to "sock", "boat" to "phone"),
        "ro" to listOf("moon" to "car", "lion" to "egg", "house" to "clock"),
        "ru" to listOf("cat" to "bear", "cat" to "tree", "cat" to "horse", "bear" to "tree", "bear" to "horse", "tree" to "horse", "elephant" to "house"),
    )
    val nearSounds: Map<String, List<Pair<String, String>>> = mapOf(
        "en" to listOf("s" to "sh", "sh" to "ch"),
        "ro" to listOf("s" to "sh", "sh" to "ch"),
        "ru" to listOf("s" to "sh", "s" to "z"),
    )
    val homes: List<Pair<String, String>> = listOf("bird" to "nest", "bee" to "hive", "fish" to "fishbowl", "dog" to "kennel", "spider" to "web", "cow" to "barn", "bear" to "cave", "frog" to "pond")
    val babies: List<Pair<String, String>> = listOf("chick" to "hen", "lamb" to "sheep", "calf" to "cow", "foal" to "horse", "caterpillar" to "butterfly", "tadpole" to "frog", "cub" to "bear")
    val situations: List<Situation> = listOf(Situation("balloon_gone", "sad"), Situation("ice_cream", "sad"), Situation("tower_fell", "grumpy"), Situation("ball_taken", "grumpy"), Situation("birthday", "happy"), Situation("swing", "happy"), Situation("jack_in_box", "surprised"), Situation("giant_egg", "surprised"), Situation("yawning", "sleepy"), Situation("eyes_closing", "sleepy"), Situation("pot_hat", "silly"), Situation("funny_faces", "silly"))
}
