package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalWindowInfo
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.LocalGamingPadAction
import dev.droidtop.shell.gamepad.input.LocalPadWindowGeneration
import dev.droidtop.shell.gamepad.input.PadWindowGeneration

/** Owns the shell-wide focus ring and restores a controller focus target when a screen loses it. */
@Composable
fun GamingShellRoot(
    window: ShellWindow,
    focusRecoverySignal: Int,
    recoveryEnabled: Boolean = true,
    hintLabels: ((GamepadAction) -> String)? = LocalGamingHintLabels.current,
    content: @Composable () -> Unit,
) {
    val windowInfo = LocalWindowInfo.current
    val generation = remember { PadWindowGeneration() }
    LaunchedEffect(windowInfo) {
        snapshotFlow { windowInfo.isWindowFocused }.collect { focused ->
            if (!focused) generation.value++
        }
    }
    CompositionLocalProvider(
        LocalShellWindow provides window,
        LocalGamingHintLabels provides hintLabels,
        LocalPadWindowGeneration provides generation,
    ) {
        FocusGlideHost(Modifier.fillMaxSize()) {
            GamingPadFocusHolder(Modifier.fillMaxSize(), focusRecoverySignal, content, recoveryEnabled)
        }
    }
}

/** Platform window and controller state needed by the shared Gaming Mode root. */
data class GamingModeWindow(
    val geometry: ShellWindow,
    val focusRecoverySignal: Int = 0,
    val recoveryEnabled: Boolean = true,
    val hintLabels: ((GamepadAction) -> String)? = null,
    val keyAction: ((KeyEvent) -> GamepadAction?)? = null,
)

/** Hosts Gaming Mode inside the platform's theme and window adapters. */
@Composable
fun GamingMode(
    theme: @Composable (@Composable () -> Unit) -> Unit,
    window: @Composable () -> GamingModeWindow,
    content: @Composable () -> Unit,
) {
    theme {
        val state = window()
        CompositionLocalProvider(LocalGamingPadAction provides (state.keyAction ?: LocalGamingPadAction.current)) {
            GamingShellRoot(
                state.geometry,
                state.focusRecoverySignal,
                state.recoveryEnabled,
                state.hintLabels,
                content,
            )
        }
    }
}
