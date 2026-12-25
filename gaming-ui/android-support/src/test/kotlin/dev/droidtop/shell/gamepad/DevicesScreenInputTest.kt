package dev.droidtop.shell.gamepad

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.click
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shared screen, not a model-only fixture. The host is deliberately local
 * and records events: pairing keys, network and real devices are not involved.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-hdpi")
class DevicesScreenInputTest {
    @get:Rule val rule = createComposeRule()

    private class Recorder : DevicesHost {
        val actions = mutableListOf<DevicesAction>()
        override fun dispatch(source: DevicesState, action: DevicesAction) { actions += action }
        override fun disposeSession(sessionId: String) = Unit
    }

    private fun compare() = DevicesState.Pairing(
        "synthetic",
        PairStep.Compare(DevicePeer("peer", "Test device", DeviceKind.Handheld), "123456"),
    )

    @Test fun `the code comparison starts on refusal and one A declines`() {
        val host = Recorder()
        rule.setContent { DevicesScreen(compare(), host) }
        rule.waitForIdle()
        rule.onNodeWithText("Codes don’t match").assertIsFocused()
            .performKeyInput { pressKey(Key.DirectionCenter) }
        rule.runOnIdle { assertEquals(listOf(DevicesAction.Reject), host.actions) }
    }

    @Test fun `the deliberate accept and cancel remain distinct touch actions`() {
        val host = Recorder()
        rule.setContent { DevicesScreen(compare(), host) }
        rule.onNodeWithText("Codes match").performTouchInput { click() }
        rule.runOnIdle { assertEquals(listOf(DevicesAction.Accept), host.actions) }
        rule.onNodeWithText("Cancel").performTouchInput { click() }
        rule.runOnIdle { assertEquals(listOf(DevicesAction.Accept, DevicesAction.Cancel), host.actions) }
    }

    @Test fun `an empty devices screen offers pairing through the actual action row`() {
        val host = Recorder()
        rule.setContent { DevicesScreen(DevicesState.Paired(emptyList()), host) }
        rule.onNodeWithText("No paired devices").assertExists()
        rule.onNodeWithText("Pair a device").assertIsFocused().performTouchInput { click() }
        rule.runOnIdle { assertEquals(listOf(DevicesAction.Pair), host.actions) }
    }
}
