package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogIcon
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.NestedScreenItem

/*
 * The settings layout's pure rules (docs/SPEC.md "Settings layout"): which
 * entries the category column holds, and which short screens are drawn as
 * sections of the pane that links them. `CatalogNavigator` draws them; these
 * decide, so they can be tested without a screen.
 */

/**
 * One entry of the settings category column. A plain category shows the rows
 * of its groups ([groupIds]: one group, or every group that names the
 * category); a link category shows the screen [link] opens,
 * directly in the pane, one level less than opening it from a row.
 * [sectionAbove] is the column label drawn above the entry (the title of the
 * group its links came from, on the first of them only).
 */
data class SettingsCategory(
    val key: String,
    val label: String,
    val icon: CatalogIcon?,
    val sectionAbove: String?,
    val groupIds: List<String>,
    val link: NestedScreenItem?,
    /** A picture in place of [icon] (a store's mark, [dev.droidtop.library.settings.CatalogItem.iconFile]). */
    val iconFile: String? = null,
    /** A letter on a plate while [iconFile] is missing ([dev.droidtop.library.settings.CatalogItem.iconLetter]). */
    val iconLetter: String? = null,
)

/**
 * Fewer entries than this and a catalog has no category column: it is one
 * list. Two would split a short page (Plugins: its list and "Add") in half.
 */
internal const val MIN_SETTINGS_CATEGORIES = 3

/**
 * The category column for a screen's [groups]. A group made only of links to
 * other screens (Library: Scraper, Console systems, Emulators, ...) is a hub:
 * each link becomes a category of its own, under the group's title. Any other
 * group is one category whose rows are its own, named by its title, or by
 * [untitledLabel] for the untitled run at the top. Groups that name a `category`
 * are one entry together, never a hub. [order] lists the labels the column puts
 * first, in that order. A link the renderer
 * fulfils natively ([nativeIds]) is not a screen, so its group stays a plain
 * category.
 */
fun settingsCategories(
    groups: List<CatalogGroup>,
    untitledLabel: String,
    nativeIds: Set<String> = emptySet(),
    order: List<String> = emptyList(),
): List<SettingsCategory> = buildList<SettingsCategory> {
    for (group in groups) {
        if (group.items.isEmpty()) continue
        val named = group.category
        if (named != null) {
            val key = "category:$named"
            val at = indexOfFirst { it.key == key }
            if (at >= 0) {
                val existing = this[at]
                this[at] = existing.copy(
                    icon = existing.icon ?: group.icon ?: group.items.firstNotNullOfOrNull { it.icon },
                    groupIds = existing.groupIds + group.id,
                )
            } else {
                add(
                    SettingsCategory(
                        key = key,
                        label = named,
                        icon = group.icon ?: group.items.firstNotNullOfOrNull { it.icon },
                        sectionAbove = null,
                        groupIds = listOf(group.id),
                        link = null,
                    ),
                )
            }
            continue
        }
        val hub = group.items.all { it is NestedScreenItem && it.id !in nativeIds }
        if (hub) {
            group.items.forEachIndexed { index, item ->
                add(
                    SettingsCategory(
                        key = "link:${item.id}",
                        label = item.title,
                        icon = item.icon,
                        sectionAbove = if (index == 0) group.title else null,
                        groupIds = emptyList(),
                        link = item as NestedScreenItem,
                        iconFile = item.iconFile,
                        iconLetter = item.iconLetter,
                    ),
                )
            }
        } else {
            // Untitled groups are named after the screen: two of them are one entry, not the same label twice.
            val same = if (group.title == null) indexOfFirst { it.key.startsWith("group:") && it.label == untitledLabel } else -1
            if (same >= 0) {
                this[same] = this[same].copy(groupIds = this[same].groupIds + group.id)
                continue
            }
            add(
                SettingsCategory(
                    key = "group:${group.id}",
                    label = group.title ?: untitledLabel,
                    icon = group.icon ?: group.items.firstNotNullOfOrNull { it.icon },
                    sectionAbove = null,
                    groupIds = listOf(group.id),
                    link = null,
                ),
            )
        }
    }
}.let { built ->
    // A stable sort: a label the order does not name keeps its place after the ones it does.
    if (order.isEmpty()) built else built.sortedBy { category -> order.indexOf(category.label).takeIf { it >= 0 } ?: Int.MAX_VALUE }
}.let(::uniqueKeys)

/**
 * Every category's key unique, as the column's LazyColumn needs (mytop-project/tracker#837: two rows for one game, a linked
 * copy, gave two link entries the same key and killed droidtop when they were drawn). The first keeps its key; a later
 * one with the same key gets its place among them, so the keys stay stable as long as the rows do. Pure.
 */
internal fun uniqueKeys(categories: List<SettingsCategory>): List<SettingsCategory> {
    val seen = HashMap<String, Int>()
    return categories.map { category ->
        val n = (seen[category.key] ?: 0) + 1
        seen[category.key] = n
        if (n == 1) category else category.copy(key = "${category.key}#$n")
    }
}

/** The shared model's short-screen projection; kept here as a compatible shell API. */
suspend fun mergeShortScreens(
    groups: List<CatalogGroup>,
    load: suspend (CatalogScreen) -> List<CatalogGroup>,
): List<CatalogGroup> = dev.droidtop.library.settings.mergeShortScreens(groups, load)

/** The shared model's place-link filtering; kept here as a compatible shell API. */
fun withoutPlaceLinks(groups: List<CatalogGroup>, placeScreenIds: Set<String>): List<CatalogGroup> =
    dev.droidtop.library.settings.withoutPlaceLinks(groups, placeScreenIds)
