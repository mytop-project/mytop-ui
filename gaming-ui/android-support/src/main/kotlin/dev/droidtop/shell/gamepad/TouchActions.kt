package dev.droidtop.shell.gamepad

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.GamepadKeyMap

/**
 * Touch parity without a second copy of the shell's behaviour.
 *
 * Every screen in this shell decides what a press MEANS in one
 * `onKeyEvent` block, close to the state that press acts on. Giving
 * touch its own callbacks would mean writing each of those decisions
 * twice and letting the two drift. So a touch affordance dispatches the
 * real key event instead: [rememberGamepadTouch] hands back a function
 * that sends a genuine [KeyEvent] down the focused window, through
 * exactly the same `GamepadKeyMap.actionFor` / `onKeyEvent` chain a
 * physical pad press takes. A tap on the "A · Launch" pill is a real A
 * press, in whatever context the user is in, forever, with no per-screen
 * wiring at all.
 *
 * A Compose [androidx.compose.ui.window.Dialog] hosts its own window, so
 * a bar inside one dispatches into that window -- the Quick Menu's own
 * key handling -- which is again exactly what the pad does.
 */
@Composable
fun rememberGamepadTouch(): (GamepadAction) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { action: GamepadAction ->
            val code = GamepadKeyMap.keyCodeFor(action)
            if (code != KeyEvent.KEYCODE_UNKNOWN) {
                val target = view.rootView ?: view
                val downTime = android.os.SystemClock.uptimeMillis()
                val upTime = downTime + 16
                target.dispatchKeyEvent(KeyEvent(downTime, downTime, KeyEvent.ACTION_DOWN, code, 0))
                target.dispatchKeyEvent(KeyEvent(downTime, upTime, KeyEvent.ACTION_UP, code, 0))
            }
        }
    }
}

@Composable
fun TouchHintBar(
    hints: List<Pair<GamepadAction, String>>,
    modifier: Modifier = Modifier,
    background: Color = MenuTokens.HintBar,
) {
    val view = LocalView.current
    GamingHintBar(
        hints = hints,
        labelFor = LocalGamingHintLabels.current ?: GamepadKeyMap::activeLabelFor,
        press = rememberGamepadTouch(),
        announce = { view.announceForAccessibility(it) },
        modifier = modifier,
        background = background,
    )
}
