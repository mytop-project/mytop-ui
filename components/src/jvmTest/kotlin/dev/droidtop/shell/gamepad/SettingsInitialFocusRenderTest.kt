package dev.droidtop.shell.gamepad

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DesktopCatalogContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SettingsInitialFocusRenderTest {
    private fun render(width: Int, height: Int, focus: String, duplicate: Boolean = false): Pair<List<String>, Int> {
        var actions = 0
        val root = CatalogScreen("settings", "Settings", settingsHome = true,
            categoryOrder = listOf("Modes", "Permissions", "System"), groups = {
                listOf(
                    CatalogGroup("modes", null, listOf(ActionItem("mode", "Mode controls")), category = "Modes"),
                    CatalogGroup("permissions", null, listOf(ActionItem("review", "Review app and plugin access", run = { actions++ })), category = "Permissions"),
                    CatalogGroup("system", null, listOf(ActionItem(if (duplicate) "review" else "system", "System fixture", run = { actions++ })), category = "System"),
                )
            })
        val host = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        val scene = ImageComposeScene(width, height, Density(1f, 1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(width, height, padPresent = true)) {
                CatalogNavigator(root, onExit = {}, initialFocusId = focus, host = host)
            }
        }
        try {
            repeat(80) { scene.render(System.nanoTime()).close(); Thread.sleep(15) }
            fun flatten(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
            val texts = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }.flatMap {
                it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text }
            }
            println("Initial focus $focus ${width}x$height duplicate=$duplicate texts=$texts actions=$actions")
            return texts to actions
        } finally { scene.close() }
    }

    @Test fun initialFocusOpensActualTargetCategoryOnWideAndPortraitWithoutActivating() {
        for ((width, height) in listOf(1280 to 720, 400 to 800)) {
            val (texts, actions) = render(width, height, "review")
            assertTrue(texts.contains("Review app and plugin access"), texts.toString())
            assertTrue(!texts.contains("Mode controls"), texts.toString())
            assertEquals(0, actions)
        }
    }

    @Test fun unknownOrAmbiguousInitialFocusDoesNotSelectAnotherCategoryOrActivate() {
        for ((focus, duplicate) in listOf("missing" to false, "review" to true)) {
            val (texts, actions) = render(1280, 720, focus, duplicate)
            assertTrue(texts.contains("Mode controls"), texts.toString())
            assertTrue(!texts.contains("Review app and plugin access"), texts.toString())
            assertEquals(0, actions)
        }
    }
}
