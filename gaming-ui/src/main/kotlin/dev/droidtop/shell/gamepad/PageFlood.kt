package dev.droidtop.shell.gamepad

import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalView
import java.lang.ref.WeakReference

/** Where a flood grows out of: the capsule under the cursor, and the Play button just pressed. Main thread only. */
internal object FloodOrigin {
    private var capsuleId: String? = null
    private var capsule: WeakReference<LayoutCoordinates>? = null
    private var capsuleView: WeakReference<View>? = null
    private var launch: Rect? = null
    private var launchAt = 0L

    /** The capsule holding the cursor reports where it is (only that one: PcCapsule while selected). */
    fun trackCapsule(id: String, coords: LayoutCoordinates, view: View) {
        if (capsuleId != id || capsule?.get() !== coords) {
            capsuleId = id
            capsule = WeakReference(coords)
            capsuleView = WeakReference(view)
        }
    }

    /** Where game [id]'s capsule is on screen now, if it is the one under the cursor and still laid out. */
    fun capsuleRect(id: String): Rect? {
        if (capsuleId != id) return null
        val coords = capsule?.get()?.takeIf { it.isAttached } ?: return null
        val view = capsuleView?.get() ?: return null
        return screenRect(coords, view)
    }

    /** Play was pressed at [r] (screen px) and a launch follows. */
    fun markLaunch(r: Rect) {
        launch = r
        launchAt = SystemClock.uptimeMillis()
    }

    /** The Play a launch starting now came from, once; stale after [LAUNCH_ORIGIN_MS], so a launch from elsewhere never floods. */
    fun takeLaunch(): Rect? {
        val r = launch?.takeIf { SystemClock.uptimeMillis() - launchAt < LAUNCH_ORIGIN_MS }
        launch = null
        return r
    }

    private const val LAUNCH_ORIGIN_MS = 1500L
}

/** [coords]' bounds on the screen, [view] being any view of its window. */
internal fun screenRect(coords: LayoutCoordinates, view: View): Rect {
    val at = IntArray(2)
    view.rootView.getLocationOnScreen(at)
    return coords.boundsInWindow().translate(Offset(at[0].toFloat(), at[1].toFloat()))
}

@Composable
internal fun PageFlood(from: Rect?, leaving: Boolean, onLeft: () -> Unit, content: @Composable () -> Unit) {
    val view = LocalView.current
    GamingDetailSurface(
        from = from,
        leaving = leaving,
        onLeft = onLeft,
        screenOrigin = { screenRect(it, view).topLeft },
        content = content,
    )
}
