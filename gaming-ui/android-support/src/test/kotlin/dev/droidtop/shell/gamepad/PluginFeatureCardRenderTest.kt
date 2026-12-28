package dev.droidtop.shell.gamepad

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import java.io.File
import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.AsyncActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.PluginFeatureCard
import dev.droidtop.library.settings.StatusMark
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Quick Menu's Plugins list as compact feature cards, drawn by the real CatalogNavigator in a 360dp pane (the
 * landscape sheet's width) from SYNTHETIC plugins: names, states and the one action are fixtures shaped like a
 * running sync plugin's quick-menu facet, not an installed inventory and not a call to any plugin.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalTestApi::class)
class PluginFeatureCardRenderTest {
    @get:Rule val rule = createComposeRule()

    private val presses = AtomicInteger()

    private fun root(): CatalogScreen {
        val running = CatalogScreen("panel_a", "Synthetic sync", panel = true, groups = {
            listOf(
                CatalogGroup(
                    "a_tiles", null,
                    listOf(AsyncActionItem("a_action", "Look for changes now", run = { _, _ -> presses.incrementAndGet(); "Done" })),
                    chips = PluginFeatureCard.statusChips("Running", null),
                ),
            )
        })
        val waiting = CatalogScreen("panel_b", "Synthetic manager", panel = true, groups = { emptyList() })
        return CatalogScreen("plugin_panels", "Plugins", groups = {
            listOf(
                CatalogGroup(
                    "list", null,
                    listOf(
                        PluginFeatureCard.row("synthetic.sync", "Synthetic sync", "Running", null, "Idle", null, running, true),
                        PluginFeatureCard.row("synthetic.manager", "Synthetic manager", "Needs approval", StatusMark.ATTENTION, "On", null, waiting, false),
                    ),
                ),
            )
        })
    }

    private fun show() = rule.setContent {
        CompositionLocalProvider(LocalSheetNamesPage provides true, LocalNarrowPane provides true) {
            Box(Modifier.width(360.dp)) { CatalogNavigator(root = root(), onExit = {}) }
        }
    }

    private fun capture(name: String) {
        val out = File("build/reports/tests/plugin-qam/$name.png")
        out.parentFile.mkdirs()
        out.outputStream().use { assertTrue(rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test fun cardsReadNameStatusAndValueWithoutAGlyph() {
        show()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic sync").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Synthetic sync").assertIsDisplayed()
        rule.onNodeWithText("Running").assertIsDisplayed()
        rule.onNodeWithText("Idle").assertIsDisplayed()
        rule.onNodeWithText("Needs approval").assertIsDisplayed()
        // A status that needs the person never shows the stale tile state beside it.
        assertEquals(0, rule.onAllNodesWithText("On").fetchSemanticsNodes().size)
        capture("feature-list")
    }

    @Test fun padOpensPanelRunsItsActionAndBComesBack() = panelJourney(
        sentenceCase = false, expectedChip = "RUNNING", screenshot = "selected-feature",
    )

    @Test fun sentenceCaseThemeKeepsThePanelStatusVisible() = panelJourney(
        sentenceCase = true, expectedChip = "Running", screenshot = "selected-feature-sentence-case",
    )

    private fun panelJourney(sentenceCase: Boolean, expectedChip: String, screenshot: String) {
        val previousPalette = ComponentTheme.palette
        try {
            ComponentTheme.palette = PaletteColors(previousPalette.colors, previousPalette.highContrast, sentenceCase)
            show()
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic sync").fetchSemanticsNodes().isNotEmpty() }
            rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Look for changes now").fetchSemanticsNodes().isNotEmpty() }
            // StatusChip applies the active palette's label case; the list row's value does not.
            // Assert the exact displayed chip in both palettes, not just its presence in the tree.
            rule.onNodeWithText(expectedChip).assertIsDisplayed()
            capture(screenshot)
            rule.onNodeWithText("Look for changes now").performClick()
            rule.waitUntil(5_000) { presses.get() == 1 }
            rule.onRoot().performKeyInput { pressKey(Key.ButtonB) }
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic manager").fetchSemanticsNodes().isNotEmpty() }
            assertEquals(1, presses.get())
        } finally {
            ComponentTheme.palette = previousPalette
        }
    }

    @Test fun touchOpensTheSecondCard() {
        show()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic manager").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Synthetic manager").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic sync").fetchSemanticsNodes().isEmpty() }
    }
}
