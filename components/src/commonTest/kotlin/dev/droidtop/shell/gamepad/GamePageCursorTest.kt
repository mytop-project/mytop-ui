package dev.droidtop.shell.gamepad.pc

import dev.droidtop.shell.gamepad.input.GamepadAction.DOWN
import dev.droidtop.shell.gamepad.input.GamepadAction.UP
import kotlin.test.Test
import kotlin.test.assertEquals

class GamePageCursorTest {
    @Test
    fun heldDirectionsStayWithinTheirZone() {
        assertEquals(GamePageCursor(PageZone.ACTIONS, 0), stepGamePageCursor(PageZone.ACTIONS, 0, 2, DOWN, true))
        assertEquals(GamePageCursor(PageZone.TABS, 0), stepGamePageCursor(PageZone.TABS, 0, 2, DOWN, true))
        assertEquals(GamePageCursor(PageZone.CONTENT, 1), stepGamePageCursor(PageZone.CONTENT, 0, 2, DOWN, true))
        assertEquals(GamePageCursor(PageZone.CONTENT, 0), stepGamePageCursor(PageZone.CONTENT, 0, 2, UP, true))
    }

    @Test
    fun freshDirectionsCrossZonesAndSkipEmptyContent() {
        assertEquals(GamePageCursor(PageZone.TABS, 0), stepGamePageCursor(PageZone.ACTIONS, 0, 2, DOWN, false))
        assertEquals(GamePageCursor(PageZone.CONTENT, 0), stepGamePageCursor(PageZone.TABS, 0, 2, DOWN, false))
        assertEquals(GamePageCursor(PageZone.TABS, 0), stepGamePageCursor(PageZone.CONTENT, 0, 2, UP, false))
        assertEquals(GamePageCursor(PageZone.ACTIONS, 0), stepGamePageCursor(PageZone.TABS, 0, 2, UP, false))
        assertEquals(GamePageCursor(PageZone.TABS, 0), stepGamePageCursor(PageZone.TABS, 0, 0, DOWN, false))
    }
}
