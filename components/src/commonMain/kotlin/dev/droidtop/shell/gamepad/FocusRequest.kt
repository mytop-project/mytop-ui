package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * Requests focus once the [androidx.compose.ui.focus.FocusRequester]'s
 * node actually exists. A themed view composes its list widget through
 * several nested layout passes, so the focusable node attaches a LATER
 * frame than a LaunchedEffect's first dispatch, and a single request on
 * that first dispatch leaves the screen with no focus at all (seen on
 * device via logcat). Retries across frames until the node exists; gives
 * up quietly after ~1s of frames rather than looping forever on a theme
 * whose view never attaches one (ES-DWEE's widgetless system view).
 *
 * The Compose droidtop ships (1.9) does not throw for an unattached
 * requester: requestFocus() prints a warning and does nothing, and only
 * requestFocus(FocusDirection) says whether focus was taken. Success is
 * what Compose returns, never "did not throw", so the retries continue
 * until a dialog's field exists (console, 0.2.0-dev.2127).
 */
/**
 * Where a focus that never attached is reported: a tag and a message. The default prints; Android points it at
 * `Log.w` (the one change from droidtop's file, which called `android.util.Log` here).
 */
var focusAttachFailed: (tag: String, message: String) -> Unit = { tag, message -> println("$tag: $message") }

suspend fun requestFocusWhenAttached(
    focusRequester: androidx.compose.ui.focus.FocusRequester,
    tag: String,
): Boolean {
    val taken = retryEachFrame(
        attempts = FOCUS_ATTEMPTS,
        attempt = { runCatching { focusRequester.requestFocus(androidx.compose.ui.focus.FocusDirection.Enter) }.getOrDefault(false) },
        nextFrame = { withFrameNanos {} },
    )
    if (!taken) {
        focusAttachFailed("droidtop.GamepadShell", "$tag focus never attached after $FOCUS_ATTEMPTS frames")
    }
    return taken
}

/** Runs [attempt] once a frame until it returns true, at most [attempts] times; whether it ever did. Pure. */
suspend fun retryEachFrame(attempts: Int, attempt: () -> Boolean, nextFrame: suspend () -> Unit): Boolean {
    repeat(attempts) { i ->
        if (attempt()) return true
        if (i < attempts - 1) nextFrame()
    }
    return false
}

internal const val FOCUS_ATTEMPTS = 60

/** A route and the focused child captured before an overlay takes focus. */
class GamingFocusReturn<Route>(val route: Route, private val savedChild: Boolean) {
    internal suspend fun restore(group: FocusRequester, fallback: FocusRequester, label: String) {
        if (!savedChild || !group.restoreFocusedChild()) requestFocusWhenAttached(fallback, label)
    }
}

/** Restores an overlay's focus only on the route that opened it, once its window is ready. */
@Composable
fun <Route> RestoreGamingFocus(
    request: GamingFocusReturn<Route>?,
    route: Route,
    ready: Boolean,
    group: FocusRequester,
    fallback: FocusRequester,
    label: String,
    onConsumed: () -> Unit,
) {
    val consume = rememberUpdatedState(onConsumed)
    LaunchedEffect(request, route, ready, group, fallback) {
        request ?: return@LaunchedEffect
        if (request.route != route) {
            consume.value()
        } else if (ready) {
            withFrameNanos {}
            request.restore(group, fallback, label)
            consume.value()
        }
    }
}
