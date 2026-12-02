package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.LocalGamingPadAction

/** Owns the shell-wide focus ring and restores a controller focus target when a screen loses it. */
@Composable
fun GamingShellRoot(
    window: ShellWindow,
    focusRecoverySignal: Int,
    recoveryEnabled: Boolean = true,
    hintLabels: ((GamepadAction) -> String)? = LocalGamingHintLabels.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalShellWindow provides window, LocalGamingHintLabels provides hintLabels) {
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
