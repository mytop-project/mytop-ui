package dev.droidtop.shell.gamepad

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** Opens with the safe choice selected. The host supplies the modal window and focus handling. */
@Composable
fun GamingConfirmation(
    question: String,
    action: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    detail: String? = null,
    keep: String? = null,
    busy: Boolean = false,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    feedback: @Composable () -> Unit = {},
    host: @Composable (onPad: (PadPress) -> Boolean, content: @Composable () -> Unit) -> Unit,
) {
    val safe = safeChoice(keep, action)
    val groups = remember(action, safe) {
        listOf(listOf(DialogChoice(safe)), listOf(DialogChoice(action, danger = true)))
    }
    var selected by remember(question, action, safe) { mutableIntStateOf(0) }
    fun choose(index: Int) {
        if (busy) return
        if (index == 1) onConfirm() else onCancel()
    }

    host({ press ->
        if (!busy) {
            when (press.action) {
                GamepadAction.UP, GamepadAction.DOWN -> selected = move(selected, 2, press)
                GamepadAction.A -> choose(selected)
                GamepadAction.B, GamepadAction.BACK -> onCancel()
                else -> Unit
            }
        }
        true
    }) {
        Text(question, color = MenuTokens.OnSurface, style = TypeRole.rowTitle)
        if (detail != null) Text(detail, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting)
        feedback()
        DialogChoices(groups, selected) { index ->
            if (!busy) {
                selected = index
                choose(index)
            }
        }
    }
}

/** Keeps the safe choice's name distinct from the action. */
fun safeChoice(keep: String?, action: String): String {
    val chosen = keep?.takeIf { it.isNotBlank() } ?: "Cancel"
    return if (chosen.equals(action.trim(), ignoreCase = true)) "Keep it" else chosen
}
