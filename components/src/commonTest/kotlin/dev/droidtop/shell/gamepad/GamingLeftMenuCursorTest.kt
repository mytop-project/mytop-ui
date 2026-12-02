package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GamingLeftMenuCursorTest {
    @Test
    fun `a row index says what the row is`() {
        assertTrue(leftMenuRowAt(0, running = true) is LeftMenuRow.Resume)
        assertEquals(0, (leftMenuRowAt(1, running = true) as LeftMenuRow.Destination).index)
        assertEquals(0, (leftMenuRowAt(0, running = false) as LeftMenuRow.Destination).index)
        assertEquals(3, (leftMenuRowAt(4, running = true) as LeftMenuRow.Destination).index)
    }

    @Test
    fun controllerActivatesRunningGameAndDestinationsThroughTheSameMenu() {
        val cursor = GamingLeftMenuCursor(0) { 1 }
        val calls = mutableListOf<String>()
        fun press(action: GamepadAction, running: Boolean = true) = cursor.handleMainMenu(
            action = action,
            repeat = false,
            destinations = listOf("Home", "Library"),
            running = running,
            allowResumeShortcut = true,
            onRunningGame = { calls += "Running" },
            onDestination = { calls += it },
            close = { calls += "Close" },
            quickMenu = null,
            closeOnActivation = true,
        )

        press(GamepadAction.X, running = false)
        assertEquals(emptyList(), calls)
        press(GamepadAction.X)
        press(GamepadAction.DOWN)
        press(GamepadAction.A)
        assertEquals(listOf("Running", "Close", "Home", "Close"), calls)
    }

    @Test
    fun aRunningRowThatDisappearsDoesNotRetakeSelection() {
        var leadingRows = 1
        val cursor = GamingLeftMenuCursor(0) { leadingRows }

        leadingRows = 0
        assertEquals(0, cursor.index)
        cursor.settleMissingLeadingRow()
        leadingRows = 1
        assertEquals(1, cursor.index)
    }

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
