package dev.droidtop.library.theme

/** Theme IDs match the asset directories staged for each Gaming Mode host. */
object GamingBundledThemes {
    const val LANDSCAPE = "decaffe-es-de"
    const val PORTRAIT = "slate-es-de"

    fun ordered(portrait: Boolean): List<String> =
        if (portrait) listOf(PORTRAIT, LANDSCAPE) else listOf(LANDSCAPE, PORTRAIT)
}
