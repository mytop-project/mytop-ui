package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.menuStep

class GamingLeftMenuCursor(start: Int) {
    var index by mutableIntStateOf(start)
    var repeating by mutableStateOf(false)
        private set

    fun pressRow(row: Int, press: (GamepadAction) -> Unit) {
        index = row
        press(GamepadAction.A)
    }

    fun handle(
        action: GamepadAction,
        repeat: Boolean,
        rowCount: Int,
        hasResume: Boolean,
        activate: (Int) -> Unit,
        close: () -> Unit,
        quickMenu: (() -> Unit)?,
        moveCue: (Boolean, Boolean) -> Unit,
    ): Boolean {
        when (action) {
            GamepadAction.UP, GamepadAction.DOWN -> {
                repeating = repeat
                val next = menuStep(index, rowCount, if (action == GamepadAction.UP) -1 else 1)
                moveCue(next != index, repeat)
                index = next
            }
            GamepadAction.A -> if (index in 0 until rowCount) activate(index)
            GamepadAction.X -> if (hasResume && index == 0) activate(index)
            GamepadAction.B, GamepadAction.BACK, GamepadAction.START -> close()
            GamepadAction.R2 -> if (quickMenu != null) quickMenu() else return false
            else -> return false
        }
        return true
    }
}

/** Main-menu actions in the order shown in the footer. */
fun gamingMainMenuHints(hasResume: Boolean, hasQuickMenu: Boolean): List<Pair<GamepadAction, String>> =
    buildList {
        add(GamepadAction.A to if (hasResume) "Select" else "Open")
        if (hasQuickMenu) add(GamepadAction.R2 to "Quick Menu")
        add(GamepadAction.B to "Close")
    }

@Composable
fun GamingLeftMenuList(
    cursor: GamingLeftMenuCursor,
    rowCount: Int,
    rowKey: (Int) -> String,
    bindInput: (Modifier) -> Modifier,
    wrapRows: Boolean = false,
    row: @Composable (Int) -> Unit,
) {
    val state = rememberLazyListState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { requestFocusWhenAttached(focus, "Left menu") }
    LaunchedEffect(cursor.index, rowCount) {
        if (rowCount > 0) state.keepInView(cursor.index.coerceIn(0, rowCount - 1), animate = !cursor.repeating)
    }
    val bounds = if (wrapRows) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
    Column(bindInput(bounds).focusRequester(focus).focusable()) {
        LazyColumn(
            state = state,
            modifier = Modifier.weight(1f, fill = !wrapRows),
            contentPadding = PaddingValues(vertical = if (rowCount == 0) Space.Hair else Space.Lg),
        ) {
            items(rowCount, key = rowKey) { index -> row(index) }
        }
    }
}
