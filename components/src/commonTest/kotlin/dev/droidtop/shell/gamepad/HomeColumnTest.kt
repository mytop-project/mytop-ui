package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.HomeColumn
import dev.droidtop.shell.gamepad.pc.homeMovesToStrip
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeColumnTest {
    @Test
    fun `Home's strip has its own place in the column, after the first shelf`() {
        assertEquals(0, HomeColumn.shelf(home = true, shelf = 0))
        assertEquals(1, HomeColumn.strip(shelfCount = 3))
        assertEquals(2, HomeColumn.shelf(home = true, shelf = 1))
        assertEquals(4, HomeColumn.destinations(home = true, shelfCount = 3))
    }

    @Test
    fun `an empty Home has the strip first, and Overview has no strip`() {
        assertEquals(0, HomeColumn.strip(shelfCount = 0))
        assertEquals(1, HomeColumn.destinations(home = true, shelfCount = 0))
        assertEquals(2, HomeColumn.shelf(home = false, shelf = 2))
        assertEquals(3, HomeColumn.destinations(home = false, shelfCount = 3))
    }

    @Test
    fun stripNavigationAndScrollPositionsUseTheSameBoundary() {
        val first = HomeColumn.shelf(home = true, shelf = 0)
        val second = HomeColumn.shelf(home = true, shelf = 1)
        val strip = HomeColumn.strip(shelfCount = 2)
        assertTrue(homeMovesToStrip(0, down = true))
        assertTrue(homeMovesToStrip(1, down = false))
        assertEquals(first + 1, strip)
        assertEquals(second - 1, strip)
    }
}
