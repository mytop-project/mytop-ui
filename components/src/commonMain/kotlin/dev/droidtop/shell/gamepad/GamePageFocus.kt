package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

/** Focus bindings for game detail hosts that use Compose focus for their controls. */
class GamingPageFocus internal constructor() {
    internal val back = FocusRequester()
    internal val primary = FocusRequester()
    internal val runWith = FocusRequester()
    internal val options = FocusRequester()
    internal var backFocused by mutableStateOf(false)
    internal var backWasFocused by mutableStateOf(false)
    internal var initialFocusResolved = false
    internal var pendingRestore by mutableStateOf<PageButton?>(null)

    var primaryFocused by mutableStateOf(false)
        private set
    var primaryCoordinates: LayoutCoordinates? = null
        private set
    var runWithCoordinates by mutableStateOf<LayoutCoordinates?>(null)
        private set
    var optionsCoordinates by mutableStateOf<LayoutCoordinates?>(null)
        private set

    val backModifier = Modifier.focusRequester(back).onFocusChanged {
        backFocused = it.isFocused
        if (it.isFocused) backWasFocused = true
    }
    val primaryModifier = Modifier.focusRequester(primary).onFocusChanged { primaryFocused = it.isFocused }
    val runWithModifier = Modifier.focusRequester(runWith).onGloballyPositioned { runWithCoordinates = it }
    val optionsModifier = Modifier.focusRequester(options).onGloballyPositioned { optionsCoordinates = it }

    fun placePrimary(coordinates: LayoutCoordinates) {
        primaryCoordinates = coordinates
    }

    fun restoreTo(button: PageButton) {
        pendingRestore = button
    }
}

@Composable
fun rememberGamingPageFocus(
    pageId: String,
    list: LazyListState,
    positions: GamingPagePositions,
    pageReady: Boolean,
    primaryAvailable: Boolean,
    runWithAvailable: Boolean,
    preferPrimary: Boolean,
    restoreAllowed: Boolean,
): GamingPageFocus {
    val focus = remember(pageId) { GamingPageFocus() }
    val pending = focus.pendingRestore
    LaunchedEffect(focus) { requestFocusWhenAttached(focus.back, "Game page Back") }
    LaunchedEffect(focus, preferPrimary, focus.backWasFocused, focus.backFocused) {
        if (preferPrimary && focus.backWasFocused && !focus.initialFocusResolved) {
            focus.initialFocusResolved = true
            if (focus.backFocused && restoreAllowed && pending == null) {
                requestFocusWhenAttached(focus.primary, "Game page primary action")
            }
        }
    }
    LaunchedEffect(focus, pending, pageReady, primaryAvailable, runWithAvailable, restoreAllowed) {
        if (pending == null || !restoreAllowed) return@LaunchedEffect
        withFrameNanos {}
        if (!pageReady) {
            list.scrollToItem(0)
            requestFocusWhenAttached(focus.back, "Game page Back")
        } else {
            val (requester, coordinates) = when {
                pending == PageButton.PRIMARY && primaryAvailable -> focus.primary to focus.primaryCoordinates
                pending == PageButton.RUN_WITH && runWithAvailable -> focus.runWith to focus.runWithCoordinates
                else -> focus.options to focus.optionsCoordinates
            }
            val bounds = coordinates?.takeIf { it.isAttached }?.boundsInWindow()
            if (bounds == null || bounds.width <= 0f || bounds.height <= 0f) {
                list.scrollToItem(positions.actions)
            }
            requestFocusWhenAttached(requester, "Game page action")
        }
        focus.pendingRestore = null
    }
    return focus
}
