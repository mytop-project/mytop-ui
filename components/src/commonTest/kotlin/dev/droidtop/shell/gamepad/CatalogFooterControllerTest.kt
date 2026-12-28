package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogFooterControllerTest {
    @Test fun onlyCurrentBoundActionCanDispatchOutsideModal() {
        val footer = CatalogFooterController()
        val first = Any()
        val second = Any()
        var firstCalls = 0
        var secondCalls = 0
        var allowed = true
        footer.publish(first, listOf(HintBinding(GamepadAction.A, "Select")), false) { firstCalls++; true }
        val binding = listOf(HintBinding(GamepadAction.A, "Select") { allowed })
        footer.publish(second, binding, false) { secondCalls++; true }
        footer.release(first)
        assertFalse(footer.dispatch(GamepadAction.B))
        assertTrue(footer.dispatch(GamepadAction.A))
        allowed = false
        assertFalse(footer.dispatch(GamepadAction.A))
        allowed = true
        footer.publish(second, binding, true) { secondCalls++; true }
        assertFalse(footer.dispatch(GamepadAction.A))
        footer.publish(second, binding, false) { secondCalls++; true }
        assertTrue(footer.dispatch(GamepadAction.A))
        footer.release(second)
        assertFalse(footer.dispatch(GamepadAction.A))
        assertEquals(0, firstCalls)
        assertEquals(2, secondCalls)
    }
}
