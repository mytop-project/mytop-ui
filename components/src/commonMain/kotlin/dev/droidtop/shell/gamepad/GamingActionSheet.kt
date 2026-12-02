package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** Routes the pad for action sheets, including sheets with a separate back action. */
fun handleGamingActionSheet(
    press: PadPress,
    selected: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onChoose: (Int) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
): Boolean {
    when (press.action) {
        GamepadAction.UP, GamepadAction.DOWN -> onMove(move(selected, count, press))
        GamepadAction.A -> if (selected in 0 until count) onChoose(selected)
        GamepadAction.B, GamepadAction.BACK -> onBack()
        GamepadAction.SELECT, GamepadAction.L2 -> onDismiss()
        else -> Unit
    }
    return true
}

/** The action list for a sheet with no editable fields. The host supplies its modal window. */
@Composable
fun GamingActionSheet(
    title: String,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var cursor by remember(title) { mutableIntStateOf(0) }
    val selected = cursor.coerceIn(0, actions.lastIndex.coerceAtLeast(0))
    fun choose(index: Int) {
        actions.getOrNull(index)?.second?.invoke()
    }
    GamingMenuPanel(
        modifier = modifier,
        focusLabel = title,
        title = title,
        onPad = { press ->
            handleGamingActionSheet(press, selected, actions.size, { cursor = it }, ::choose, onDismiss, onDismiss)
        },
    ) {
        actions.forEachIndexed { index, (label, _) ->
            GamingLeftMenuRow(
                label = label,
                isCurrent = false,
                selected = index == selected,
                onClick = { choose(index) },
                onHover = { cursor = index },
            )
        }
    }
}
