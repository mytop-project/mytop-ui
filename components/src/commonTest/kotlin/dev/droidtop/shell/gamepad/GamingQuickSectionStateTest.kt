package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GamingQuickSectionStateTest {
    @Test
    fun steppingWrapsAndClearsThePreview() {
        val sections = listOf(QuickSection.SYSTEM, QuickSection.DOWNLOADS, QuickSection.PLUGINS)
        val state = GamingQuickSectionState(QuickSection.SYSTEM)
        state.preview(QuickSection.DOWNLOADS)

        assertTrue(state.step(sections, -1))
        assertEquals(QuickSection.PLUGINS, state.selected)
        assertNull(state.preview)
    }

    @Test
    fun removedSectionFallsBackToAnAvailableSection() {
        val state = GamingQuickSectionState(QuickSection.PLUGINS)
        state.preview(QuickSection.SYSTEM)

        state.reconcile(listOf(QuickSection.DOWNLOADS), preferred = QuickSection.SYSTEM)

        assertEquals(QuickSection.DOWNLOADS, state.selected)
        assertNull(state.preview)
    }
}
