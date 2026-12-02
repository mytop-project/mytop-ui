package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

data class GamingSortChoice(val title: String, val order: String)

/** The cursor, labels and selection behavior shared by both library sort dialogs. */
@Composable
fun GamingLibrarySortChoices(
    choices: List<GamingSortChoice>,
    current: Int,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    onMove: (moved: Boolean, repeated: Boolean) -> Unit = { _, _ -> },
    panel: @Composable (onPad: (PadPress) -> Boolean, content: @Composable ColumnScope.() -> Unit) -> Unit,
) {
    var index by remember { mutableIntStateOf(current.coerceIn(0, choices.lastIndex.coerceAtLeast(0))) }
    fun choose(target: Int) {
        if (target in choices.indices) onChoose(target)
        onDismiss()
    }
    panel({ press ->
        when (press.action) {
            GamepadAction.UP, GamepadAction.DOWN -> {
                val next = gamingMenuMove(index, choices.size, press)
                onMove(next != index, press.repeat)
                index = next
            }
            GamepadAction.A -> choose(index)
            GamepadAction.B, GamepadAction.BACK, GamepadAction.Y, GamepadAction.SELECT -> onDismiss()
            else -> Unit
        }
        true
    }) {
        choices.forEachIndexed { position, choice ->
            GamingLibraryChoiceRow(
                title = choice.title,
                value = if (position == current) "✓ ${choice.order}" else choice.order,
                selected = index == position,
                onClick = { choose(position) },
            )
        }
    }
}

/** One focusable choice in the library's filter and sort dialogs. */
@Composable
fun GamingLibraryChoiceRow(
    title: String,
    value: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val window = LocalShellWindow.current
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) bring.bringIntoView() }
    Row(
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(bring)
            .heightIn(min = maxOf(MenuTokens.RowMinHeight, if (window.touchFirst) window.pressTarget else 0.dp))
            .clip(MenuTokens.RowShape).selectionFrame(selected, MenuTokens.RowShape, row = true)
            .padRow(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GamingRowTitle(title, Modifier.weight(1f))
        if (value != null) {
            GamingRowValue(
                value,
                if (selected) MenuTokens.OnSurface else MenuTokens.Value,
                maxLines = MenuTokens.ValueMaxLines,
                path = false,
            )
        }
    }
}
