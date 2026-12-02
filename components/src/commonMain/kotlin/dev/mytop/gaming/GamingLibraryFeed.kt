package dev.mytop.gaming

import kotlinx.coroutines.flow.StateFlow

/** Independent library streams allow the Games and Apps sections to load at their own pace. */
interface GamingLibraryFeed<Entry> {
    val games: StateFlow<List<Entry>?>
    val apps: StateFlow<List<Entry>?>

    suspend fun observeGames(rescan: Boolean)
    suspend fun observeApps(rescan: Boolean)
}
