package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.droidtop.shell.gamepad.input.GamepadKeyMap

@Composable
private fun rememberAndroidFocusRecoverySignal(): Int {
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumes++ }
    return resumes
}

@Composable
fun PadFocusHolder(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GamingPadFocusHolder(modifier, rememberAndroidFocusRecoverySignal(), content)
}

@Composable
fun AndroidGamingMode(content: @Composable () -> Unit) {
    GamingMode(
        theme = { body -> GamingTheme(content = body) },
        window = {
            GamingModeWindow(
                geometry = currentShellWindow(),
                focusRecoverySignal = rememberAndroidFocusRecoverySignal(),
                hintLabels = GamepadKeyMap::activeLabelFor,
                keyAction = { GamepadKeyMap.actionFor(it.key.nativeKeyCode, it.isShiftPressed) },
            )
        },
        content = content,
    )
}
