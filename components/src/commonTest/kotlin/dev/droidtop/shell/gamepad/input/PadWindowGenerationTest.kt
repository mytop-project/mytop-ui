package dev.droidtop.shell.gamepad.input

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PadWindowGenerationTest {
    @Test
    fun anOldReleaseAndRepeatDoNotBelongToTheNewFocusSession() {
        val edges = PadEdges(PadCadence.CHROME)
        assertTrue(edges.down(7, GamepadAction.DOWN, 0, 0L, 0L) { true })

        edges.updateWindowGeneration(1)
        assertFalse(edges.up(7))
        assertFalse(edges.down(7, GamepadAction.DOWN, 1, 0L, 600L) { true })
        assertTrue(edges.down(7, GamepadAction.DOWN, 0, 650L, 650L) { !it.repeat })

        edges.updateWindowGeneration(1)
        assertTrue(edges.up(7))
    }
}
