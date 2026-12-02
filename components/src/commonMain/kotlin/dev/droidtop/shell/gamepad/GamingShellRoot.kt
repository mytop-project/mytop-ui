package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.input.GamepadAction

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
