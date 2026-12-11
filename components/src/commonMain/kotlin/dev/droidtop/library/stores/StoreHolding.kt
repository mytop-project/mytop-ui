package dev.droidtop.library.stores

/**
 * How an account holds a store's game (docs/SPEC.md 7g, "Stores"): a fact on
 * the row ([dev.droidtop.library.PcInfo.holding]), the same meanings for every
 * store. Which lists show a row is the list's rule (`listExclusion`, 7j), not
 * a name of its own. The declaration order is the strength order: when a
 * store reports one game under more than one holding, its one row carries the
 * strongest ([strongest]).
 */
enum class StoreHolding(
    /** The one label every surface draws (the Ownership filter, a store page's rows). */
    val label: String,
) {
    /** In the account's library on that store, however it got there: bought, keyed, gifted, a claimed giveaway, a free game added or played. */
    OWNED("Owned"),

    /** Lent to this account by another account on the same store (a Steam family). */
    FAMILY("Shared with you"),

    /** A free-to-play catalogue row the account holds a licence for but never added. No store maps "free" or "claimed" to it. */
    FREE("Free to play (not in your library)"),

    /** Installed on the device but no longer held by the account (a licence ended, or signed out). */
    NOT_OWNED("No longer in your library"),

    /** On the account's wishlist at the store and not owned (mytop-project/tracker#134): never installed, shown only on its own shelf and under the Ownership facet. */
    WISHLIST("On your wishlist (not owned)"),
    ;

    companion object {
        /** The strongest of [holdings]: OWNED, then FAMILY, then FREE, then NOT_OWNED, then WISHLIST. */
        fun strongest(holdings: Collection<StoreHolding>): StoreHolding = holdings.minByOrNull { it.ordinal } ?: OWNED
    }
}
