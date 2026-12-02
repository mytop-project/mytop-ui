package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.input.GamepadAction

@Composable
fun GamingPageList(
    state: LazyListState,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = state,
        contentPadding = PaddingValues(bottom = Space.Lg),
        verticalArrangement = arrangement,
        content = content,
    )
}

const val GAMING_PAGE_ACTIONS_KEY = "band"

/** Keep the artwork and controls in independently scrollable items above the sticky tabs. */
fun LazyListScope.gamingPageHeader(
    hero: @Composable () -> Unit,
    actionsModifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    item(key = "hero") { hero() }
    item(key = GAMING_PAGE_ACTIONS_KEY) { Column(actionsModifier) { actions() } }
}

/** Details-page shortcuts available regardless of which page control has focus. */
fun handleGamingPageShortcut(
    action: GamepadAction,
    onStepTab: (Int) -> Unit,
    onPrimary: () -> Unit,
    onFavourite: () -> Unit,
    onOptions: () -> Unit,
    onSelectedRowOptions: (() -> Unit)? = null,
): Boolean {
    when (action) {
        GamepadAction.L -> onStepTab(-1)
        GamepadAction.R -> onStepTab(1)
        GamepadAction.X -> onPrimary()
        GamepadAction.Y -> onFavourite()
        GamepadAction.L2 -> onOptions()
        GamepadAction.SELECT -> (onSelectedRowOptions ?: onOptions)()
        else -> return false
    }
    return true
}
