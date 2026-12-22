package dev.droidtop.library.theme

/** Theme IDs match the asset directories staged for each Gaming Mode host. */
object GamingBundledThemes {
    const val LANDSCAPE = "decaffe-es-de"
    const val PORTRAIT = "slate-es-de"

    fun ordered(portrait: Boolean): List<String> =
        if (portrait) listOf(PORTRAIT, LANDSCAPE) else listOf(LANDSCAPE, PORTRAIT)
}

/**
 * The theme every Gaming Mode host recommends (docs/SPEC.md 7f, "Default theme: Art Book Next, downloaded during
 * setup"; CC-BY-NC-SA, github.com/anthonycaccese/art-book-next-es-de). It is not bundled: a host downloads it on
 * first start through its own theme download, under [ID] (the repository name in ES-DE's themes list), and offers it
 * by [NAME] once it is there. The bundled [GamingBundledThemes] stay the fallback.
 */
object GamingRecommendedTheme {
    const val ID = "art-book-next-es-de"
    const val NAME = "Art Book Next"
}

/** The theme's declared name wins. Legacy theme IDs still have a readable label. */
fun gamingThemeDisplayName(id: String, declaredName: String? = null): String =
    declaredName?.takeIf(String::isNotBlank) ?: when (id) {
        GamingBundledThemes.LANDSCAPE -> "DEcaffe"
        GamingBundledThemes.PORTRAIT -> "Slate"
        GamingRecommendedTheme.ID -> GamingRecommendedTheme.NAME
        else -> id.removeSuffix("-es-de")
            .split('-', '_')
            .filter(String::isNotBlank)
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { id }
    }
