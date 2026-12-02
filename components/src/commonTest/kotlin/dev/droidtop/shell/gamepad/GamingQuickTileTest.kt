package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals

class GamingQuickTileTest {
    @Test
    fun tileColumnsFollowPaneWidth() {
        assertEquals(1, gamingQuickTileColumns(299))
        assertEquals(2, gamingQuickTileColumns(300))
        assertEquals(2, gamingQuickTileColumns(480))
        assertEquals(2, gamingQuickTileColumns(619))
        assertEquals(3, gamingQuickTileColumns(620))
        assertEquals(3, gamingQuickTileColumns(760))
    }
}
