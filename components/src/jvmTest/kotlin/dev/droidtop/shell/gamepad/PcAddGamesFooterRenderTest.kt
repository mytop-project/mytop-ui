package dev.droidtop.shell.gamepad

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.PcInfo
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.LocalGamingPadAction
import dev.droidtop.shell.gamepad.input.PadKeyMap
import dev.droidtop.shell.gamepad.input.PadModality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class PcAddGamesFooterRenderTest {
    @Test fun rootTouchSelectUsesOnlyTheSameHostActionAsKeyboard() {
        val game = LibraryEntry("fixture-game", "Synthetic PC game", LibraryEntryKind.WINE_PROFILE,
            pcInfo = PcInfo(installed = true), lastPlayedEpochMs = System.currentTimeMillis())
        val host = GamingHost(
            library = object : GamingLibrary {
                override val games = MutableStateFlow<List<LibraryEntry>?>(listOf(game))
                override suspend fun rescan() = Answer.Ok()
                override suspend fun setFavorite(id: String, favorite: Boolean) = Answer.Ok()
                override suspend fun rename(id: String, name: String?) = Answer.Ok()
                override suspend fun forget(id: String) = Answer.Ok()
            },
            launcher = object : GamingLauncher {
                override val running = MutableStateFlow(emptySet<String>())
                override suspend fun playState(id: String) = GamingPlayState(GamingPlayAction.PLAY, true)
                override suspend fun launch(id: String) = Answer.Unavailable("Fixture")
                override suspend fun quit(id: String) = Answer.Unavailable("Fixture")
            },
            sections = listOf(GamingSection.HOME, GamingSection.PC_GAMES),
        )
        var calls = 0
        val available = mutableStateOf(true)
        val previousPalette = ComponentTheme.palette
        val previousFocus = PadModality.showsFocus
        val previousKeyboard = PadModality.keyboardActive
        val scene = ImageComposeScene(960, 540, Density(1f, 1.1f)) {
            CompositionLocalProvider(LocalGamingPadAction provides { event ->
                // Pythia's host maps F6 to the same logical SELECT action.
                if (event.key == Key.F6) GamepadAction.SELECT else PadKeyMap.actionFor(event.key)
            }) {
                GamingModeShell(
                    host, ShellWindow(960, 540, padPresent = true),
                    sectionAtStart = GamingSection.PC_GAMES,
                    onManageLibrary = if (available.value) { { calls++ } } else null,
                )
            }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun matching(label: String) = nodes().filter { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text.equals(label, ignoreCase = true) } == true }
        fun render() { repeat(60) { scene.render(System.nanoTime()).close(); Thread.sleep(15) } }
        fun key(key: Key) {
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            render()
        }
        fun clickAction(label: String) = matching(label).firstNotNullOfOrNull { row ->
            generateSequence(row) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
        }
        fun click(label: String) {
            assertTrue(clickAction(label)?.invoke() == true, label)
            render()
        }
        try {
            render()
            assertTrue(matching("Add games").isNotEmpty())
            val staleAdd = requireNotNull(clickAction("Add games"))
            click("Add games")
            val afterTouch = calls
            key(Key.F6)
            val afterKeyboard = calls
            key(Key.F10) // Quick Menu overlays the PC root.
            assertTrue(matching("Power and mode").isNotEmpty())
            // A semantic click on the covered footer deliberately tests the action guard;
            // a physical pointer would be intercepted by the visible overlay.
            runCatching { staleAdd() }
            render()
            val afterCoveredTouch = calls
            key(Key.Escape)
            key(Key.PageDown) // Overview -> All games, actual library grid
            assertTrue(matching("Synthetic PC game").isNotEmpty())
            key(Key.Enter) // Open the focused game
            assertTrue(matching("Synthetic PC game").isNotEmpty())
            val nestedHintHidden = matching("Add games").isEmpty()
            runCatching { staleAdd() }
            render()
            val afterNestedTouch = calls
            key(Key.Escape)
            available.value = false
            render()
            val unavailableHintHidden = matching("Add games").isEmpty()
            runCatching { staleAdd() }
            render()
            val afterUnavailableTouch = calls
            println("PC footer touch=$afterTouch keyboard=$afterKeyboard covered=$afterCoveredTouch nestedHidden=$nestedHintHidden absentHidden=$unavailableHintHidden")
            assertEquals(1, afterTouch)
            assertEquals(2, afterKeyboard)
            assertEquals(2, afterCoveredTouch)
            assertTrue(nestedHintHidden)
            assertEquals(2, afterNestedTouch)
            assertTrue(unavailableHintHidden)
            assertEquals(2, afterUnavailableTouch)
        } finally {
            scene.close()
            ComponentTheme.palette = previousPalette
            if (previousKeyboard) PadModality.keyboardDriving() else PadModality.controllerDriving()
            if (!previousFocus) PadModality.touched()
        }
    }
}
