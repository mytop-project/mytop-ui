package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Holds the pad's focus for [content] (a dialog's, a sheet's), placing it again each time the person comes back to the
 * program's window ([rememberFocusRecoverySignal]).
 */
@Composable
fun PadFocusHolder(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    GamingPadFocusHolder(modifier, rememberFocusRecoverySignal(), content)
}
