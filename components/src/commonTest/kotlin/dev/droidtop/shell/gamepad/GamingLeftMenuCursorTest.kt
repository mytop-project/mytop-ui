package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GamingLeftMenuCursorTest {
    @Test
    fun insertingARunningRowKeepsTheSelectedDestination() {
        var leadingRows = 0
        val cursor = GamingLeftMenuCursor(3) { leadingRows }

        leadingRows = 1
        assertEquals(4, cursor.index)
        leadingRows = 0
        assertEquals(3, cursor.index)
    }

    @Test
    fun rowPressSelectsBeforeItDispatchesConfirm() {
        val cursor = GamingLeftMenuCursor(0)
        val events = mutableListOf<Pair<Int, GamepadAction>>()

        cursor.pressRow(2) { events += cursor.index to it }

        assertEquals(listOf(2 to GamepadAction.A), events)
    }

    @Test
    fun backClosesTheMenu() {
        val cursor = GamingLeftMenuCursor(0)
        var dismissals = 0

        assertTrue(
            cursor.handle(
                GamepadAction.BACK,
                repeat = false,
                rowCount = 1,
                hasResume = false,
                activate = { error("Back activated a row") },
                close = { dismissals++ },
                quickMenu = null,
                moveCue = { _, _ -> },
            ),
        )

        assertEquals(1, dismissals)
    }
}
