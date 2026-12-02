package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.pc.GamingHomeStripCursor
import dev.droidtop.shell.gamepad.pc.HomeTabKind
import dev.droidtop.shell.gamepad.pc.homeActivityTabs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingHomeStripCursorTest {
    @Test
    fun downloadsStayVisibleAfterTheLastJobFinishesWhileSelected() {
        val updatesOnly = listOf(HomeTabKind.WHATS_NEW)
        val withDownloads = updatesOnly + HomeTabKind.DOWNLOADS
        assertEquals(updatesOnly, homeActivityTabs(friendsAvailable = false, hasDownloads = false))
        assertEquals(withDownloads, homeActivityTabs(friendsAvailable = false, hasDownloads = true))
        assertEquals(withDownloads, homeActivityTabs(false, false, keep = HomeTabKind.DOWNLOADS))
    }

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

    @Test
    fun refreshedCardsKeepTheSelectedIdUntilItDisappears() {
        val cursor = GamingHomeStripCursor()
        cursor.reconcileCards(listOf("first", "selected", "last"))
        cursor.stepCard(1, 3)
        cursor.reconcileCards(listOf("new", "first", "selected", "last"))
        assertEquals(2, cursor.card)
        cursor.reconcileCards(listOf("new", "last"))
        assertEquals(1, cursor.card)
        cursor.stepTab(1, 2)
        cursor.reconcileCards(listOf("last", "different"))
        assertEquals(0, cursor.card)
    }
}
