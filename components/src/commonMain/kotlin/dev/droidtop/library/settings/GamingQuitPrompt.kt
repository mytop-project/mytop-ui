package dev.droidtop.library.settings

/** The quit prompt for a locally running game in Gaming Mode. */
object GamingQuitPrompt {
    const val ACTION = "Quit"
    const val ACTION_AGAIN = "Request quit again"
    const val DESCRIPTION = "Ends the game the way it ends itself"
    const val EXTERNAL = "Quit it from the game or its launcher."
    const val WARNING = "Unsaved progress may be lost."

    fun question(game: String?): String =
        game?.takeIf(String::isNotBlank)?.let { "Quit $it?" } ?: "Quit this game?"
}
