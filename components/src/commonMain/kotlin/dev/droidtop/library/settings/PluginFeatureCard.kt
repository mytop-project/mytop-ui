package dev.droidtop.library.settings

/**
 * The compact feature card of one installed plugin in the Quick Menu's Plugins list, as pure data (no Android, no
 * plugin call), so the same card is built by `PluginPanels.quickMenuScreen` and by the render tests.
 *
 * A card is the ordinary catalog row, not a second component: the plugin's icon (a letter plate while it has none),
 * its name, one status glyph, and ONE summary line under the name that always shows (`summaryShown`), so the state
 * is read in words and never only from a glyph's colour or shape. The value column holds the plugin's last known
 * tile state, and only while the plugin runs as it should: a stopped plugin's cached "On" would mislead.
 *
 * Nothing here invents a capability: the words are the host's own status ([StatusMark] and the status word the
 * caller got from `PluginStatus`), the value is a tile state already in memory.
 */
object PluginFeatureCard {
    /** Whether [mark] says the person has something to do or the plugin cannot run (not merely "a job is running"). */
    fun needsPerson(mark: StatusMark?): Boolean = mark != null && mark != StatusMark.WORKING

    /** The card's one summary line: the status word, and "Working" while a job of the plugin runs (the glyph is a ring with no words). */
    fun summaryLine(statusWord: String, mark: StatusMark?): String =
        if (mark == StatusMark.WORKING) "$statusWord · Working" else statusWord

    /** The value column: the last tile state, but never beside a status that needs the person (it would be stale). */
    fun valueOf(mark: StatusMark?, lastTileState: String?, tileStateUsable: Boolean): String? =
        lastTileState?.takeIf { it.isNotBlank() && tileStateUsable && !needsPerson(mark) }

    /** The plate letter drawn while the plugin has no icon file, so every card carries one leading mark. */
    fun plateLetter(name: String): String? = name.firstOrNull { it.isLetterOrDigit() }?.uppercase()

    /** The status chip on the panel's detail group: a fact, never a stop; "ok" when nothing needs the person. */
    fun statusChips(statusWord: String, mark: StatusMark?): List<CatalogChip> =
        listOf(CatalogChip(summaryLine(statusWord, mark), ok = !needsPerson(mark)))

    /** The Plugins list row for one plugin; A or a tap opens [panel]. */
    fun row(
        pluginId: String,
        name: String,
        statusWord: String,
        mark: StatusMark?,
        lastTileState: String?,
        iconFile: String?,
        panel: CatalogScreen,
        tileStateUsable: Boolean,
    ): NestedScreenItem = NestedScreenItem(
        id = rowId(pluginId),
        title = name,
        subtitle = summaryLine(statusWord, mark),
        inline = panel,
        valueLabel = { valueOf(mark, lastTileState, tileStateUsable) },
        iconFile = iconFile,
        iconLetter = plateLetter(name),
        statusMark = mark,
        summaryShown = true,
    )

    /** Kept equal to the id the list always used, so a remembered cursor and the tests still find the row. */
    fun rowId(pluginId: String): String = "plugin_panel_$pluginId"
}
