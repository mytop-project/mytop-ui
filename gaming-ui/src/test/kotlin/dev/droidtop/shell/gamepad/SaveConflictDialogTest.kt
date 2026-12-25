package dev.droidtop.shell.gamepad

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.stores.SaveChoice
import dev.droidtop.library.stores.SaveConflict
import dev.droidtop.library.stores.SaveConflictPrompts
import dev.droidtop.library.stores.SaveSide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real Gaming dialog, synthetic conflicts only: the next question must not inherit a destructive selection. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land")
@OptIn(ExperimentalTestApi::class)
class SaveConflictDialogTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun nextQueuedQuestionStartsOnDecideLater() {
        val conflict = SaveConflict(SaveSide(1000, 2, 40), SaveSide(2000, 3, 50))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        rule.setContent { SaveConflictHost() }
        try {
            rule.waitForIdle()
            // UNDISPATCHED enters each resolver immediately so both questions exist before answering the first.
            val first = scope.async(start = CoroutineStart.UNDISPATCHED) {
                SaveConflictPrompts.resolve("First synthetic game", conflict)
            }
            rule.waitUntil(timeoutMillis = 5_000) {
                rule.onAllNodesWithText("First synthetic game").fetchSemanticsNodes().isNotEmpty()
            }
            val second = scope.async(start = CoroutineStart.UNDISPATCHED) {
                SaveConflictPrompts.resolve("Second synthetic game", conflict)
            }

            rule.onNodeWithText("Keep this device's saves").performTouchInput { click() }
            assertEquals(SaveChoice.LOCAL, runBlocking { withTimeout(5_000) { first.await() } })
            rule.waitUntil(timeoutMillis = 5_000) {
                rule.onAllNodesWithText("Second synthetic game").fetchSemanticsNodes().isNotEmpty()
            }
            // The next prompt must resolve as Decide later on the very first controller confirm.
            rule.onNodeWithText("Second synthetic game").performKeyInput { pressKey(Key.ButtonA) }
            assertNull(runBlocking { withTimeout(5_000) { second.await() } })
        } finally {
            scope.cancel()
        }
    }
}
