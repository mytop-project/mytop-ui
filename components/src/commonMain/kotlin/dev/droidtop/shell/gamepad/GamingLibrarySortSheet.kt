package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** The letter groups used by a game list's Jump to letter action. */
fun gamingTitleInitial(title: String): Char =
    title.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter) ?: '#'

/** The first visible game in each letter group, ordered for the jump menu. */
fun <Game> gamingLibraryLetterTargets(games: List<Game>, title: (Game) -> String): List<Pair<Char, Int>> {
    val firstByLetter = mutableMapOf<Char, Int>()
    games.forEachIndexed { index, game ->
        val initial = gamingTitleInitial(title(game))
        if (initial !in firstByLetter) firstByLetter[initial] = index
    }
    return firstByLetter.entries.sortedBy { it.key }.map { it.key to it.value }
}

data class GamingSortChoice(val title: String, val order: String)

/** The sort sheet owns its size, rows and selection. Each host supplies its modal panel. */
@Composable
fun GamingLibrarySortSheet(
    choices: List<GamingSortChoice>,
    current: Int,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    onMove: (moved: Boolean, repeated: Boolean) -> Unit = { _, _ -> },
    panel: @Composable (
        modifier: Modifier,
        onPad: (PadPress) -> Boolean,
        content: @Composable ColumnScope.() -> Unit,
    ) -> Unit = { modifier, onPad, content ->
        GamingMenuPanel(modifier, "Sort by", "Sort by", onPad, content)
    },
) {
    var index by remember { mutableIntStateOf(current.coerceIn(0, choices.lastIndex.coerceAtLeast(0))) }
    fun choose(target: Int) {
        if (target in choices.indices) onChoose(target)
        onDismiss()
    }
    val modifier = Modifier.width(LocalShellWindow.current.panelWidth(560.dp))
    panel(modifier, { press ->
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
            GamingLibraryChoiceRowContent(
                title = choice.title,
                value = if (position == current) "✓ ${choice.order}" else choice.order,
                selected = index == position,
                modifier = Modifier.semantics {
                    role = Role.RadioButton
                    selected = position == current
                },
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
    subtitle: String? = null,
    chevron: Boolean = false,
    danger: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    GamingLibraryChoiceRowContent(title, value, selected, subtitle, chevron, danger, onLongClick, onClick = onClick)
}

@Composable
private fun GamingLibraryChoiceRowContent(
    title: String,
    value: String?,
    selected: Boolean,
    subtitle: String? = null,
    chevron: Boolean = false,
    danger: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val window = LocalShellWindow.current
    Row(
        modifier = modifier.gamingMenuRowFrame(selected)
            .padRow(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            GamingRowTitle(title, danger = danger)
            subtitle?.let { GamingRowSubtitle(it, Int.MAX_VALUE) }
        }
        if (value != null) {
            GamingRowValue(
                value,
                if (selected) MenuTokens.OnSurface else MenuTokens.Value,
                maxLines = MenuTokens.ValueMaxLines,
                path = false,
                modifier = Modifier.widthIn(max = MenuTokens.ValueColumnMaxWidth),
            )
        }
        if (chevron) Text("›", color = MenuTokens.Placeholder, style = MaterialTheme.typography.bodyLarge)
    }
}
