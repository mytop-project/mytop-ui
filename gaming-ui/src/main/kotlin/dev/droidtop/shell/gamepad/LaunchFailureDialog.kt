package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GatePadInThisDialog
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The Gaming shell's launch-failure dialog (mytop-project/tracker#171): a
 * failed launch is a focused moment -- [LaunchFailureMessage]'s plain
 * sentence and a clear next step -- not raw exception text on a black
 * screen the pad's B cannot dismiss. The shell stays visible behind it;
 * the pad's B, a row tap, or a tap outside dismisses it. The fixes the
 * caller knows ([actions]: "Get an emulator" for a missing one, "Close it"
 * and "Return to droidtop" for the launch watchdog's alert) come first, and
 * the last row is always OK. [detail] is a muted line under the sentence.
 *
 * Built on [MenuPanel] like every other shell dialog (docs/SPEC.md 6e):
 * the dialog takes focus and the pipeline's front, and the pad's presses
 * are handled there.
 */
@Composable
internal fun LaunchFailureDialog(
    /** The plain sentence [LaunchFailureMessage] mapped the cause to. */
    message: String,
    /** The fixes on offer, in row order; empty when there is none. */
    actions: List<LaunchFailureAction>,
    onDismiss: () -> Unit,
    /** One muted line under [message], such as where the log is. */
    detail: String? = null,
) {
    val window = LocalShellWindow.current
    GamingLaunchFailure(message, actions.map { it.label to it.run }, onDismiss, detail, move = ::menuMove) { handlePad, content ->
        ShellDialog(onDismissRequest = onDismiss) {
            GatePadInThisDialog()
            MenuPanel(
                modifier = Modifier.width(window.panelWidth(400.dp)),
                focusLabel = "Launch failure",
                onPad = handlePad,
            ) { content() }
        }
    }
}

/** One fix a [LaunchFailureDialog] offers: its row's label and what choosing it does. */
internal class LaunchFailureAction(val label: String, val run: () -> Unit)
