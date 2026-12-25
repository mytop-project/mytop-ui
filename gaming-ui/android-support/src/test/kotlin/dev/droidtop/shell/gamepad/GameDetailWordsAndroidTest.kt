package dev.droidtop.shell.gamepad

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Android supplies the same input-neutral prompts through localized resources. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameDetailWordsAndroidTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `the rendered words describe saving without choosing an input device`() {
        rule.setContent {
            val words = gameDetailWords()
            androidx.compose.foundation.layout.Column {
                Text(words.savesOnExit)
                Text(words.runningUnknown)
            }
        }
        rule.onNodeWithText("Changes save when you leave the field.").assertExists()
        rule.onNodeWithText("Couldn't check whether this game is running.").assertExists()
    }
}
