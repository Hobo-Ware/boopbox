package dev.hoboware.boopbox.play

enum class Age(val id: String, val label: String) {
    TODDLER("toddler", "Toddler, 1 to 2"),
    PRESCHOOL("preschool", "Preschool, 3 to 4"),
    SCHOOL("school", "School, 5 to 7"),
    ;

    companion object {
        fun of(id: String) = entries.firstOrNull { it.id == id } ?: TODDLER
    }
}
