package dev.droidtop.shell.gamepad

/**
 * One place the left menu can take the user: a section, Home included, which is a section of its own since
 * 2026-10-23 (mytop-project/tracker#611; it was PC Games in another view).
 */
data class LeftMenuEntry(val section: GamingSection, val label: String) {
    val key: String get() = section.name

    /** Whether this row is where the user is: Updates also while its Get new games page is up. */
    fun isAt(current: GamingSection): Boolean = section == current.menuSection
}

/** The left menu's rows for the sections this UI mode allows (Kiosk and Kid hide Settings), Home first. */
fun leftMenuEntries(sections: List<GamingSection>): List<LeftMenuEntry> =
    sections.map { LeftMenuEntry(it, it.displayName()) }

/**
 * The row the cursor starts on: where the user is now (focus memory). A
 * destination the mode hides falls to the top rather than to nothing.
 * [rowsAbove] is how many rows sit above the destinations (the Resume row).
 */
fun leftMenuStartIndex(entries: List<LeftMenuEntry>, current: GamingSection, rowsAbove: Int = 0): Int =
    rowsAbove + entries.indexOfFirst { it.isAt(current) }.coerceAtLeast(0)

/** What a destination row shows beside its name: a dot when something needs the person, a ring while jobs run. */
sealed interface Attention {
    data object Dot : Attention

    /** How far the running jobs have got together, 0 to 1; negative while none of them knows. */
    data class Ring(val fraction: Float) : Attention
}

/**
 * What each destination has waiting (DroidDeck's rail badge, ui/FrontEndRail.kt at 9310d19; mytop-project/tracker#643: "a
 * filling ring while active, a dot when something needs the person"): Downloads a dot while a job has failed or waits
 * for the person's pick ([needYou]), else a ring filling as its running jobs ([running], each one's fraction or
 * negative when it does not know) get on together. Social's unread dot is on the Quick Menu's rail, where Social is.
 * Read while the menu is open, never polled. Pure.
 */
fun leftMenuAttention(running: List<Float>, needYou: Int): Map<GamingSection, Attention> = buildMap {
    when {
        needYou > 0 -> put(GamingSection.DOWNLOADS, Attention.Dot)
        running.isNotEmpty() -> {
            val known = running.filter { it >= 0f }
            put(GamingSection.DOWNLOADS, Attention.Ring(if (known.isEmpty()) -1f else known.average().toFloat()))
        }
    }
}

/** A section's name, on the left menu and wherever it is named. */
fun GamingSection.displayName(): String = when (this) {
    GamingSection.HOME -> "Home"
    GamingSection.GAMES -> "Retro Games"
    GamingSection.PC_GAMES -> "PC Games"
    GamingSection.APPS -> "Apps"
    GamingSection.SETTINGS -> "Settings"
    GamingSection.STORES -> "Game sources"
    GamingSection.SOCIAL -> "Social"
    GamingSection.DOWNLOADS -> "Downloads and Updates"
    GamingSection.UPDATES -> "Updates"
    GamingSection.PLUGINS -> "Plugins"
    GamingSection.NEW_GAMES -> "Get new games"
}

/** The picture beside a section's name, where the host has no icon set of its own. */
val GamingSection.quickGlyph: QuickGlyph
    get() = when (this) {
        GamingSection.HOME -> QuickGlyph.HOME
        GamingSection.GAMES, GamingSection.PC_GAMES -> QuickGlyph.GAMEPAD
        GamingSection.APPS -> QuickGlyph.APPS
        GamingSection.SETTINGS -> QuickGlyph.SETTINGS
        GamingSection.SOCIAL -> QuickGlyph.PROFILE
        GamingSection.STORES, GamingSection.DOWNLOADS, GamingSection.NEW_GAMES -> QuickGlyph.DOWNLOAD
        GamingSection.UPDATES -> QuickGlyph.UPDATE
        GamingSection.PLUGINS -> QuickGlyph.PLUGIN
    }
