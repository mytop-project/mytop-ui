package dev.droidtop.library.integrations

/** The one rule for how well a title matches a query; lower is better. */
object SearchRank {
    const val EXACT = 0
    const val PREFIX = 1
    const val WORD = 2
    const val CONTAINS = 3

    /** The title does not show the query (a source matched on its description or another name). */
    const val OTHER = 4

    private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val SPACES = Regex("\\s+")

    fun score(title: String, query: String): Int {
        val t = title.trim().lowercase()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return OTHER
        if (t == q) return EXACT
        if (t.startsWith(q)) return PREFIX
        val words = t.split(NON_WORD).filter { it.isNotEmpty() }
        val tokens = q.split(SPACES).filter { it.isNotEmpty() }
        if (words.any { it.startsWith(q) } || (tokens.size > 1 && tokens.all { token -> words.any { it.startsWith(token) } })) return WORD
        if (t.contains(q)) return CONTAINS
        return OTHER
    }
}
