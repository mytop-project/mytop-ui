package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.ActionItem
import java.io.File
import org.jetbrains.skia.EncodedImageFormat
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.NestedScreenItem
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.host.GamingQuickPanels
import dev.droidtop.shell.gamepad.host.GamingSettingNote
import dev.droidtop.shell.gamepad.host.GamingSettings
import dev.droidtop.shell.gamepad.host.GamingSettingsPage
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.LocalGamingPadAction
import dev.droidtop.shell.gamepad.input.PadKeyMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class QuickCatalogRenderTest {
    @Test fun nestedQuickPanelBackAndLegacySection() {
        val detail = CatalogScreen("detail", "Details", groups = {
            listOf(CatalogGroup("detail", null, listOf(ActionItem("version", "Version", value = "1.0.0"))))
        })
        val root = CatalogScreen("plugin-root", "Fixture plugins", subtitle = "Fixture scope", groups = {
            listOf(CatalogGroup("plugins", null, listOf(NestedScreenItem("plugin-detail", "Fixture plugin", inline = detail))))
        })
        val panels = object : GamingQuickPanels {
            override val sections = listOf(QuickSection.PLUGINS, QuickSection.PROFILE)
            override fun catalogPanel(section: QuickSection) = root.takeIf { section == QuickSection.PLUGINS }
            override fun panel(section: QuickSection) = object : GamingSettings {
                override suspend fun root() = GamingSettingsPage("Legacy panel", listOf(GamingSettingNote("legacy", "Legacy content")))
            }
        }
        val host = GamingHost(
            library = object : GamingLibrary {
                override val games = MutableStateFlow<List<LibraryEntry>?>(emptyList())
                override suspend fun rescan() = Answer.Ok()
                override suspend fun setFavorite(id: String, favorite: Boolean) = Answer.Ok()
                override suspend fun rename(id: String, name: String?) = Answer.Ok()
                override suspend fun forget(id: String) = Answer.Ok()
            },
            launcher = object : GamingLauncher {
                override val running = MutableStateFlow(emptySet<String>())
                override suspend fun playState(id: String) = GamingPlayState(GamingPlayAction.PLAY, false)
                override suspend fun launch(id: String) = Answer.Unavailable("Fixture")
                override suspend fun quit(id: String) = Answer.Unavailable("Fixture")
            },
            quickPanels = panels,
        )
        val renderer = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        var dismisses = 0
        val oldCluster = StatusClusterRoom.size
        StatusClusterRoom.size = DpSize(180.dp, 84.dp)
        val scene = ImageComposeScene(960, 540, Density(1f, 1.1f)) {
            CompositionLocalProvider(
                LocalShellWindow provides ShellWindow(960, 540, padPresent = true),
                LocalGamingHost provides host,
                LocalCatalogRendererHost provides renderer,
                // Desktop event injection cannot synthesize Android's system Back key. Exercise
                // the actual host translation seam for the distinct BACK action via F9.
                LocalGamingPadAction provides { event ->
                    if (event.key == Key.F9) GamepadAction.BACK else PadKeyMap.actionFor(event.key)
                },
            ) {
                MaterialTheme(typography = DroidtopTypography) {
                    Surface(Modifier.fillMaxSize()) {
                        GamingShellQuickMenu(onDismiss = { dismisses++ }, openMainMenu = {}, openGame = {}, openSection = {})
                    }
                }
            }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        fun render() { repeat(58) { scene.render(System.nanoTime()).close(); Thread.sleep(15) } }
        fun key(key: Key) {
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            render()
        }
        fun textNode(label: String) = nodes().first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text.equals(label, ignoreCase = true) } == true
        }
        fun capture(name: String) {
            val dir = System.getenv("MYTOP_QAM_EVIDENCE_DIR") ?: return
            scene.render(System.nanoTime()).use { frame ->
                frame.encodeToData(EncodedImageFormat.PNG)?.use { png -> File(dir, "$name.png").writeBytes(png.bytes) }
            }
        }
        fun click(label: String) {
            val row = textNode(label)
            val action = generateSequence(row) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(action != null && action(), label)
            render()
        }
        try {
            render()
            key(Key.PageDown) // System -> Plugins
            assertTrue("Fixture plugin" in texts(), texts().toString())
            assertTrue("Legacy content" !in texts())
            capture("catalog-list")
            val rowTop = textNode("Fixture plugin").boundsInRoot.top
            val headingBottom = textNode("Plugins").boundsInRoot.bottom
            val duplicateTitle = "Fixture plugins" in texts()
            key(Key.Enter)
            capture("catalog-detail")
            val versionHeight = textNode("Version").boundsInRoot.height
            println("Compact QAM: row gap=${rowTop-headingBottom}, version height=$versionHeight, duplicate title=$duplicateTitle")
            assertTrue(rowTop - headingBottom < 60f, "Catalog rows start below needless page chrome")
            assertTrue(versionHeight <= 28f, "A short Version label must not wrap")
            assertTrue(!duplicateTitle, "The QAM heading already names the catalog root")

            assertTrue("Details" in texts(), texts().toString())
            key(Key.Escape)
            assertEquals(0, dismisses)
            assertTrue("Fixture plugin" in texts(), texts().toString())
            key(Key.PageDown)
            assertTrue("Legacy content" in texts(), texts().toString())
            key(Key.PageUp)
            assertTrue("Fixture plugin" in texts(), texts().toString())
            click("Fixture plugin")
            assertTrue("Details" in texts())
            click("Back")
            assertTrue("Fixture plugin" in texts())
            assertEquals(0, dismisses)
            key(Key.Enter)
            assertTrue("Details" in texts())
            key(Key.F9)
            assertTrue("Fixture plugin" in texts(), texts().toString())
            assertEquals(0, dismisses)
            key(Key.Escape)
            assertEquals(1, dismisses)
        } finally { scene.close(); StatusClusterRoom.size = oldCluster }
    }
}
