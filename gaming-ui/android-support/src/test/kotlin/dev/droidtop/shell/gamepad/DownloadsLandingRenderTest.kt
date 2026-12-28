package dev.droidtop.shell.gamepad

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogLayout
import dev.droidtop.library.settings.CatalogPage
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DownloadsHeader
import dev.droidtop.library.settings.DownloadPhase
import dev.droidtop.library.settings.DownloadSummaryCount
import dev.droidtop.library.settings.JobLook
import dev.droidtop.library.settings.NestedScreenItem
import dev.droidtop.library.settings.PageHeader
import dev.droidtop.library.settings.StatusMark
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class DownloadsLandingRenderTest {
    @get:Rule val rule = createComposeRule()

    private fun job(id: String, title: String, subtitle: String, finished: Boolean = false) =
        NestedScreenItem(id = id, title = title, subtitle = subtitle,
            progressLook = if (finished) JobLook.DONE else JobLook.FAILED,
            statusMark = if (finished) null else StatusMark.ATTENTION,
            inline = CatalogScreen(id = "detail_$id", title = title, groups = {
                listOf(CatalogGroup("details", null, listOf(ActionItem("details_$id", "Details for $title"))))
            }))

    @Test
    fun attentionAndRecentAreTogetherAndControllerOpensExactJob() {
        val items = listOf(job("a", "Synthetic transfer A", "Network unavailable"),
            job("b", "Synthetic transfer B", "Source needs a new link"),
            job("c", "Synthetic transfer C", "Destination unavailable"))
        val screen = CatalogScreen(id = "downloads_fixture", title = "Downloads",
            layout = CatalogLayout.DOWNLOADS_DASHBOARD, showRowSummaries = true, groups = {
                CatalogPage(header = PageHeader("Downloads", "No active transfers",
                    downloads = DownloadsHeader(null, counts = listOf(
                        DownloadSummaryCount(DownloadPhase.ACTIVE, "In progress", 0),
                        DownloadSummaryCount(DownloadPhase.WAITING, "Waiting", 0),
                        DownloadSummaryCount(DownloadPhase.PAUSED, "Paused", 0),
                        DownloadSummaryCount(DownloadPhase.NEEDS_ATTENTION, "Attention", 3),
                    ))),
                    groups = listOf(
                        CatalogGroup("plugin_jobs_attention", "Needs attention (3)", items, category = "downloads"),
                        CatalogGroup("plugin_jobs_recent", "Recently completed",
                            listOf(job("d", "Synthetic finished transfer", "Completed", true))),
                        CatalogGroup("plugin_jobs_history_link", null, listOf(ActionItem("history", "History"))),
                        CatalogGroup("navigation", "Manage", listOf(ActionItem("content", "Get content"))),
                    )).asGroups()
            })
        rule.setContent { CatalogNavigator(root = screen, onExit = {}, initialFocusId = "a") }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Synthetic transfer A").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Needs attention (3)").assertIsDisplayed()
        rule.onNodeWithText("Synthetic transfer A").assertIsDisplayed()
        rule.onNodeWithText("Synthetic transfer B").assertIsDisplayed()
        rule.onNodeWithText("downloads").assertDoesNotExist()
        screenshot("downloads-attention")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Synthetic finished transfer"))
        rule.onNodeWithText("Synthetic finished transfer").assertIsDisplayed()
        screenshot("downloads-recent")
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Synthetic transfer A"))
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Details for Synthetic transfer A").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Details for Synthetic transfer A").assertIsDisplayed()
    }

    private fun screenshot(name: String) {
        val out = File("build/reports/tests/downloads-dashboard/$name.png")
        out.parentFile.mkdirs()
        out.outputStream().use { assertTrue(rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test fun unknownAndInvalidAmountsNeverDrawProgress() {
        listOf(null, -1f, 1.1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { assertNull(downloadsKnownProgress(it)) }
        assertTrue(downloadsKnownProgress(0.5f) == 0.5f)
        assertTrue(isDownloadsJobGroup("plugin_jobs_attention"))
        assertFalse(isDownloadsJobGroup("plugin_jobs_history_link"))
    }
}
