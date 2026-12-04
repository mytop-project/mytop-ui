package dev.droidtop.shell.gamepad

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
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

/** Shared selection and inline-editing state for action sheets. */
@Composable
fun GamingActionSheetItems(
    items: List<ActionSheetItem>,
    focus: MutableIntState,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    panel: @Composable (Boolean, (PadPress) -> Boolean, @Composable ColumnScope.() -> Unit) -> Unit,
    action: @Composable (ActionRow, Boolean, (() -> Unit)?, () -> Unit) -> Unit,
    textRow: @Composable (ActionTextRow, Boolean, () -> Unit) -> Unit,
    editor: @Composable (ActionTextRow, (String) -> Unit) -> Unit,
    heading: @Composable (ActionHeading) -> Unit,
    note: @Composable (ActionNote) -> Unit,
) {
    val choices = items.filter { it is ActionRow || it is ActionTextRow }
    var typing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val editingIndex = typing?.let { (index, title) ->
        index.takeIf { (choices.getOrNull(it) as? ActionTextRow)?.title == title }
    }
    LaunchedEffect(typing, editingIndex) {
        if (editingIndex == null) typing = null
    }
    val canChoose = when (val item = choices.getOrNull(focus.intValue.coerceIn(0, choices.lastIndex.coerceAtLeast(0)))) {
        is ActionRow -> item.onSelect != null
        is ActionTextRow -> true
        else -> false
    }
    fun choose(index: Int) {
        when (val item = choices.getOrNull(index)) {
            is ActionRow -> item.onSelect?.invoke()
            is ActionTextRow -> typing = index to item.title
            else -> Unit
        }
    }
    GamingActionSheetBody(
        focus = focus,
        count = choices.size,
        onChoose = ::choose,
        onBack = onBack,
        onDismiss = onDismiss,
        subtitle = subtitle,
        editing = editingIndex != null,
        move = move,
        panel = { onPad, content -> panel(canChoose && editingIndex == null, onPad, content) },
    ) { selected ->
        var row = 0
        items.forEach { item ->
            when (item) {
                is ActionHeading -> heading(item)
                is ActionNote -> note(item)
                is ActionRow -> {
                    val index = row++
                    val select = { focus.intValue = index }
                    val activate = item.onSelect?.let {
                        {
                            select()
                            choose(index)
                        }
                    }
                    action(item, selected == index, activate, select)
                }
                is ActionTextRow -> {
                    val index = row++
                    if (editingIndex == index) {
                        editor(item) { value ->
                            typing = null
                            item.onDone(value)
                        }
                    } else {
                        textRow(item, selected == index) {
                            focus.intValue = index
                            choose(index)
                        }
                    }
                }
            }
        }
    }
}

/** The action list for a sheet with no editable fields. The host supplies its modal window. */
@Composable
fun GamingActionSheet(
    title: String,
    actions: List<ActionRow>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    focus: MutableIntState = remember(title) { mutableIntStateOf(0) },
    subtitle: String? = null,
    onBack: () -> Unit = onDismiss,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    panel: @Composable (Boolean, (PadPress) -> Boolean, @Composable ColumnScope.() -> Unit) -> Unit =
        { _, onPad, content -> GamingMenuPanel(modifier, title, title, onPad, content) },
    summary: @Composable ColumnScope.() -> Unit = {},
) {
    GamingActionSheetItems(
        items = actions,
        focus = focus,
        onBack = onBack,
        onDismiss = onDismiss,
        subtitle = subtitle,
        move = move,
        panel = { canChoose, onPad, content ->
            panel(canChoose, onPad) {
                summary()
                content()
            }
        },
        textRow = { _, _, _ -> },
        editor = { _, _ -> },
        heading = {},
        note = {},
        action = { action, selected, activate, select -> GamingSheetActionRow(action, selected, activate, select) },
    )
}

@Composable
fun GamingSheetActionRow(
    action: ActionRow,
    selected: Boolean,
    activate: (() -> Unit)?,
    select: (() -> Unit)? = null,
    value: String? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    titleAdornment: (@Composable () -> Unit)? = null,
    switchStateLabel: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val selectHovered by rememberUpdatedState(select)
    if (select != null) {
        LaunchedEffect(interaction) {
            interaction.interactions.collect { if (it is HoverInteraction.Enter) selectHovered?.invoke() }
        }
    }
    val window = LocalShellWindow.current
    val click = activate?.let { Modifier.padRow(silent = select != null, interactionSource = interaction, onClick = it) } ?: Modifier
    val switchSemantics = action.switchOn?.let { on ->
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(on)
            stateDescription = switchStateLabel ?: if (on) "On" else "Off"
        }
    } ?: Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Md),
        modifier = modifier
            .then(switchSemantics)
            .gamingMenuRowFrame(selected = selected)
            .then(if (select != null) Modifier.hoverable(interaction) else Modifier)
            .then(click)
            .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            if (titleAdornment == null) {
                GamingRowTitle(action.title, danger = action.danger)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.Sm),
                ) {
                    GamingRowTitle(action.title, Modifier.weight(1f, fill = false), danger = action.danger)
                    titleAdornment()
                }
            }
            action.detail?.takeIf(String::isNotBlank)?.let { GamingRowSubtitle(it, Int.MAX_VALUE) }
            val progress = action.progress
            val look = action.look
            if (progress != null && look != null) GamingJobProgress(progress, look)
        }
        value?.let {
            GamingRowValue(
                value = it,
                ink = if (selected) MenuTokens.OnSurface else MenuTokens.Value,
                maxLines = MenuTokens.ValueMaxLines,
                path = false,
                modifier = Modifier.widthIn(
                    min = MenuTokens.ValueColumnMinWidth,
                    max = MenuTokens.ValueColumnMaxWidth,
                ),
            )
        }
        action.switchOn?.let { ShellSwitch(it) }
    }
}

/** Game detail actions use the same sheet in an anchored popup or a dialog. */
@Composable
fun GamingGameActionMenu(
    title: String,
    anchor: AnchorRect?,
    actions: List<ActionRow>,
    onDismiss: () -> Unit,
    popup: @Composable (AnchorRect, @Composable () -> Unit) -> Unit,
    dialog: @Composable (@Composable () -> Unit) -> Unit,
    summary: @Composable ColumnScope.() -> Unit = {},
) {
    GamingActionMenuLayout(anchor, popup = popup, dialog = dialog) { modifier ->
        GamingActionSheet(title, actions, onDismiss = onDismiss, modifier = modifier, summary = summary)
    }
}

@Composable
fun GamingActionMenuLayout(
    anchor: AnchorRect?,
    width: Dp = if (anchor == null) 480.dp else GamingAnchoredMenuSize.width,
    popup: @Composable (AnchorRect, @Composable () -> Unit) -> Unit,
    dialog: @Composable (@Composable () -> Unit) -> Unit,
    sheet: @Composable (Modifier) -> Unit,
) {
    val window = LocalShellWindow.current
    val modifier = Modifier.width(window.panelWidth(width))
    if (anchor != null) {
        popup(anchor) {
            sheet(modifier.heightIn(max = GamingAnchoredMenuSize.maxHeight(window.pressTarget, MenuTokens.RowSpacing)))
        }
    } else {
        dialog { sheet(modifier) }
    }
}
