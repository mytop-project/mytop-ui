package dev.droidtop.library.settings

/**
 * [groups] with every link to a [CatalogScreen.merged] screen replaced by that
 * screen's own groups, appended after the group that linked it as sections of
 * their own (the first headed by the screen's title when it has none). [load]
 * builds a screen's groups (`CatalogScreen.groups` with the caller's context).
 * Only one level: a merged screen's own links stay links.
 */
suspend fun mergeShortScreens(
    groups: List<CatalogGroup>,
    load: suspend (CatalogScreen) -> List<CatalogGroup>,
): List<CatalogGroup> {
    fun mergedScreen(item: Any): CatalogScreen? = (item as? NestedScreenItem)?.resolve()?.takeIf { it.merged }
    if (groups.none { group -> group.items.any { mergedScreen(it) != null } }) return groups
    val out = mutableListOf<CatalogGroup>()
    for (group in groups) {
        val (merged, kept) = group.items.partition { mergedScreen(it) != null }
        if (kept.isNotEmpty()) out += group.copy(items = kept)
        for (item in merged) {
            val screen = mergedScreen(item) ?: continue
            load(screen).forEachIndexed { index, section ->
                out += section.copy(
                    id = "${screen.id}/${section.id}",
                    title = section.title ?: if (index == 0) screen.title else null,
                    // A merged screen is a section of the page that linked it, so it is in that page's category,
                    // never one of its own: "Standard mode" (one row) was a whole, icon-less category in the
                    // column beside the Modes it belongs to (mytop-project/tracker#676).
                    category = section.category ?: group.category,
                    icon = section.icon ?: group.icon,
                )
            }
        }
    }
    return out
}

/**
 * [groups] without the links that open a screen the left menu already lists as a place
 * ([placeScreenIds], the registry ids of [GamingSection.placeScreenId]), and without a group that
 * held nothing else: in a mode with a left menu a place has one way in, the menu, not a second
 * row in Settings (docs/SPEC.md "Settings layout", mytop-project/tracker#273).
 */
fun withoutPlaceLinks(groups: List<CatalogGroup>, placeScreenIds: Set<String>): List<CatalogGroup> {
    if (placeScreenIds.isEmpty()) return groups
    fun isPlaceLink(item: Any) = item is NestedScreenItem &&
        (item.registryId in placeScreenIds || item.inline?.id in placeScreenIds)
    return groups.mapNotNull { group ->
        val kept = group.items.filterNot { isPlaceLink(it) }
        when {
            kept.size == group.items.size -> group
            kept.isEmpty() -> null
            else -> group.copy(items = kept)
        }
    }
}
