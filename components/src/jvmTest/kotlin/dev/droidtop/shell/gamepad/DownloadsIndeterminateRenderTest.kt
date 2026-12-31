package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogLayout
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.JobIcon
import dev.droidtop.library.settings.JobLook
import dev.droidtop.library.settings.NestedScreenItem
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class DownloadsIndeterminateRenderTest {
    @Test fun selectedDownloadKeepsAccessibleBarWithoutTrailingPercent() {
        val item = NestedScreenItem(
            "selected", "Selected transfer", subtitle = "Downloading",
            progress = .5f, progressLook = JobLook.ACTIVE, progressValue = "50%",
            inline = CatalogScreen("details-selected", "Selected transfer", groups = { emptyList() }),
        )
        val scene = ImageComposeScene(800, 400, Density(1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(800, 400, padPresent = true)) {
                MaterialTheme(typography = DroidtopTypography) {
                    Surface(Modifier.fillMaxSize()) {
                        DownloadsJobCard(item, selected = true, onClick = {}, onInfo = {})
                    }
                }
            }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        try {
            repeat(60) { scene.render(System.nanoTime()).close(); Thread.sleep(15) }
            val nodes = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
            val text = nodes.flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
            val descriptions = nodes.flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            assertTrue(descriptions.any { "50 percent" in it }, descriptions.toString())
            assertFalse("50%" in text, text.toString())
        } finally { scene.close() }
    }

    @Test fun activeUnknownSizeUsesWorkingIndicatorNotPercent() {
        fun job(id: String, title: String, progress: Float, look: JobLook, label: String) =
            NestedScreenItem(
                id, title, subtitle = "Transferring", progress = progress, progressLook = look,
                progressIcon = JobIcon.DOWNLOAD, progressValue = label, progressParts = 4,
                inline = CatalogScreen("details-$id", title, groups = { emptyList() }),
            )
        val screen = CatalogScreen("downloads", "Downloads", layout = CatalogLayout.DOWNLOADS_DASHBOARD,
            showRowSummaries = true, groups = {
                listOf(CatalogGroup("plugin_jobs_current", "Active transfers", listOf(
                    job("unknown", "Unknown-length transfer", -1f, JobLook.CHECKING, "99%"),
                    job("known", "Known-length transfer", .5f, JobLook.ACTIVE, "50%"),
                    job("bad", "Invalid amount", 1.2f, JobLook.CHECKING, "120%"),
                    job("paused", "Paused unknown", -1f, JobLook.PAUSED, "99%"),
                )))
            })
        val host = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        val scene = ImageComposeScene(1280, 720, Density(1f, 1.1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(1280, 720, padPresent = true)) {
                MaterialTheme(typography = DroidtopTypography) {
                    Surface(Modifier.fillMaxSize()) { CatalogNavigator(root = screen, onExit = {}, host = host) }
                }
            }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun row(title: String): List<SemanticsNode> {
            val label = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == title } == true }
            val ancestor = generateSequence(label) { it.parent }.first { it.config.getOrNull(SemanticsActions.OnClick) != null }
            return flatten(ancestor)
        }
        fun descriptions(title: String) = row(title).flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        fun texts(title: String) = row(title).flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        try {
            repeat(80) { scene.render(System.nanoTime()).close(); Thread.sleep(15) }
            val unknown = descriptions("Unknown-length transfer")
            val known = descriptions("Known-length transfer")
            val invalid = descriptions("Invalid amount")
            val paused = descriptions("Paused unknown")
            println("Downloads card unknown=$unknown known=$known invalid=$invalid paused=$paused")
            assertTrue("Working" in unknown && "Downloading" in unknown, unknown.toString())
            assertTrue(unknown.none { "percent" in it })
            assertFalse(texts("Unknown-length transfer").any { "%" in it })
            assertTrue(known.any { "50 percent" in it }, known.toString())
            // The bar still exposes its progress to assistive technology,
            // without a second, right-aligned percentage on the card.
            assertFalse(texts("Known-length transfer").any { it == "50%" })
            assertTrue(invalid.none { "Working" in it || "percent" in it }, invalid.toString())
            assertTrue(paused.none { "Working" in it || "percent" in it }, paused.toString())
        } finally { scene.close() }
    }
}
