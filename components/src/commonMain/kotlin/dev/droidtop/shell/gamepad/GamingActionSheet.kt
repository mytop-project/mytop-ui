package dev.droidtop.shell.gamepad

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** Routes the pad for action sheets, including sheets with a separate back action. */
private fun handleGamingActionSheet(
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

/** The shared action sheet body. The host supplies window behavior and any platform-specific rows. */
@Composable
fun GamingActionSheetBody(
    focus: MutableIntState,
    count: Int,
    onChoose: (Int) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    editing: Boolean = false,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    panel: @Composable (onPad: (PadPress) -> Boolean, content: @Composable ColumnScope.() -> Unit) -> Unit,
    rows: @Composable ColumnScope.(selected: Int) -> Unit,
) {
    val last = (count - 1).coerceAtLeast(0)
    val selected = focus.intValue.coerceIn(0, last)
    LaunchedEffect(focus, last) { focus.intValue = focus.intValue.coerceIn(0, last) }
    panel({ press ->
        !editing && handleGamingActionSheet(
            press, focus.intValue.coerceIn(0, last), count,
            { focus.intValue = it }, onChoose, onBack, onDismiss, move,
        )
    }) {
        subtitle?.let { Text(it, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodySmall) }
        rows(selected)
    }
}

/** The action list for a sheet with no editable fields. The host supplies its modal window. */
@Composable
fun GamingActionSheet(
    title: String,
    actions: List<ActionRow>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = remember(title) { mutableIntStateOf(0) }
    fun choose(index: Int) {
        actions.getOrNull(index)?.onSelect?.invoke()
    }
    GamingActionSheetBody(
        focus = focus,
        count = actions.size,
        onChoose = ::choose,
        onBack = onDismiss,
        onDismiss = onDismiss,
        panel = { onPad, content ->
            GamingMenuPanel(modifier, title, title, onPad, content)
        },
    ) { selected ->
        actions.forEachIndexed { index, action ->
            val interaction = remember { MutableInteractionSource() }
            LaunchedEffect(interaction, index) {
                interaction.interactions.collect { if (it is HoverInteraction.Enter) focus.intValue = index }
            }
            val window = LocalShellWindow.current
            val click = if (action.onSelect == null) Modifier else {
                Modifier.padRow(silent = true, interactionSource = interaction) { choose(index) }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Md),
                modifier = Modifier
                    .gamingMenuRowFrame(selected = index == selected)
                    .hoverable(interaction)
                    .then(click)
                    .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
            ) {
                Column(Modifier.weight(1f)) {
                    GamingRowTitle(action.title, danger = action.danger)
                    action.detail?.takeIf(String::isNotBlank)?.let { GamingRowSubtitle(it, Int.MAX_VALUE) }
                    val progress = action.progress
                    val look = action.look
                    if (progress != null && look != null) GamingJobProgress(progress, look)
                }
                action.switchOn?.let { ShellSwitch(it) }
            }
        }
    }
}
