package dev.droidtop.library.settings

/** The quit prompt for a locally running game in Gaming Mode. */
object GamingQuitPrompt {
    const val ACTION = "Quit"
    const val WARNING = "Unsaved progress may be lost."

    fun question(game: String?): String =
        game?.takeIf(String::isNotBlank)?.let { "Quit $it?" } ?: "Quit this game?"
}
