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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.menuStep

class GamingLeftMenuCursor(start: Int, private val leadingRows: () -> Int = { 0 }) {
    private var destinationIndex by mutableIntStateOf(start - leadingRows())
    var index: Int
        get() = (destinationIndex + leadingRows()).coerceAtLeast(0)
        set(value) { destinationIndex = value - leadingRows() }
    var repeating by mutableStateOf(false)
        private set

    internal fun settleMissingLeadingRow() {
        if (leadingRows() == 0 && destinationIndex < 0) destinationIndex = 0
    }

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

/** Keeps the selected destination stable when the running-game row comes or goes. */
@Composable
fun rememberGamingLeftMenuCursor(initialDestination: Int?, leadingRows: Int): GamingLeftMenuCursor {
    val currentLeadingRows = rememberUpdatedState(leadingRows)
    val cursor = remember(initialDestination) {
        val start = initialDestination?.let { it + leadingRows } ?: 0
        GamingLeftMenuCursor(start) { currentLeadingRows.value }
    }
    // If the selected running-game row vanished, commit the fallback to the first destination.
    if (leadingRows == 0) SideEffect { cursor.settleMissingLeadingRow() }
    return cursor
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

/** Shows the active game above the host's destinations with one row selection path. */
@Composable
fun <Destination> GamingMainMenuList(
    cursor: GamingLeftMenuCursor,
    destinations: List<Destination>,
    runningTitle: String?,
    runningLabel: String,
    destinationKey: (Destination) -> String,
    destinationLabel: (Destination) -> String,
    isCurrent: (Destination) -> Boolean,
    bindInput: (Modifier) -> Modifier,
    press: (GamepadAction) -> Unit,
    icon: (@Composable (Destination, Color, Modifier) -> Unit)? = null,
    badge: @Composable (Destination) -> Unit = {},
) {
    val leading = if (runningTitle == null) 0 else 1
    GamingLeftMenuList(
        cursor = cursor,
        rowCount = destinations.size + leading,
        rowKey = { index -> if (index < leading) "active-game" else "destination:" + destinationKey(destinations[index - leading]) },
        bindInput = bindInput,
    ) { index ->
        val selected = cursor.index == index
        val click = { cursor.pressRow(index, press) }
        val hover = { cursor.index = index }
        if (index == 0 && runningTitle != null) {
            GamingRunningGameRow(runningLabel, runningTitle, selected, click, hover)
        } else {
            val destination = destinations[index - leading]
            val rowIcon: (@Composable (Color, Modifier) -> Unit)? = if (icon == null) null else {
                { color, modifier -> icon(destination, color, modifier) }
            }
            GamingLeftMenuRow(
                label = destinationLabel(destination),
                isCurrent = isCurrent(destination),
                selected = selected,
                onClick = click,
                onHover = hover,
                icon = rowIcon,
                badge = { badge(destination) },
            )
        }
    }
}
