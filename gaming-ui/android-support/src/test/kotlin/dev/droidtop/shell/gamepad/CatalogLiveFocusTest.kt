package dev.droidtop.shell.gamepad

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogItem
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.NestedScreenItem
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The actual catalog input routes must not dispatch another row after a live rebuild. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalTestApi::class)
class CatalogLiveFocusTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun insertionBeforeFocusedRowDoesNotChangeControllerAction() {
        val calls = AtomicInteger()
        val wrongCalls = AtomicInteger()
        val target = ActionItem(id = "target", title = "Target", run = { calls.incrementAndGet() })
        val wrong = ActionItem(id = "insert", title = "Inserted", run = { wrongCalls.incrementAndGet() })
        val rows = MutableStateFlow<List<CatalogItem>>(listOf(target))
        show(rows)
        waitFor("Target")
        rule.runOnIdle { rows.value = listOf(wrong, target) }
        waitFor("Inserted")
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        rule.runOnIdle {
            assertEquals(1, calls.get())
            assertEquals(0, wrongCalls.get())
        }
    }

    @Test
    fun replacementWithSameIdWithdrawsOldConfirmation() {
        val oldCalls = AtomicInteger()
        val newCalls = AtomicInteger()
        val original = ActionItem(id = "remove", title = "Old offer", confirmTitle = "Remove old?", run = { oldCalls.incrementAndGet() })
        val replacement = ActionItem(id = "remove", title = "New offer", confirmTitle = "Remove new?", run = { newCalls.incrementAndGet() })
        val rows = MutableStateFlow<List<CatalogItem>>(listOf(original))
        show(rows)
        waitFor("Old offer")
        rule.onNodeWithText("Old offer").performTouchInput { click() }
        waitFor("Remove old?")
        rule.runOnIdle { rows.value = listOf(replacement) }
        waitFor("New offer")
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Remove old?").fetchSemanticsNodes().isEmpty()
        }
        rule.runOnIdle {
            assertEquals(0, oldCalls.get())
            assertEquals(0, newCalls.get())
        }
        rule.onNodeWithText("New offer").performTouchInput { click() }
        waitFor("Remove new?")
    }

    @Test
    fun returningFromChildRestoresParentRowAfterInsertion() {
        val wrongCalls = AtomicInteger()
        val child = CatalogScreen(id = "child", title = "Child", groups = {
            listOf(CatalogGroup(id = "child-rows", title = null, items = listOf(ActionItem(id = "info", title = "Child content"))))
        })
        val target = NestedScreenItem(id = "target", title = "Open child", inline = child)
        val wrong = ActionItem(id = "wrong", title = "Inserted", run = { wrongCalls.incrementAndGet() })
        val rows = MutableStateFlow<List<CatalogItem>>(listOf(target))
        show(rows)
        waitFor("Open child")
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        waitFor("Child content")
        rule.runOnIdle { rows.value = listOf(wrong, target) }
        rule.onRoot().performKeyInput { pressKey(Key.ButtonB) }
        waitFor("Inserted")
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        waitFor("Child content")
        assertEquals(0, wrongCalls.get())
    }

    @Test
    fun sortCursorDoesNotChangeSelectedSemanticsBeforeConfirmation() {
        val chosen = AtomicInteger(-1)
        rule.setContent {
            GamingLibrarySortSheet(
                choices = listOf(GamingSortChoice("Title", "A-Z"), GamingSortChoice("Recent", "Newest")),
                current = 0,
                onChoose = { chosen.set(it) },
                onDismiss = {},
            )
        }
        waitFor("Title")
        rule.onNodeWithText("Title").assertIsSelected()
        rule.onNodeWithText("Recent").assertIsNotSelected()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.onNodeWithText("Title").assertIsSelected()
        rule.onNodeWithText("Recent").assertIsNotSelected()
        assertEquals(-1, chosen.get())
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        assertEquals(1, chosen.get())
    }

    private fun show(rows: MutableStateFlow<List<CatalogItem>>) {
        val screen = CatalogScreen(id = "live-fixture", title = "Live", live = rows, groups = {
            listOf(CatalogGroup(id = "rows", title = null, items = rows.value))
        })
        rule.setContent { CatalogNavigator(root = screen, onExit = {}) }
    }

    private fun waitFor(label: String) {
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
