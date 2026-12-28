package dev.droidtop.shell.gamepad.host

import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.shell.gamepad.QuickSection

/**
 * The Quick Menu sections that read and change the machine (API.md "Quick Menu sections"): sound, display,
 * performance, connections, notifications, profile. Each is the portable pages of rows Settings and Downloads use
 * ([GamingSettings]), so a host answers with its own calls and the shell draws them the same everywhere.
 */
interface GamingQuickPanels {
    /** The sections the host fills, besides Apps and System; the rail shows them in the shared order. */
    val sections: List<QuickSection>

    /** The rows [section] shows; null while the host has nothing for it. */
    fun panel(section: QuickSection): GamingSettings?

    /** An optional nested catalog, preferred over [panel]. The host supplies stable roots and authoritative actions. */
    fun catalogPanel(section: QuickSection): CatalogScreen? = null
}

/**
 * The Quick Menu's rail for a host: Apps and System, then [panels]' sections, in the shared order. Downloads and
 * Plugins stay the left menu's places unless the host asks for them too. Pure.
 */
fun gamingQuickSections(panels: GamingQuickPanels?): List<QuickSection> {
    val wanted = setOf(QuickSection.APPS, QuickSection.SYSTEM) + panels?.sections.orEmpty()
    return QuickSection.entries.filter { it in wanted }
}
