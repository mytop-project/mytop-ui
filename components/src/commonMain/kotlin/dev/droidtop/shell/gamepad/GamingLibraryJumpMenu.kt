package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.input.PadPress
import dev.droidtop.shell.gamepad.pc.GamingLibraryDisplayOption

/** Core library query actions in shell order. Hosts may provide a scoped Search row. */
fun gamingLibraryQueryActions(
    onDismiss: () -> Unit,
    onSort: (() -> Unit)? = null,
    onFilter: (() -> Unit)? = null,
    search: ActionRow? = null,
): List<ActionRow> = buildList {
    onSort?.let { sort -> add(ActionRow("Sort by", onSelect = { onDismiss(); sort() })) }
    onFilter?.let { filter -> add(ActionRow("Filter", onSelect = { onDismiss(); filter() })) }
    search?.let(::add)
}

/** The letter picker replaces the game-list actions in place and starts at the first row. */
class GamingLibraryJumpMenu {
    val focus = mutableIntStateOf(0)
    var pickingLetter by mutableStateOf(false)
        private set
    private var visibleLetters: List<String> = emptyList()
    private var parentFocus = 0

    fun gameActions(gameCount: Int, onJump: (Int) -> Unit, onDismiss: () -> Unit): List<ActionRow> {
        val indices = 0 until gameCount
        if (indices.isEmpty()) return emptyList()
        return listOf(
            ActionRow("Jump to letter", onSelect = ::openLetters),
            ActionRow("Random game", onSelect = {
                onJump(indices.random())
                onDismiss()
            }),
        )
    }

    fun letterActions(
        targets: List<Pair<Char, Int>>,
        onJump: (Int) -> Unit,
        onDismiss: () -> Unit,
    ): List<ActionRow> = targets.map { (letter, index) ->
        ActionRow(letter.toString(), onSelect = {
            onJump(index)
            onDismiss()
        })
    }

    internal fun reconcileLetters(labels: List<String>) {
        if (!pickingLetter || (visibleLetters == labels && labels.isNotEmpty())) return
        if (labels.isEmpty()) {
            closeLetters()
            return
        }
        val previous = visibleLetters.getOrNull(focus.intValue)
        val retained = previous?.let(labels::indexOf)?.takeIf { it >= 0 }
        focus.intValue = retained ?: focus.intValue.coerceIn(labels.indices)
        visibleLetters = labels
    }

    private fun openLetters() {
        parentFocus = focus.intValue
        pickingLetter = true
        focus.intValue = 0
    }

    private fun closeLetters() {
        pickingLetter = false
        visibleLetters = emptyList()
        focus.intValue = parentFocus
    }

    fun back(onDismiss: () -> Unit) {
        if (pickingLetter) {
            closeLetters()
        } else {
            onDismiss()
        }
    }
}

/** The list actions and letter picker use one sheet, with host-specific window framing and row adornments. */
@Composable
fun GamingLibraryOptionsBody(
    menu: GamingLibraryJumpMenu,
    actions: List<ActionRow>,
    letters: List<ActionRow>,
    onDismiss: () -> Unit,
    panel: @Composable (onPad: (PadPress) -> Boolean, content: @Composable ColumnScope.() -> Unit) -> Unit,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    header: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
    onPointerMove: () -> Unit = {},
    displayOptions: List<GamingLibraryDisplayOption> = emptyList(),
    selectOnHover: Boolean = false,
    switchStateLabel: @Composable (Boolean) -> String? = { null },
) {
    val letterLabels = letters.map(ActionRow::title)
    LaunchedEffect(menu, menu.pickingLetter, letterLabels) { menu.reconcileLetters(letterLabels) }
    val visible = if (menu.pickingLetter && letters.isNotEmpty()) letters else actions
    val back: () -> Unit = { menu.back(onDismiss) }
    GamingActionSheetBody(
        focus = menu.focus,
        count = visible.size,
        onChoose = { visible.getOrNull(it)?.onSelect?.invoke() },
        onBack = back,
        onDismiss = back,
        move = move,
        panel = panel,
    ) { selected ->
        header()
        visible.forEachIndexed { index, action ->
            val select: () -> Unit = {
                if (menu.focus.intValue != index) onPointerMove()
                menu.focus.intValue = index
            }
            val activate = action.onSelect?.let { choose ->
                {
                    select()
                    choose()
                }
            }
            val option = if (menu.pickingLetter) null else displayOptions.firstOrNull { it.label == action.title }
            GamingSheetActionRow(
                action = action,
                selected = index == selected,
                activate = activate,
                select = select.takeIf { selectOnHover },
                value = option?.value,
                switchStateLabel = option?.checked?.let { switchStateLabel(it) },
            )
        }
        footer()
    }
}
