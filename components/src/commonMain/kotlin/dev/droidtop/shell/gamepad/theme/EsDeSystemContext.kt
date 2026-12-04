package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.strOrNull

/**
 * System-level bindings for `systemdata`-bound `text` elements --
 * transcribed from real `SystemView::updateGameCount`
 * (SystemView.cpp:966-1030, the actual source of every real format
 * below). [countsOnly] is that function's own favorites/recent special
 * case (`favoriteSystem`/`recentSystem`): those two auto-collections
 * show a bare "N games" with no favorites suffix, and their
 * gamecountGames/gamecountFavorites sub-bindings behave differently
 * (see [text]).
 */
data class EsDeSystemContext(
    val name: String?,
    val gameCount: Int,
    val favoriteCount: Int,
    val countsOnly: Boolean,
) {
    fun text(binding: String): String? {
        val games = gameCount
        val favorites = favoriteCount
        val gamesText = "$games " + plural(games, "game", "games")
        return when (binding) {
            "name", "fullname" -> name
            "gamecount" ->
                if (countsOnly) gamesText
                else "$gamesText ($favorites " + plural(favorites, "favorite", "favorites") + ")"
            "gamecountGames" -> gamesText
            "gamecountGamesNoText" -> games.toString()
            "gamecountFavorites" ->
                if (countsOnly) "" else "$favorites " + plural(favorites, "favorite", "favorites")
            "gamecountFavoritesNoText" ->
                if (countsOnly) "" else favorites.toString()
            else -> binding
        }
    }
}

private fun plural(count: Int, singular: String, pluralForm: String): String =
    if (count == 1) singular else pluralForm

/** The shared precedence for system data, game metadata and literal theme text. */
fun EsDeThemeElement.resolveThemeText(metadataText: String?, system: EsDeSystemContext?): String? {
    val systemText = strOrNull("systemdata")?.let { system?.text(it) }
    return systemText ?: if (strOrNull("metadata") != null) {
        metadataText ?: strOrNull("defaultValue")
    } else {
        strOrNull("text")
    }
}
