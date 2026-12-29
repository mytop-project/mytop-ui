package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.shell.gamepad.pc.GamingGamePageFrame
import dev.droidtop.shell.gamepad.pc.GamingPageFact
import dev.droidtop.shell.gamepad.pc.GamingPageHero
import dev.droidtop.shell.gamepad.pc.GamingPrimaryAction
import dev.droidtop.shell.gamepad.pc.PageTab
import dev.droidtop.shell.gamepad.pc.StripFact
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The real shared game page frame, which the native Android PC page uses. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w640dp-h360dp-land")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalTestApi::class)
class ArtLedGamePageInputTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun artAndPrimaryRemainVisibleWithTallFactsAndBothInputsReachTheSameAction() {
        val ready = mutableStateOf(true)
        var launches = 0
        rule.setContent {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(640, 360, padPresent = true)) {
                GamingGamePageFrame<Unit>(
                    pageId = "fixture",
                    primaryAction = if (ready.value) GamingPrimaryAction("Play", "Ready to start", true)
                        else GamingPrimaryAction("Folder is missing", "Reconnect the game drive.", false),
                    primaryShortcutAvailable = false,
                    favourite = false,
                    // The four real fact roles: make the text long enough that the panel
                    // extends beyond the viewport, without adding fictional controls.
                    strip = listOf(
                        StripFact("Source", "Local game collection on the external drive"),
                        StripFact("Version", "0.9.5, version 0.9.6 is available for this game"),
                        StripFact("Size on disk", "15.4 GB"),
                        StripFact("Runs with", "Native game engine compatibility runtime",
                            "The selected game requires this engine and its configured runtime"),
                    ),
                    rowsByTab = mapOf(PageTab.OVERVIEW to listOf(
                        GamingPageFact<Unit>("Game description", tab = PageTab.OVERVIEW),
                    )),
                    doneLabel = "played",
                    optionsHint = "Game options",
                    hero = {
                        GamingPageHero(
                            title = "Synthetic Star Orchard",
                            heroCandidates = listOf("art"),
                            artLed = true,
                        ) { _, _, _, _, modifier, _, _ ->
                            Box(modifier) { Text("Artwork top marker") }
                        }
                    },
                    editMetadataRows = { emptyList() },
                    optionsRows = { emptyList() },
                    runWithRows = { emptyList() },
                    onPrimary = { launches++ },
                    onToggleFavorite = {},
                    onGameMenu = null,
                    onBack = {},
                    focusLabel = "Art-led test",
                    modifier = Modifier,
                    declareHints = {},
                    anchorFor = { Modifier },
                    transientMenu = { _, _, _, _ -> },
                    editField = { _, _, _, _ -> },
                    artLed = true,
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Artwork top marker").assertIsDisplayed()
        rule.onNodeWithText("Synthetic Star Orchard").assertIsDisplayed()
        rule.onNodeWithText("Play").assertIsDisplayed()

        rule.onRoot().performKeyInput { pressKey(Key.ButtonA) }
        rule.runOnIdle { assertEquals(1, launches) }
        rule.onNodeWithText("Play").performTouchInput { click() }
        rule.runOnIdle { assertEquals(2, launches) }

        // Return from the sticky tabs restores the hero and the actual selected action.
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        rule.onNodeWithText("Artwork top marker").assertIsDisplayed()
        rule.onNodeWithText("Play").assertIsDisplayed()

        rule.runOnIdle { ready.value = false }
        rule.onNodeWithText("Folder is missing").assertIsDisplayed()
        rule.onNodeWithText("Folder is missing").performTouchInput { click() }
        rule.onRoot().performKeyInput { pressKey(Key.ButtonA); pressKey(Key.ButtonX) }
        rule.runOnIdle { assertEquals(2, launches) }
    }
}
