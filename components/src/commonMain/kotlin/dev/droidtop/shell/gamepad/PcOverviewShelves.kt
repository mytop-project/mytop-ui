package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.query.ListPlace
import dev.droidtop.shell.gamepad.query.OwnershipOptions
import dev.droidtop.shell.gamepad.query.addedEpochMs
import dev.droidtop.shell.gamepad.query.isInstalled
import dev.droidtop.shell.gamepad.query.ownershipExclusion

/**
 * PC Games' Overview (docs/SPEC.md 7i): Continue playing, Recently added, Update available, Favourites, Not played
 * yet (once something has been played) and Installed (when something is not), each capped at [SHELF_LIMIT]. An empty
 * shelf is left out. When none of them has anything but the library is not empty, one "Your library" fallback shelf
 * lists the games an ordinary list shows, so a populated library is never drawn as empty. Pure.
 */
fun gamingPcOverviewShelves(
    games: List<LibraryEntry>,
    now: Long,
    options: OwnershipOptions = OwnershipOptions(),
): List<GamingHomeShelf<LibraryEntry>> {
    val listed = games.filter { ownershipExclusion(it, ListPlace.LIST, options) == null }
    val active = games.filter { ownershipExclusion(it, ListPlace.ACTIVITY, options) == null }
    val byRecency = compareByDescending<LibraryEntry> { it.lastPlayedEpochMs ?: 0L }.thenBy { it.title.lowercase() }
    val byAdded = compareByDescending<LibraryEntry> { it.addedEpochMs() }.thenBy { it.title.lowercase() }
    fun shelf(id: String, title: String, all: List<LibraryEntry>, order: Comparator<LibraryEntry> = byRecency) =
        all.takeIf { it.isNotEmpty() }?.let { GamingHomeShelf(id, title, it.sortedWith(order).take(SHELF_LIMIT), it.size) }
    val installed = active.filter { it.isInstalled }
    val shelves = listOfNotNull(
        shelf("continue", "Continue playing", active.filter { entry -> entry.lastPlayedEpochMs?.let { it <= now } == true }),
        shelf("added", "Recently added", listed.filter { it.addedEpochMs() > 0L }, byAdded),
        // A game whose files are missing cannot be updated, so it is not offered one.
        shelf("updates", "Update available", listed.filter { it.availableUpdate != null && !it.missing }),
        shelf("favourites", "Favourites", listed.filter { it.favorite }),
        if (listed.any { it.lastPlayedEpochMs != null }) {
            shelf("unplayed", "Not played yet", listed.filter { it.lastPlayedEpochMs == null && it.isInstalled }, byAdded)
        } else {
            null
        },
        if (installed.size < listed.size) shelf("installed", "Installed", installed) else null,
    )
    if (shelves.isNotEmpty()) return shelves
    return listOfNotNull(libraryFallbackShelf(listed, LibraryEntry::id, LibraryEntry::title))
}

/** PC Games' grid tabs, in the order the strip draws them after Overview. */
enum class GamingGridTab(val label: String) { ALL("All games"), INSTALLED("Installed"), FAVOURITES("Favourites") }

/** The orders a grid can be in. */
enum class GamingGridSort(val title: String, val order: String) {
    NAME("Name", "A to Z"),
    PLAYED("Last played", "Newest first"),
    ADDED("Date added", "Newest first"),
    TIME("Play time", "Most first"),
}

/** The games of one grid tab, sorted. Hidden games are on none. Pure. */
fun gamingGridGames(
    games: List<LibraryEntry>,
    tab: GamingGridTab,
    sort: GamingGridSort,
    options: OwnershipOptions = OwnershipOptions(),
): List<LibraryEntry> {
    val place = if (tab == GamingGridTab.INSTALLED) ListPlace.ACTIVITY else ListPlace.LIST
    val kept = games.filter { ownershipExclusion(it, place, options) == null }.filter {
        when (tab) {
            GamingGridTab.ALL -> true
            GamingGridTab.INSTALLED -> it.isInstalled
            GamingGridTab.FAVOURITES -> it.favorite
        }
    }
    return gamingSorted(kept, sort)
}

/** [games] in [sort]'s order, ties by name. Pure. */
fun gamingSorted(games: List<LibraryEntry>, sort: GamingGridSort): List<LibraryEntry> {
    val byName = compareBy<LibraryEntry> { it.title.lowercase() }
    return games.sortedWith(
        when (sort) {
            GamingGridSort.NAME -> byName
            GamingGridSort.PLAYED -> compareByDescending<LibraryEntry> { it.lastPlayedEpochMs ?: 0L }.then(byName)
            GamingGridSort.ADDED -> compareByDescending<LibraryEntry> { it.addedEpochMs() }.then(byName)
            GamingGridSort.TIME -> compareByDescending<LibraryEntry> { it.playtimeSeconds }.then(byName)
        },
    )
}
