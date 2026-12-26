package io.eddiegulay.tempo.search

/**
 * Splits labels already sorted by their lowercase form into runs: one before A for digits and
 * symbols, one per letter A to Z, and one after Z for every other script.
 */
fun <T> appSections(sorted: List<T>, label: (T) -> String): List<List<T>> {
    val sections = mutableListOf<MutableList<T>>()
    var current: Char? = null
    for (item in sorted) {
        val first = label(item).lowercase().firstOrNull() ?: '#'
        val section = when {
            first < 'a' -> '#'
            first <= 'z' -> first
            else -> '~'
        }
        if (section != current) sections.add(mutableListOf())
        current = section
        sections.last().add(item)
    }
    return sections
}
