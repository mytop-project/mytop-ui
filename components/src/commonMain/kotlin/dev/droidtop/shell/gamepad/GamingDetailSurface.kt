package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.LocalGamingPadAction

/** Keeps a detail open until its exit animation reaches the originating card. */
class GamingDetailTransition(initialOrigin: Rect? = null) {
    var origin by mutableStateOf(initialOrigin)
        private set
    var leaving by mutableStateOf(false)
        private set

    fun reset(origin: Rect? = null) {
        this.origin = origin
        leaving = false
    }

    fun requestClose(onClose: () -> Unit) {
        if (leaving) return
        if (origin == null) onClose() else leaving = true
    }
}

/** Mounts the game-detail page and keeps it in composition while a launch overlay is visible. */
@Composable
fun GamingDetailSurface(
    from: Rect?,
    leaving: Boolean,
    onLeft: () -> Unit,
    screenOrigin: (LayoutCoordinates) -> Offset,
    modifier: Modifier = Modifier,
    launchContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize().blockGamingPageInput(leaving)) {
        GamingPageFlood(from, leaving, onLeft, screenOrigin, content)
        if (launchContent != null) GamingLaunchOverlay(launchContent)
    }
}

/** Keep an outgoing page visible while preventing its controls from handling more input. */
fun Modifier.blockGamingPageInput(blocked: Boolean): Modifier = if (blocked) {
    onPreviewKeyEvent { true }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }
} else this

/**
 * The active full-screen overlay owns shell input. During a transition the screensaver has priority
 * until it leaves, so one Cancel cannot dismiss both overlays.
 */
fun Modifier.gamingShellOverlayInput(
    screensaverShowing: Boolean,
    dismissScreensaver: () -> Unit,
    launchShowing: Boolean,
    dismissLaunch: () -> Unit,
): Modifier = when {
    screensaverShowing -> gamingScreensaverInput(showing = true, onDismiss = dismissScreensaver)
    launchShowing -> gamingLaunchInput(showing = true, dismiss = dismissLaunch)
    else -> this
}

/** Keeps key presses away from the shell while its launch screen covers the page. */
fun Modifier.gamingLaunchInput(showing: Boolean, dismiss: () -> Unit): Modifier = if (showing) {
    composed {
        val mapAction = LocalGamingPadAction.current
        onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp) {
                when (mapAction(event)) {
                    GamepadAction.B, GamepadAction.BACK -> dismiss()
                    else -> Unit
                }
            }
            true
        }
    }
} else {
    this
}
