package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.input.PadPress

/** The letter picker replaces the game-list actions in place and starts at the first row. */
class GamingLibraryJumpMenu {
    val focus = mutableIntStateOf(0)
    var pickingLetter by mutableStateOf(false)
        private set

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

    private fun openLetters() {
        pickingLetter = true
        focus.intValue = 0
    }

    fun back(onDismiss: () -> Unit) {
        if (pickingLetter) {
            pickingLetter = false
            focus.intValue = 0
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
    row: @Composable (ActionRow, Boolean, (() -> Unit)?, () -> Unit) -> Unit = { action, selected, activate, select ->
        GamingSheetActionRow(action, selected, activate, select)
    },
) {
    val visible = if (menu.pickingLetter) letters else actions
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
            row(action, index == selected, activate, select)
        }
        footer()
    }
}
