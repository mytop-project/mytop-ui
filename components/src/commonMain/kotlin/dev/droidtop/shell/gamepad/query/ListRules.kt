package dev.droidtop.shell.gamepad.query

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.stores.StoreHolding

/**
 * The two global List options that decide which held store rows an ordinary
 * list shows (docs/SPEC.md 7j): games another account shares (on by
 * default) and free-to-play games the account never added (off). They are
 * not part of a saved view: a view that wants free games selects Ownership.
 */
data class OwnershipOptions(val showShared: Boolean = true, val showFree: Boolean = false)

/** Which kind of list asks which games it shows. */
enum class ListPlace {
    /** An ordinary list: All games, a saved view, a shelf of the library, search. */
    LIST,

    /** Installed, Continue playing, Recently played: what is on the device or was played, whoever holds it. */
    ACTIVITY,
}

/** Why a list keeps an entry out. */
enum class Exclusion { HIDDEN, SHARED, FREE, WISHLIST }

/**
 * THE rule for which games a list shows (docs/SPEC.md 7j, "Hidden is one
 * rule", extended by mytop-project/tracker#397): every list, count, shelf and the
 * launcher's search reads it. Highest first:
 * 1. Hidden is out unless [includeHidden].
 * 2. With [asksOwnership] (the Ownership facet is selected), the list shows exactly those holdings
 *    (the facet filters; the options below step aside).
 * 3. [ListPlace.ACTIVITY] ignores ownership.
 * 4. Otherwise OWNED and NOT_OWNED are in, FAMILY unless [OwnershipOptions.showShared]
 *    is off, FREE only with [OwnershipOptions.showFree].
 * 5. A FREE row is in the library while installed or ever played ([freeInLibrary]):
 *    derived, never stored. To keep a tried free game out, the person hides it.
 * 6. A WISHLIST row (a game on a store's wishlist, not owned) is out of every ordinary list; the Wishlist
 *    shelf of PC Games and the Ownership facet show it.
 * [options] null means the list has no ownership rule (a console list).
 */
fun ownershipExclusion(
    entry: LibraryEntry,
    place: ListPlace,
    options: OwnershipOptions?,
    includeHidden: Boolean = false,
    asksOwnership: Boolean = false,
): Exclusion? {
    if (entry.hidden && !includeHidden) return Exclusion.HIDDEN
    if (options == null || place == ListPlace.ACTIVITY || asksOwnership) return null
    return when (entry.holding()) {
        null, StoreHolding.OWNED, StoreHolding.NOT_OWNED -> null
        StoreHolding.FAMILY -> if (options.showShared) null else Exclusion.SHARED
        StoreHolding.FREE -> if (options.showFree || entry.freeInLibrary()) null else Exclusion.FREE
        // Not owned: only the Wishlist shelf and the Ownership facet show it (mytop-project/tracker#134).
        StoreHolding.WISHLIST -> Exclusion.WISHLIST
    }
}

/** A store row's holding, or null for anything no store holds (a folder game, a Wine shortcut, a ROM, an app). */
fun LibraryEntry.holding(): StoreHolding? = pcInfo?.takeIf { isStoreKey(it.storeId) }?.holding

/** A store's key is "<store>:<id>"; a path, a folder game and another computer's game are not a store's. */
private fun isStoreKey(key: String?): Boolean {
    if (key == null || key.startsWith("/")) return false
    val prefix = key.substringBefore(':', "")
    return prefix.isNotEmpty() && prefix != "folder" && prefix != "computer"
}

/** Rule 5: a free game counts as the person's once installed or played. */
fun LibraryEntry.freeInLibrary(): Boolean = isInstalled || playCount > 0 || lastPlayedEpochMs != null

/**
 * When a game joined the library, as the person would date it: an app's install time when the package
 * manager knows it, else the library's first sighting, 0 when neither is known. The one definition: the Added sort,
 * PC Games' Recently added and Home's games row, and Home's What's new additions all read it, so they order alike.
 * First-seen alone stamps everything the first scan found with the same moment, so it cannot order a library that
 * existed before droidtop; an install time can. Pure.
 */
fun LibraryEntry.addedEpochMs(): Long =
    appFacts?.firstInstalledEpochMs?.takeIf { it > 0L } ?: firstSeenEpochMs

/**
 * Whether this copy is on the device: a store row says so; a folder the
 * walk still finds is installed by definition, and one it no longer finds
 * ([LibraryEntry.missing]) is not, whatever its store row says (a store's
 * game whose files went showed MISSING in Not played yet, mytop-project/tracker#756).
 * The Installed shelf and the Installed view read this one answer (docs/SPEC.md 7i).
 */
val LibraryEntry.isInstalled: Boolean
    get() = !missing && (pcInfo?.installed ?: true)
