package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.Test

/**
 * Who L1/R1 belong to (docs/SPEC.md 7j, "Gaming controls"): the page's tab
 * strip when it has claimed them; otherwise they do not switch destinations.
 */
class ShoulderRouteTest {

    @Test
    fun `a page with no strip leaves shoulders unhandled`() {
        assertEquals(ShoulderRoute.NONE, shoulderRoute(stripOwned = false, detailOpen = false))
    }

    @Test
    fun `a page that owns a strip takes the shoulders`() {
        assertEquals(ShoulderRoute.STRIP, shoulderRoute(stripOwned = true, detailOpen = false))
    }

    @Test
    fun `a game's detail takes the shoulders from both`() {
        assertEquals(ShoulderRoute.NONE, shoulderRoute(stripOwned = false, detailOpen = true))
        assertEquals(ShoulderRoute.NONE, shoulderRoute(stripOwned = true, detailOpen = true))
    }

    @Test
    fun `shell forwards shoulders only to the current strip outside details`() {
        val steps = mutableListOf<Int>()
        val registry = ShoulderStripRegistry()
        assertFalse(registry.handle(GamepadAction.L, detailOpen = false))
        registry.claim(ShoulderStrip { steps.add(it) })
        assertFalse(registry.handle(GamepadAction.R, detailOpen = true))
        assertFalse(registry.handle(GamepadAction.A, detailOpen = false))
        assertTrue(registry.handle(GamepadAction.L, detailOpen = false))
        assertTrue(registry.handle(GamepadAction.R, detailOpen = false))
        assertEquals(listOf(-1, 1), steps)
    }

    @Test
    fun `a page that is leaving cannot release the strip of the page that arrived`() {
        val registry = ShoulderStripRegistry()
        val leaving = ShoulderStrip { }
        val arriving = ShoulderStrip { }
        registry.claim(leaving)
        registry.claim(arriving)
        registry.release(leaving)
        assertSame(arriving, registry.current)
        registry.release(arriving)
        assertNull(registry.current)
    }
}
