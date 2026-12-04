package dev.droidtop.shell.gamepad.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class EsDeClockFormatTest {
    @Test
    fun replacesTokensWithoutChangingLiteralText() {
        val values = mapOf('H' to "08", 'M' to "05", 'A' to "Monday")
        assertEquals(
            "Monday at 08:05, it's 100% (%Q)",
            formatEsDeClock("%A at %H:%M, it's 100%% (%Q)", values::get),
        )
    }

    @Test
    fun escapedPercentDoesNotStartAnotherToken() {
        assertEquals("%H %", formatEsDeClock("%%H %") { "08" })
    }
}
