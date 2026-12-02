package dev.droidtop.shell.gamepad.query

/** Sort options and direction labels used across Gaming Mode libraries. */
enum class LibrarySortKey(val label: String, val naturalOrder: String, val flippedOrder: String) {
    NAME("Name", "A to Z", "Z to A"),
    RECENT("Last played", "Latest first", "Earliest first"),
    MOST_USED("Most played", "Most first", "Fewest first"),
    PLAYTIME("Playtime", "Longest first", "Shortest first"),
    ADDED("Recently added", "Newest first", "Oldest first"),
    YEAR("Release year", "Oldest first", "Newest first"),
    RATING("Rating", "Highest first", "Lowest first"),
    /** The person's own stars (mytop-project/tracker#722), apart from the scraped Rating. */
    MY_RATING("My rating", "Most stars first", "Fewest stars first"),
    SIZE("Size", "Largest first", "Smallest first"),
    ;

    /** The direction wording for the order the sort is in right now. */
    fun orderLabel(reversed: Boolean): String = if (reversed) flippedOrder else naturalOrder
}
