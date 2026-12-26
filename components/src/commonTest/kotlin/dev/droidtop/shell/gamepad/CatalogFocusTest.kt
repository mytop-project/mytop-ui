package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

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

    @Test fun parentAnchorSurvivesChildAndRemovalBeforeIt() {
        val parentAnchor = "focused"
        val childAnchor = "child"
        assertEquals(1, focus(listOf("heading", "child"), childAnchor, 0))
        assertEquals(1, focus(listOf("bar", "focused", "after"), parentAnchor, 2))
    }

    @Test fun staleConfirmationCannotRunReplacementOrRemovedAction() {
        data class Action(val id: String, val title: String, val progress: Int = 0)
        val original = Action("remove", "Remove this offer?")
        val progress = original.copy(progress = 50)
        val replacement = original.copy(title = "Remove another offer?")
        val pending = CatalogConfirmation("parent", original) { it.id to it.title }
        assertSame(original, pending.resolve("parent", listOf(Action("insert", "Other"), original)))
        assertSame(progress, pending.resolve("parent", listOf(progress)))
        assertNull(pending.resolve("parent", listOf(replacement)))
        assertNull(pending.resolve("parent", emptyList()))
        assertNull(pending.resolve("child", listOf(original)))
        assertNull(pending.resolve("parent", listOf(original, progress)))
    }
}
