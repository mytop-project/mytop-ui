package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogFocusTest {
    private fun focus(ids: List<String>, id: String?, index: Int) =
        catalogFocusIndex(ids, id, index) { ids[it] != "heading" }

    @Test fun liveInsertionAndMovementKeepTheSameItem() {
        assertEquals(3, focus(listOf("heading", "bar", "new", "game"), "game", 2))
        assertEquals(2, focus(listOf("heading", "bar", "game", "new"), "game", 3))
    }

    @Test fun disappearingOfferReturnsToSafeFirstActionNotNeighbour() {
        assertEquals(1, focus(listOf("heading", "bar", "another-update"), "gone", 2))
        assertEquals(0, focus(emptyList(), "gone", 2))
    }

    @Test fun firstOpenAndRestoredLegacyIndexSkipHeading() {
        assertEquals(1, focus(listOf("heading", "bar", "row"), null, 0))
        assertEquals(2, focus(listOf("heading", "bar", "row"), null, 2))
    }
}
