package dev.droidtop.shell.gamepad.query

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** The Android filter sheet's real modal and row callbacks, with a synthetic local library. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-hdpi")
class LibraryFilterSheetInputTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `touch facet then system Back restores its cursor and pad A reopens it`() {
        val scope = LibraryQueryScope("synthetic", listOf(LibraryFacet.GENRE), listOf(LibrarySortKey.NAME))
        val games = listOf(
            LibraryEntry(id = "one", title = "One", kind = LibraryEntryKind.WINE_PROFILE, genre = "Puzzle"),
            LibraryEntry(id = "two", title = "Two", kind = LibraryEntryKind.WINE_PROFILE, genre = "Adventure"),
        )
        val query = mutableStateOf(LibraryQuery())
        var dismissed = 0
        var searched = 0
        rule.setContent {
            LibraryFilterSheet(
                scope, games, query.value, emptyList(),
                onQueryChange = { query.value = it },
                onSaveView = {},
                onForgetView = {},
                onSearch = { searched++ },
                onDismiss = { dismissed++ },
            )
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Genre").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Genre").performTouchInput { click() }
        rule.onNodeWithText("Puzzle").assertExists()
        // Exercise the actual Android Dialog back callback, not a model or
        // the pad handler (which already knew how to go back a level).
        @Suppress("DEPRECATION")
        fun systemBack() = rule.runOnIdle { checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed() }
        systemBack()
        rule.onNodeWithText("Search").assertExists()
        rule.runOnIdle { assertEquals(0, dismissed) }
        rule.onNodeWithText("Genre").performKeyInput { pressKey(Key.ButtonA) }
        rule.onNodeWithText("Puzzle").assertExists()
        rule.runOnIdle { assertEquals(0, searched) }
        // Controller B follows that same path. Only the next Back closes the sheet.
        rule.onNodeWithText("Puzzle").performKeyInput { pressKey(Key.ButtonB) }
        rule.onNodeWithText("Search").assertExists()
        rule.runOnIdle { assertEquals(0, dismissed) }
        systemBack()
        rule.runOnIdle { assertEquals(1, dismissed) }
    }
}
