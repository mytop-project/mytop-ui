package dev.droidtop.library.theme

/** Theme IDs match the asset directories staged for each Gaming Mode host. */
object GamingBundledThemes {
    const val LANDSCAPE = "decaffe-es-de"
    const val PORTRAIT = "slate-es-de"

    fun ordered(portrait: Boolean): List<String> =
        if (portrait) listOf(PORTRAIT, LANDSCAPE) else listOf(LANDSCAPE, PORTRAIT)
}

/** The theme's declared name wins. Legacy theme IDs still have a readable label. */
fun gamingThemeDisplayName(id: String, declaredName: String? = null): String =
    declaredName?.takeIf(String::isNotBlank) ?: when (id) {
        GamingBundledThemes.LANDSCAPE -> "DEcaffe"
        GamingBundledThemes.PORTRAIT -> "Slate"
        else -> id.removeSuffix("-es-de")
            .split('-', '_')
            .filter(String::isNotBlank)
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { id }
    }
