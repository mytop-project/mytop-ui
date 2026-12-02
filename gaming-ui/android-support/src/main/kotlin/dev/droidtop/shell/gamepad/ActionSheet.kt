package dev.droidtop.shell.gamepad

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding

/**
 * The one sheet of choices for a thing (mytop-project/tracker#610: "a shared ActionSheet and row model"): [title], a
 * [subtitle] line when there is one, then [rows], the first row focused. Up and Down move between the [ActionRow]s, A
 * chooses, and Select or L2 closes it ([onDismiss]), L2 because L2 opens the focused thing's menu (docs/SPEC.md 7j). B
 * and the system Back go to [onBack], which is [onDismiss] unless the sheet has pages to step out of first (the game
 * menu's categories). It is a window of its own that holds the pad while open ([MenuPanel]) and keeps the system bars
 * hidden, and every row is a touch target. A choice inside a row opens a page or a task, never a second sheet, so
 * nothing built on this is deeper than one level.
 *
 * [focus] is the focused row's index among the rows; a caller passes its own when it needs to see the cursor move
 * (the game menu disarms Uninstall when it does) or put it back at the top.
 *
 * This is the centred form; [AnchoredMenu] is the same sheet opened beside the item it is the menu of.
 */
@Composable
fun ActionSheet(
    title: String,
    rows: List<ActionSheetItem>,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    onBack: () -> Unit = onDismiss,
    focus: MutableIntState = remember(rows.size) { mutableIntStateOf(0) },
    width: Dp = 480.dp,
    focusLabel: String = title,
) {
    // The centred sheet is the anchored menu with nothing to stand beside: one body, one pad handling.
    AnchoredMenu(
        anchor = null,
        title = title,
        rows = rows,
        onDismiss = onDismiss,
        subtitle = subtitle,
        onBack = onBack,
        focus = focus,
        width = width,
        focusLabel = focusLabel,
    )
}

/**
 * The body every sheet of choices draws ([ActionSheet], [AnchoredMenu]): a [MenuPanel] holding [subtitle] and [rows],
 * with the one pad handling. Up and Down move [focus] between the [ActionRow]s, A chooses, B goes to [onBack], and
 * Select or L2 closes ([onDismiss]).
 */
@Composable
internal fun ActionSheetBody(
    title: String,
    rows: List<ActionSheetItem>,
    onDismiss: () -> Unit,
    subtitle: String?,
    onBack: () -> Unit,
    focus: MutableIntState,
    focusLabel: String,
    modifier: Modifier = Modifier,
) {
    var focusIndex by focus
    val choices = rows.filter { it is ActionRow || it is ActionTextRow }
    // Rows may be rebuilt while the user is typing. Keep editing the same slot
    // and field, but stop if that slot is replaced by a different choice.
    var typing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val editingIndex = typing?.let { (index, title) ->
        index.takeIf { (choices.getOrNull(it) as? ActionTextRow)?.title == title }
    }
    LaunchedEffect(typing, editingIndex) {
        if (editingIndex == null) typing = null
    }
    val canChoose = when (val selected = choices.getOrNull(focusIndex.coerceIn(0, choices.lastIndex.coerceAtLeast(0)))) {
        is ActionRow -> selected.onSelect != null
        is ActionTextRow -> true
        else -> false
    }
    GamingActionSheetBody(
        focus = focus,
        count = choices.size,
        onChoose = { index ->
            when (val chosen = choices.getOrNull(index)) {
                is ActionRow -> chosen.onSelect?.invoke()
                is ActionTextRow -> typing = index to chosen.title
                else -> Unit
            }
        },
        onBack = onBack,
        onDismiss = onDismiss,
        subtitle = subtitle,
        editing = editingIndex != null,
        move = ::menuMove,
        panel = { onPad, content ->
            MenuPanel(
                modifier = modifier,
                focusLabel = focusLabel,
                title = title,
                hints = if (canChoose && editingIndex == null) ACTION_SHEET_HINTS else ACTION_SHEET_CLOSE_HINT,
                onPad = onPad,
                content = content,
            )
        },
    ) { selectedIndex ->
        var rowIndex = 0
        rows.forEach { item ->
            when (item) {
                is ActionHeading -> MenuSectionLabel(item.title)
                is ActionNote -> Text(item.text, color = MenuTokens.Value, style = MaterialTheme.typography.bodySmall)
                is ActionTextRow -> {
                    val index = rowIndex++
                    if (editingIndex == index) {
                        InPlaceTextField(
                            initial = item.value,
                            hint = item.hint,
                            title = item.title,
                            secret = item.secret,
                            search = item.search,
                            onDone = { text ->
                                typing = null
                                item.onDone(text)
                            },
                        )
                    } else {
                        MenuRow(
                            title = item.title,
                            subtitle = item.detail?.ifBlank { null },
                            value = if (item.secret && item.value.isNotEmpty()) "••••" else item.value.ifBlank { item.hint },
                            placeholder = item.value.isBlank(),
                            selected = index == selectedIndex,
                            onClick = {
                                focusIndex = index
                                typing = index to item.title
                            },
                        )
                    }
                }
                is ActionRow -> {
                    val index = rowIndex++
                    MenuRow(
                        title = item.title,
                        subtitle = item.detail?.ifBlank { null },
                        danger = item.danger,
                        selected = index == selectedIndex,
                        progress = item.progress,
                        progressLook = item.look,
                        switchOn = item.switchOn,
                        onClick = item.onSelect?.let { select ->
                            {
                                focusIndex = index
                                select()
                            }
                        },
                    )
                }
            }
        }
    }
}

private val ACTION_SHEET_CLOSE_HINT = listOf(HintBinding(GamepadAction.B, "Close"))
private val ACTION_SHEET_HINTS = listOf(HintBinding(GamepadAction.A, "Choose")) + ACTION_SHEET_CLOSE_HINT
