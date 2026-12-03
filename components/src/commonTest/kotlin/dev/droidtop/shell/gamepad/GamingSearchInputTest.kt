package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingSearchInputTest {
    @Test
    fun resultMovementReturnsToTheFieldAndBackUsesTheHost() {
        var current = -1
        val confirmed = mutableListOf<Int>()
        var backed = false
        fun press(action: GamepadAction, count: Int = 1) = handleGamingSearchPress(
            action, current, count,
            onMove = { current = it },
            onConfirm = { confirmed.add(it) },
            onBack = { backed = true },
        )

        assertFalse(press(GamepadAction.DOWN, count = 0))
        assertFalse(press(GamepadAction.RIGHT))
        assertTrue(press(GamepadAction.DOWN))
        assertTrue(press(GamepadAction.A))
        assertTrue(press(GamepadAction.UP))
        assertTrue(press(GamepadAction.A))
        assertEquals(listOf(0, -1), confirmed)
        assertTrue(press(GamepadAction.BACK))
        assertTrue(backed)
    }
}
