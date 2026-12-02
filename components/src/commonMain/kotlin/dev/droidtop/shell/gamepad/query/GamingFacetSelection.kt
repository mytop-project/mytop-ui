package dev.droidtop.shell.gamepad.query

/** Unselected facets let every entry through. A selected facet accepts any matching value. */
inline fun Set<String>.matchesGamingFacet(values: () -> Iterable<String>): Boolean =
    isEmpty() || values().any { it in this }
