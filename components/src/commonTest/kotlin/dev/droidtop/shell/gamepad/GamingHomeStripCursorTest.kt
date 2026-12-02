package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.GamingHomeStripCursor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingHomeStripCursorTest {
    @Test
    fun shoulderStepsKeepTheCardAtTheEndsAndResetItOnTabChange() {
        val cursor = GamingHomeStripCursor()
        cursor.card = 2
        assertFalse(cursor.stepTab(-1, 2))
        assertEquals(0, cursor.tab)
        assertEquals(2, cursor.card)

        assertTrue(cursor.stepTab(1, 2))
        assertEquals(1, cursor.tab)
        assertEquals(0, cursor.card)

        cursor.card = 1
        assertFalse(cursor.stepTab(1, 2))
        assertEquals(1, cursor.tab)
        assertEquals(1, cursor.card)
    }
}
