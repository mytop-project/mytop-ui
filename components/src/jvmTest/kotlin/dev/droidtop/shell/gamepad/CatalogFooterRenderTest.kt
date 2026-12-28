package dev.droidtop.shell.gamepad

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.TextBlockItem
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.input.PadModality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class CatalogFooterRenderTest {
    @Test fun inertSettingsAndActualFooterDispatch() {
        var actions = 0
        val screen = CatalogScreen("settings", "Settings", groups = {
            listOf(CatalogGroup("fixture", null, listOf(
                TextBlockItem("read-only", "No permission controls available"),
                ActionItem("inspect", "Inspect", run = { actions++ }),
            )))
        })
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
            sections = listOf(GamingSection.HOME, GamingSection.SETTINGS),
            settingsCatalog = screen,
        )
        val renderer = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        val oldPalette = ComponentTheme.palette
        val oldFocus = PadModality.showsFocus
        val oldKeyboard = PadModality.keyboardActive
        val scene = ImageComposeScene(960, 540, Density(1f, 1.1f)) {
            CompositionLocalProvider(LocalCatalogRendererHost provides renderer) {
                GamingModeShell(host, ShellWindow(960, 540, padPresent = true), sectionAtStart = GamingSection.SETTINGS)
            }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        fun has(label: String) = texts().any { it.equals(label, ignoreCase = true) }
        fun render() { repeat(55) { scene.render(System.nanoTime()).close(); Thread.sleep(15) } }
        fun key(key: Key) {
            val handled = scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            render()
            assertTrue(handled, "Key $key was not dispatched")

        }
        fun click(label: String) {
            val row = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text.equals(label, ignoreCase = true) } == true }
            val action = generateSequence(row) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(action != null && action(), label)
            render()
        }
        try {
            render()
            assertTrue(has("No permission controls available"), texts().toString())
            key(Key.DirectionDown) // Search settings -> read-only note
            val falseHint = has("Change") || has("Select") || has("Search")
            key(Key.DirectionDown) // read-only note -> Inspect
            val actionHint = if (has("Select")) "Select" else "Change"
            click(actionHint)
            val tapCount = actions
            key(Key.Enter)
            val afterKeyboard = actions
            click("Back")
            val homeReached = !has("No permission controls available")
            println("Catalog footer: inertA=$falseHint actionHint=$actionHint taps=$tapCount afterKeyboard=$afterKeyboard home=$homeReached")
            assertTrue(!falseHint, "A must not be advertised for an inert row")
            assertEquals("Select", actionHint)
            assertEquals(1, tapCount, "Touch footer reaching the same catalog action")
            assertEquals(2, afterKeyboard, "Controller action dispatches once")
            assertTrue(homeReached, "Touch Back exits the root catalog")
        } finally {
            scene.close()
            ComponentTheme.palette = oldPalette
            if (oldKeyboard) PadModality.keyboardDriving() else PadModality.controllerDriving()
            if (!oldFocus) PadModality.touched()
        }
    }
}
