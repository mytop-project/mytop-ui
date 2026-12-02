package dev.droidtop.shell.gamepad

import kotlin.test.assertEquals
import kotlin.test.Test

/** When the focus holder places the focus, and how often it tries (mytop-project/tracker#820). */
class PadFocusRulesTest {
    @Test
    fun `a screen gets its first frames to place its own focus, then the holder tries every few frames`() {
        val tries = (1..30).filter { PadFocusRules.tryOn(it) }
        assertEquals(listOf(6, 12, 18, 24, 30), tries)
    }
}
