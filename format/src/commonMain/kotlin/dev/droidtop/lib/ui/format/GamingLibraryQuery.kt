package dev.droidtop.lib.ui.format

/** All search words must match the same title or metadata field. */
class GamingSearch(query: String, private val normalize: (String) -> String) {
    private val words = fold(query).split(' ').filter(String::isNotEmpty)

    fun matches(text: String): Boolean {
        if (words.isEmpty()) return true
        val candidate = fold(text)
        return words.all { it in candidate }
    }

    private fun fold(text: String): String = buildString {
        for (character in normalize(text.filterNot { it in "™®©℠" }).lowercase()) {
            when {
                character in "’‘ʼ'`" -> Unit
                character.category in combiningMarks -> Unit
                character == '&' -> append(" and ")
                character in 'a'..'z' || character in '0'..'9' -> append(character)
                else -> append(' ')
            }
        }
    }
}

private val combiningMarks = setOf(
    CharCategory.NON_SPACING_MARK,
    CharCategory.COMBINING_SPACING_MARK,
    CharCategory.ENCLOSING_MARK,
)

/** Keeps missing facts at the end of the list in either sort direction. */
fun <Entry> gamingLibrarySort(
    byTitle: Comparator<Entry>,
    byFact: Comparator<Entry>,
    hasFact: (Entry) -> Boolean,
): Comparator<Entry> = Comparator { left, right ->
    val leftHasFact = hasFact(left)
    val rightHasFact = hasFact(right)
    when {
        leftHasFact != rightHasFact -> if (leftHasFact) -1 else 1
        leftHasFact -> byFact.compare(left, right).takeIf { it != 0 } ?: byTitle.compare(left, right)
        else -> byTitle.compare(left, right)
    }
}
