package dev.droidtop.shell.gamepad

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performClick
import dev.droidtop.library.settings.*
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalTestApi::class)
class PermissionReviewRenderTest {
    @get:Rule val rule = createComposeRule()

    @Test fun reviewShowsAllChoicesButDirectionNeverGrants() {
        val changes = AtomicInteger()
        val selected = AtomicReference<String>()
        val options = listOf(ChoiceOption("GRANTED", "Allowed"), ChoiceOption("ASK", "Ask first"), ChoiceOption("DENIED", "Blocked"))
        val item = ChoiceItem("fixture_sensitive", "Read sample account details",
            subtitle = "Access to this synthetic account is optional.", options = options, current = "ASK",
            permissionReview = PermissionReviewPresentation("Unavailable", "Plugin is turned off.", "Default for this declared access"),
            onSelect = { _, value -> changes.incrementAndGet(); selected.set(value) })
        val screen = CatalogScreen("permission_fixture", "Permissions", layout = CatalogLayout.PERMISSION_REVIEW,
            groups = { CatalogPage(header = PageHeader("Synthetic plugin", "Review declared access"),
                groups = listOf(CatalogGroup("sensitive", "Sensitive access", listOf(item)))).asGroups() })
        rule.setContent { CatalogNavigator(root = screen, onExit = {}, initialFocusId = item.id) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Read sample account details").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Sensitive access").assertIsDisplayed()
        rule.onNodeWithText("Effective: Unavailable").assertIsDisplayed()
        rule.onNodeWithText("Allowed").assertIsDisplayed()
        rule.onNodeWithText("Ask first").assertIsDisplayed()
        rule.onNodeWithText("Blocked").assertIsDisplayed()
        val out = File("build/reports/tests/plugin-permission-review/permissions-review.png")
        out.parentFile.mkdirs()
        out.outputStream().use { assertTrue(rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)) }
        rule.onRoot().performKeyInput { pressKey(Key.DirectionRight); pressKey(Key.DirectionLeft) }
        assertEquals(0, changes.get())
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Blocked").fetchSemanticsNodes().isNotEmpty() }
        // The chooser replaces the review; only selecting an option writes.
        assertEquals(0, changes.get())
        rule.onNodeWithText("Blocked").performClick()
        rule.runOnIdle {
            assertEquals(1, changes.get())
            assertEquals("DENIED", selected.get())
        }
    }
    @Test fun centralSettingsReviewTakesFullPaneAndBackRestoresSettings() {
        val review = CatalogScreen("permissions", "Permissions", layout = CatalogLayout.PERMISSION_REVIEW,
            groups = { listOf(CatalogGroup("central_content", "Central access review",
                listOf(ActionItem("fixture_review", "Synthetic access record")))) })
        val root = CatalogScreen("root_settings", "Settings", settingsHome = true,
            categoryOrder = listOf("Permissions", "Modes", "System"),
            groups = { listOf(
                CatalogGroup("settings_permissions", null, listOf(NestedScreenItem("open_permissions",
                    "Open permissions review", inline = review)), category = "Permissions"),
                CatalogGroup("settings_modes", null, listOf(ActionItem("mode", "Mode fixture")), category = "Modes"),
                CatalogGroup("settings_system", null, listOf(ActionItem("system", "System fixture")), category = "System"),
            ) })
        rule.setContent { CatalogNavigator(root = root, onExit = {}) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Open permissions review").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Open permissions review").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic access record").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Central access review").assertIsDisplayed()
        rule.onNodeWithText("Modes").assertDoesNotExist()
        rule.onRoot().performKeyInput { pressKey(Key.ButtonB) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Open permissions review").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Open permissions review").assertIsDisplayed()
    }

}
