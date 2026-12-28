package dev.droidtop.shell.gamepad

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogWindowProvider
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.GamepadKeyMap
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound
import dev.droidtop.ui.shared.R

/*
 * OniiDroid's answers to what the shell's menus, dialogs and fields ask the platform (tracker #1002, step A3): each is
 * `expect` in mytop-ui (components/.../portable/shell/GamepadPlatform.kt) and defined here as a plain function of the
 * same name, which is what OniiDroid compiles.
 */

/** The theme's navigation sounds. */
fun playUiSound(sound: UiSound) {
    EsDeNavigationSounds.play(sound)
}

/**
 * Dims everything behind the dialog this is drawn in to the theme's scrim strength (Steam's modal scrim is 80 percent;
 * the scrim role carries the same): the window's own dim, so a panel that wraps its content paints nothing outside
 * itself. Outside a dialog it does nothing.
 */
@Composable
fun ModalScrim() {
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    val strength = MenuTokens.Scrim.alpha
    SideEffect { dialogWindow?.setDimAmount(strength) }
}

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

/** The view's own announcement. */
@Composable
fun rememberAccessibilityAnnouncer(): ((String) -> Unit)? {
    val view = LocalView.current
    return remember(view) { { line: String -> view.announceForAccessibility(line) } }
}

/** Android's keyboard, unless droidtop's serves fields on this field's display ([KeyboardTargets.servesField]). */
@Composable
fun usesSystemKeyboard(): Boolean = !KeyboardTargets.servesField(LocalView.current.display?.displayId)

/** The activity's back dispatcher. */
@Composable
fun HostBackHandler(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
}

/** The row's spoken words from the module's string resources. */
@Composable
fun menuRowWords(title: String): MenuRowWords = MenuRowWords(
    on = stringResource(R.string.ui_shared_on),
    off = stringResource(R.string.ui_shared_off),
    decrease = stringResource(R.string.ui_shared_decrease_value, title),
    increase = stringResource(R.string.ui_shared_increase_value, title),
)

@Composable
internal fun gameDetailWords(): GameDetailWords = GameDetailWords(
    savesOnExit = stringResource(R.string.ui_shared_game_detail_saves_on_exit),
    runningUnknown = stringResource(R.string.ui_shared_game_detail_running_unknown),
)

@Composable
internal fun permissionReviewWords(choice: String, effective: String): PermissionReviewWords = PermissionReviewWords(
    choose = stringResource(R.string.ui_shared_permission_choose),
    effective = stringResource(R.string.ui_shared_permission_effective, effective),
    state = stringResource(R.string.ui_shared_permission_state, choice, effective),
)
