package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.ShellMenuState
import dev.droidtop.shell.gamepad.input.ShellMenus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShellMenuStateTest {
    @Test
    fun switchingMenusClosesThePreviousOneAndClearsItsQuickSection() {
        val state = ShellMenuState()
        state.openQuick(QuickSection.DOWNLOADS)
        assertEquals(QuickSection.DOWNLOADS, state.quickStart)
        state.leftOpen = true
        assertTrue(state.leftOpen)
        assertFalse(state.quickOpen)
        assertNull(state.quickStart)

        state.quickOpen = false
        assertTrue(state.leftOpen)
        state.quickOpen = true
        assertFalse(state.leftOpen)
        assertTrue(state.quickOpen)
        assertNull(state.quickStart)
    }

    @Test
    fun quickShortcutHonorsAvailabilityAndDismissalClearsItsSection() {
        val state = ShellMenuState()
        val shortcuts = ShellMenus(openLeft = { state.leftOpen = true }, openQuick = { state.quickOpen = true })
        assertTrue(shortcuts.handle(GamepadAction.START))
        assertFalse(shortcuts.handle(GamepadAction.R2, quickAvailable = false))
        assertTrue(state.leftOpen)

        state.openQuick(QuickSection.DOWNLOADS)
        assertTrue(shortcuts.handle(GamepadAction.R2))
        assertEquals(QuickSection.DOWNLOADS, state.quickStart)
        state.quickOpen = false
        assertFalse(state.quickOpen)
        assertNull(state.quickStart)
    }
}
