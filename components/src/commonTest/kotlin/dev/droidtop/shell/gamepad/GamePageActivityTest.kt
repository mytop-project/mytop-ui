package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.gamingPlayHistoryFacts
import dev.droidtop.shell.gamepad.pc.gamingPlayTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GamePageActivityTest {
    @Test
    fun desktopHoursUseTheCommonDurationFormat() {
        assertEquals("1 h 30 min", gamingPlayTime(1.5))
        assertEquals("Under a minute", gamingPlayTime(0.001))
        assertNull(gamingPlayTime(0.0))
        assertNull(gamingPlayTime(Double.NaN))
    }

    @Test
    fun activityKeepsTheFactOrderAndOptionalDeviceBreakdown() {
        val rows = gamingPlayHistoryFacts(
            nowMillis = 172_800_000L,
            lastPlayedMillis = 1L,
            playTime = "1 h",
            playCount = 2,
            playTimeNote = "Desktop 1 h",
        )
        assertEquals(listOf("Last played", "Play time", "Times played"), rows.map { it.title })
        assertEquals("Desktop 1 h", rows[1].subtitle)
        assertTrue(gamingPlayHistoryFacts(0L, null, null, 0L).isEmpty())
    }
}
