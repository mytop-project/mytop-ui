package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** The launch failure message and choices, hosted in each platform's focused dialog. */
@Composable
private fun GamingLaunchFailureContent(
    message: String,
    detail: String?,
    groups: List<List<DialogChoice>>,
    selected: Int,
    onChoose: (Int) -> Unit,
) {
    Text(message, color = MenuTokens.OnSurface, style = TypeRole.rowTitle)
    if (detail != null) {
        Text(detail, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting)
    }
    DialogChoices(groups, selected, onChoose)
}

/** One launch-failure interaction, hosted by the platform's modal window. */
@Composable
fun GamingLaunchFailure(
    message: String,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    detail: String? = null,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    dialog: @Composable (dismiss: () -> Unit, content: @Composable () -> Unit) -> Unit,
    panel: @Composable (Modifier, (PadPress) -> Boolean, @Composable ColumnScope.() -> Unit) -> Unit =
        { modifier, onPad, content ->
            GamingMenuPanel(modifier = modifier, focusLabel = "Launch failure", onPad = onPad, content = content)
        },
) {
    val labels = actions.map { it.first }
    val groups = remember(labels) { listOf(labels.map { DialogChoice(it) }, listOf(DialogChoice("OK"))) }
    var selected by remember(message, labels) { mutableIntStateOf(0) }
    fun choose(index: Int) {
        if (index == actions.size) onDismiss() else actions.getOrNull(index)?.second?.invoke()
    }

    val modifier = Modifier.width(LocalShellWindow.current.panelWidth(400.dp))
    dialog(onDismiss) {
        panel(modifier, { press ->
            when (press.action) {
                GamepadAction.UP, GamepadAction.DOWN -> selected = move(selected, actions.size + 1, press)
                GamepadAction.A -> choose(selected)
                GamepadAction.B, GamepadAction.BACK -> onDismiss()
                else -> Unit
            }
            true
        }) {
            GamingLaunchFailureContent(message, detail, groups, selected) { index ->
                selected = index
                choose(index)
            }
        }
    }
}
