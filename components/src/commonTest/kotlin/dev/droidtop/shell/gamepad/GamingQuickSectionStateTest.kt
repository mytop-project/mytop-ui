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

    @Test
    fun requestedSectionOpensOnceWhenItBecomesAvailable() {
        val state = GamingQuickSectionState(QuickSection.SYSTEM)
        val initial = listOf(QuickSection.SYSTEM, QuickSection.DOWNLOADS)
        val loaded = initial + QuickSection.PLUGINS

        state.reconcile(initial, QuickSection.SYSTEM, QuickSection.PLUGINS)
        assertEquals(QuickSection.SYSTEM, state.selected)
        state.reconcile(loaded, QuickSection.SYSTEM, QuickSection.PLUGINS)
        assertEquals(QuickSection.PLUGINS, state.selected)

        state.select(QuickSection.DOWNLOADS)
        state.reconcile(loaded, QuickSection.SYSTEM, QuickSection.PLUGINS)
        assertEquals(QuickSection.DOWNLOADS, state.selected)
    }

    @Test
    fun manualNavigationCancelsAnUnavailableRequest() {
        val state = GamingQuickSectionState(QuickSection.SYSTEM)
        val initial = listOf(QuickSection.SYSTEM, QuickSection.DOWNLOADS)

        state.reconcile(initial, QuickSection.SYSTEM, QuickSection.PLUGINS)
        state.step(initial, 1)
        state.reconcile(initial + QuickSection.PLUGINS, QuickSection.SYSTEM, QuickSection.PLUGINS)
        assertEquals(QuickSection.DOWNLOADS, state.selected)
    }

    @Test
    fun aNewRequestForTheSameSectionCanReturnToIt() {
        val sections = listOf(QuickSection.SYSTEM, QuickSection.DOWNLOADS)
        val state = GamingQuickSectionState(QuickSection.SYSTEM)
        state.reconcile(sections, QuickSection.SYSTEM, QuickSection.DOWNLOADS, requestId = 1)
        state.select(QuickSection.SYSTEM)

        state.reconcile(sections, QuickSection.SYSTEM, QuickSection.DOWNLOADS, requestId = 1)
        assertEquals(QuickSection.SYSTEM, state.selected)
        state.reconcile(sections, QuickSection.SYSTEM, QuickSection.DOWNLOADS, requestId = 2)
        assertEquals(QuickSection.DOWNLOADS, state.selected)
    }
}
