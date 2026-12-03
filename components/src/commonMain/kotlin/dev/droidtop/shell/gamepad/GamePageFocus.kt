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
import androidx.compose.ui.platform.LocalWindowInfo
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

    internal var focusedAction by mutableStateOf<PageButton?>(null)
        private set
    val primaryFocused: Boolean get() = focusedAction == PageButton.PRIMARY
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
    private fun Modifier.observeAction(button: PageButton): Modifier = onFocusChanged {
        if (it.isFocused) focusedAction = button
        else if (focusedAction == button) focusedAction = null
    }

    val primaryModifier = Modifier.focusRequester(primary).observeAction(PageButton.PRIMARY)
    val runWithModifier = Modifier.focusRequester(runWith).observeAction(PageButton.RUN_WITH)
        .onGloballyPositioned { runWithCoordinates = it }
    val optionsModifier = Modifier.focusRequester(options).observeAction(PageButton.OPTIONS)
        .onGloballyPositioned { optionsCoordinates = it }
    internal val favouriteModifier = Modifier.observeAction(PageButton.FAVOURITE)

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
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val canRestore = windowFocused && restoreAllowed
    LaunchedEffect(focus, windowFocused) {
        if (windowFocused && !focus.backWasFocused) {
            requestFocusWhenAttached(focus.back, "Game page Back")
        }
    }
    LaunchedEffect(focus, preferPrimary, focus.backWasFocused, focus.backFocused, canRestore, pending) {
        if (preferPrimary && focus.backWasFocused && !focus.initialFocusResolved && canRestore && pending == null) {
            // Respect a deliberate move away from Back while the game is loading.
            focus.initialFocusResolved = !focus.backFocused ||
                requestFocusWhenAttached(focus.primary, "Game page primary action")
        }
    }
    LaunchedEffect(focus, pending, pageReady, primaryAvailable, runWithAvailable, canRestore) {
        if (pending == null || !canRestore) return@LaunchedEffect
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
