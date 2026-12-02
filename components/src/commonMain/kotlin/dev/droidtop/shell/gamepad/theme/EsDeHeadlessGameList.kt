package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.esDeSwipeSteps
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadCadence
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.input.menuStep

/** Navigation for a theme whose game list is drawn entirely by metadata and artwork. */
fun handleEsDeHeadlessGamePress(
    action: GamepadAction,
    index: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onOpen: (Int) -> Unit,
): Boolean {
    if (count <= 0) return false
    when (action) {
        GamepadAction.UP -> onMove(menuStep(index, count, -1))
        GamepadAction.DOWN -> onMove(menuStep(index, count, 1))
        GamepadAction.A -> onOpen(index.coerceIn(0, count - 1))
        else -> return false
    }
    return true
}

/** Themed game lists share the same Info and Favorite shortcuts on every host. */
fun handleEsDeGameListFaceAction(
    action: GamepadAction,
    showInfo: () -> Unit,
    toggleFavorite: () -> Unit,
): Boolean {
    when (action) {
        GamepadAction.Y -> showInfo()
        GamepadAction.X -> toggleFavorite()
        else -> return false
    }
    return true
}

/** Exposes the theme's current game as a focus target without adding a visible widget. */
@Composable
fun EsDeHeadlessGameList(
    items: List<EsDePrimaryEntry>,
    firstItemFocus: FocusRequester,
    initialIndex: Int,
    onFocusedIndexChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var cursor by remember { mutableIntStateOf(initialIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0))) }
    fun move(index: Int) {
        cursor = index
        onFocusedIndexChanged(index)
    }

    val current = items.getOrNull(cursor)
    val announcement = current?.let { esDePrimaryAnnouncement(it, "${cursor + 1} of ${items.size}", "favourite") }.orEmpty()
    Box(
        modifier.focusRequester(firstItemFocus).focusable()
            .esDeCurrentEntrySemantics(current, announcement)
            .esDeSwipeSteps(vertical = 1) { move(menuStep(cursor, items.size, it)) }
            .onPad(cadence = PadCadence.THEMED_LIST) { press ->
                handleEsDeHeadlessGamePress(press.action, cursor, items.size, ::move) {
                    items.getOrNull(it)?.onSelect?.invoke()
                }
            },
    )
}
