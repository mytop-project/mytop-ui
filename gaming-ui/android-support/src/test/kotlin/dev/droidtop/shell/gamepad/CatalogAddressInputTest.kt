package dev.droidtop.shell.gamepad

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.settings.AsyncActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.TextInputItem
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Exercise the inline field and the next asynchronous row, without making a network request. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalTestApi::class)
class CatalogAddressInputTest {
    @get:Rule val rule = createComposeRule()

    @Test fun visibleDoneCommitsBeforeFetch() {
        val fetched = showCatalog()
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithText("Fetch this catalog").performClick()
        assertFetched(fetched)
    }

    @Test fun physicalEnterCommitsBeforeFetch() {
        val fetched = showCatalog()
        rule.onNodeWithContentDescription("Catalog address").performKeyInput { pressKey(Key.Enter) }
        rule.onNodeWithText("Fetch this catalog").performClick()
        assertFetched(fetched)
    }

    @Test fun imeDoneCommitsBeforeFetch() {
        val fetched = showCatalog()
        rule.onNodeWithContentDescription("Catalog address").performImeAction()
        rule.onNodeWithText("Fetch this catalog").performClick()
        assertFetched(fetched)
    }

    private fun showCatalog(): AtomicReference<String?> {
        val address = AtomicReference("")
        val fetched = AtomicReference<String?>(null)
        val screen = CatalogScreen(id = "manual-catalog-fixture", title = "More catalogs", groups = {
            listOf(CatalogGroup(id = "add-catalog", title = "Add by address", items = listOf(
                TextInputItem(
                    id = "address", title = "Catalog address", value = address.get(),
                    onChange = { _, value -> address.set(value.trim()) },
                ),
                AsyncActionItem(id = "fetch", title = "Fetch this catalog", run = { _, _ ->
                    fetched.set(address.get())
                    ""
                }),
            )))
        })
        rule.setContent { CatalogNavigator(root = screen, onExit = {}) }
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Catalog address").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Type here").performClick()
        rule.onNodeWithContentDescription("Catalog address").performTextInput(ADDRESS)
        return fetched
    }

    private fun assertFetched(fetched: AtomicReference<String?>) {
        rule.waitUntil(timeoutMillis = 5_000) { fetched.get() != null }
        assertEquals(ADDRESS, fetched.get())
    }

    private companion object { const val ADDRESS = "https://example.org/catalog/index.json" }
}
