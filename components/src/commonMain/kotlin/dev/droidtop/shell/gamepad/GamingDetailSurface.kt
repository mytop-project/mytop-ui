package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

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

/** Keeps key presses away from the shell while its launch screen covers the page. */
fun Modifier.gamingLaunchInput(
    showing: Boolean,
    isBack: (KeyEvent) -> Boolean,
    dismiss: () -> Unit,
): Modifier = if (showing) {
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp && isBack(event)) dismiss()
        true
    }
} else {
    this
}
