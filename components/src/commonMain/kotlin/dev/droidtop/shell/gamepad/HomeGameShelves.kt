package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.query.ListPlace
import dev.droidtop.shell.gamepad.query.OwnershipOptions
import dev.droidtop.shell.gamepad.query.addedEpochMs
import dev.droidtop.shell.gamepad.query.ownershipExclusion

/**
 * Home's game rows (docs/SPEC.md 7i, "Home"): "Recent games" (what was played, else what was added), then
 * "Most played". [others] (Retro games and apps that are games) join both with no ownership rule. When neither row
 * has anything to show but the library is not empty, one "Your library" fallback shelf lists the games a List shows
 * ([others] too, unless hidden) so a populated library is never drawn as empty. Empty on a library with no game a
 * List shows. Pure.
 */
fun gamingHomeShelves(
    games: List<LibraryEntry>,
    others: List<LibraryEntry>,
    now: Long,
    options: OwnershipOptions = OwnershipOptions(),
    recentTitle: String = "Recent games",
    isRecentlyAdded: (LibraryEntry) -> Boolean = { true },
): List<GamingHomeShelf<LibraryEntry>> {
    val listedGames = games.filter { ownershipExclusion(it, ListPlace.LIST, options) == null }
    val listed = listedGames + others
    val active = games.filter { ownershipExclusion(it, ListPlace.ACTIVITY, options) == null } + others
    val recent = rankRecentGames(
        listed, active, now, LibraryEntry::title, LibraryEntry::lastPlayedEpochMs,
        addedAt = { entry -> entry.addedEpochMs().takeIf { it > 0L && isRecentlyAdded(entry) } },
    )
    val shelves = listOfNotNull(
        recentGamesShelf(recent, recentTitle),
        gamingMostPlayedShelf(games + others, options),
    )
    if (shelves.isNotEmpty()) return shelves
    // Others have no ownership rule, but a hidden one is still hidden.
    val library = listedGames + others.filter { ownershipExclusion(it, ListPlace.LIST, null) == null }
    return listOfNotNull(libraryFallbackShelf(library, LibraryEntry::id, LibraryEntry::title))
}

/**
 * "Most played": every game played at least [MOST_PLAYED_MIN] times, most played first; none until two games qualify,
 * since one card is not a row. Pure.
 */
fun gamingMostPlayedShelf(all: List<LibraryEntry>, options: OwnershipOptions = OwnershipOptions()): GamingHomeShelf<LibraryEntry>? =
    mostPlayedHomeShelf(
        rankMostPlayed(
            all.filter { ownershipExclusion(it, ListPlace.ACTIVITY, options) == null },
            LibraryEntry::title, LibraryEntry::lastPlayedEpochMs, { it.playCount.toLong() },
        ),
    )
