package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Synthetic data only: the card rules, not any installed plugin. */
class PluginFeatureCardTest {
    @Test fun `status is words on the summary line and working adds a word the ring cannot say`() {
        assertEquals("Running", PluginFeatureCard.summaryLine("Running", null))
        assertEquals("Running · Working", PluginFeatureCard.summaryLine("Running", StatusMark.WORKING))
        assertEquals("Needs approval", PluginFeatureCard.summaryLine("Needs approval", StatusMark.ATTENTION))
    }

    @Test fun `a tile state is the value only while the plugin runs as it should`() {
        assertEquals("Idle", PluginFeatureCard.valueOf(null, "Idle", true))
        assertEquals("Idle", PluginFeatureCard.valueOf(StatusMark.WORKING, "Idle", true))
        assertNull(PluginFeatureCard.valueOf(StatusMark.ATTENTION, "On", true))
        assertNull(PluginFeatureCard.valueOf(StatusMark.ERROR, "On", true))
        assertNull(PluginFeatureCard.valueOf(null, "  ", true))
        assertNull(PluginFeatureCard.valueOf(null, "On", false))
        assertNull(PluginFeatureCard.valueOf(null, null, true))
    }

    @Test fun `chip is ok only when nothing needs the person`() {
        assertTrue(PluginFeatureCard.statusChips("Running", null).single().ok)
        assertFalse(PluginFeatureCard.statusChips("Stopped", StatusMark.ERROR).single().ok)
    }

    @Test fun `plate letter skips symbols and is absent for a nameless plugin`() {
        assertEquals("S", PluginFeatureCard.plateLetter("sync tool"))
        assertEquals("R", PluginFeatureCard.plateLetter("«RetroArch»"))
        assertNull(PluginFeatureCard.plateLetter("  "))
    }

    @Test fun `row keeps its id and always shows its summary and opens its panel`() {
        val panel = CatalogScreen("p", "Synthetic", groups = { emptyList() })
        val row = PluginFeatureCard.row("synthetic.one", "Synthetic", "Needs setup", StatusMark.ATTENTION, "On", null, panel, false)
        assertEquals("plugin_panel_synthetic.one", row.id)
        assertEquals("Needs setup", row.subtitle)
        assertTrue(row.summaryShown)
        assertEquals(StatusMark.ATTENTION, row.statusMark)
        assertEquals("S", row.iconLetter)
        assertTrue(row.resolve() === panel)
    }
}
