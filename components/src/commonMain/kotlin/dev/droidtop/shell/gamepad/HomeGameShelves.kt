package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.query.ListPlace
import dev.droidtop.shell.gamepad.query.OwnershipOptions
import dev.droidtop.shell.gamepad.query.addedEpochMs
import dev.droidtop.shell.gamepad.query.ownershipExclusion

/**
 * Home's game rows (docs/SPEC.md 7i, "Home"): "Recent games" (what was played, else what was added), then
 * "Most played". [others] (Retro games and apps that are games) join both with no ownership rule. Empty on a library
 * with neither. Pure.
 */
fun gamingHomeShelves(
    games: List<LibraryEntry>,
    others: List<LibraryEntry>,
    now: Long,
    options: OwnershipOptions = OwnershipOptions(),
    recentTitle: String = "Recent games",
    isRecentlyAdded: (LibraryEntry) -> Boolean = { true },
): List<GamingHomeShelf<LibraryEntry>> {
    val listed = games.filter { ownershipExclusion(it, ListPlace.LIST, options) == null } + others
    val active = games.filter { ownershipExclusion(it, ListPlace.ACTIVITY, options) == null } + others
    val recent = rankRecentGames(
        listed, active, now, LibraryEntry::title, LibraryEntry::lastPlayedEpochMs,
        addedAt = { entry -> entry.addedEpochMs().takeIf { it > 0L && isRecentlyAdded(entry) } },
    )
    return listOfNotNull(
        recentGamesShelf(recent, recentTitle),
        gamingMostPlayedShelf(games + others, options),
    )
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
