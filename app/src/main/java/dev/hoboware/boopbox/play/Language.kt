package dev.hoboware.boopbox.play

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Letter(val key: String, val glyph: String, val picture: String?)

private fun latin(pictures: String): List<Letter> =
    ('A'..'Z').zip(pictures.split(' ')).map { (c, p) -> Letter(c.lowercase(), c.toString(), p) }

enum class Language(val id: String, val label: String, val letters: List<Letter>, val wideFont: Boolean = false) {
    EN("en", "English", latin("🍎 🐻 🐱 🐶 🥚 🐟 🍇 🏠 🍦 🧃 🔑 🦁 🌙 🪺 🐙 🐷 👑 🌈 ⭐ 🌳 ☂️ 🎻 🐳 🎄 🪀 🦓")),
    RO(
        "ro", "Română",
        listOf(
            Letter("a", "A", "✈️"), Letter("a_breve", "Ă", "🦆"), Letter("a_circ", "Â", "🍞"), Letter("b", "B", "🎈"),
            Letter("c", "C", "🏠"), Letter("d", "D", "🐬"), Letter("e", "E", "🐘"), Letter("f", "F", "🦋"),
            Letter("g", "G", "🦒"), Letter("h", "H", "🦛"), Letter("i", "I", "🐰"), Letter("i_circ", "Î", "🍦"),
            Letter("j", "J", "🧸"), Letter("k", "K", "🐨"), Letter("l", "L", "🦁"), Letter("m", "M", "🍎"),
            Letter("n", "N", "☁️"), Letter("o", "O", "🐑"), Letter("p", "P", "🐱"), Letter("q", "Q", "🏍️"),
            Letter("r", "R", "🦆"), Letter("s", "S", "☀️"), Letter("s_comma", "Ș", "🐭"), Letter("t", "T", "🚂"),
            Letter("t_comma", "Ț", "🐢"), Letter("u", "U", "🐻"), Letter("v", "V", "🦊"), Letter("w", "W", "🧇"),
            Letter("x", "X", "🎶"), Letter("y", "Y", "🪀"), Letter("z", "Z", "🦓"),
        ),
        wideFont = true,
    ),
    RU(
        "ru", "Русский",
        listOf(
            Letter("ru_a", "А", "🍉"), Letter("ru_be", "Б", "🍌"), Letter("ru_ve", "В", "🐺"), Letter("ru_ge", "Г", "🍄"),
            Letter("ru_de", "Д", "🏠"), Letter("ru_ye", "Е", "🌲"), Letter("ru_yo", "Ё", "🦔"), Letter("ru_zhe", "Ж", "🦒"),
            Letter("ru_ze", "З", "🐰"), Letter("ru_i", "И", "🧸"), Letter("ru_ikratkoye", "Й", "🥛"), Letter("ru_ka", "К", "🐱"),
            Letter("ru_el", "Л", "🦁"), Letter("ru_em", "М", "⚽"), Letter("ru_en", "Н", "👃"), Letter("ru_o", "О", "☁️"),
            Letter("ru_pe", "П", "🐧"), Letter("ru_er", "Р", "🐟"), Letter("ru_es", "С", "🐘"), Letter("ru_te", "Т", "🎂"),
            Letter("ru_u", "У", "🦆"), Letter("ru_ef", "Ф", "🚩"), Letter("ru_kha", "Х", "🍞"), Letter("ru_tse", "Ц", "🌸"),
            Letter("ru_che", "Ч", "☕"), Letter("ru_sha", "Ш", "🎈"), Letter("ru_shcha", "Щ", "🐶"), Letter("ru_hard", "Ъ", null),
            Letter("ru_yery", "Ы", "🧀"), Letter("ru_soft", "Ь", null), Letter("ru_e", "Э", "🍦"), Letter("ru_yu", "Ю", "🪀"),
            Letter("ru_ya", "Я", "🍎"),
        ),
        wideFont = true,
    ),
    ;

    companion object {
        var current by mutableStateOf(EN)

        fun of(id: String) = entries.firstOrNull { it.id == id } ?: EN
    }
}
