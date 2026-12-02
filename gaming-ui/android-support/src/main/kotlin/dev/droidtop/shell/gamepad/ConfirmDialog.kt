package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GatePadInThisDialog
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The shell's one confirmation (mytop-project/tracker#835; the owner: "if I hit something like "quit", I can't back out of
 * it, all I can do is confirm it"). [question] over two choices: Cancel first and under the cursor, then [action] in the
 * danger tone. A on Cancel, B, or Back cancel ([onCancel]); only A on [action] runs [onConfirm]. It replaced every
 * "press A again" row, where a first A armed the row and only a second one, or leaving the whole menu, ended it.
 * Each choice says what it does: [keep] names the safe one ("Keep downloading"), and the two never read the same
 * ([safeChoice]; the owner on the console: a download's cancel asked with two buttons both called "Cancel").
 */
@Composable
fun ConfirmDialog(
    question: String,
    action: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    detail: String? = null,
    keep: String? = null,
) {
    val window = LocalShellWindow.current
    ShellDialog(onDismissRequest = onCancel) {
        GatePadInThisDialog()
        GamingConfirmation(question, action, onConfirm, onCancel, detail, keep, move = ::menuMove) { onPad, content ->
            MenuPanel(
                modifier = Modifier.width(window.panelWidth(400.dp)),
                focusLabel = "Confirm",
                onPad = onPad,
            ) { content() }
        }
    }
}

/** A row's action waiting for its [ConfirmDialog]: what it asks, its action's name, and what it does. */
class PendingConfirm(val question: String, val action: String, val run: () -> Unit)
