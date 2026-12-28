package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.theme.UiSound

/**
 * What a native program (Pythia) plugs into the shell's menus and dialogs at start: its interface cues and what a touch
 * or click on a hint pill does. Both default to nothing.
 */
object NativeShellHooks {
    /** Plays one interface cue ([playUiSound]). */
    var playSound: (UiSound) -> Unit = {}

    /** Delivers a hint pill's press as the pad's [GamepadAction] ([rememberGamepadTouch]). */
    var press: (GamepadAction) -> Unit = {}
}

@Composable
actual fun rememberFocusRecoverySignal(): Int = 0

actual fun playUiSound(sound: UiSound) {
    NativeShellHooks.playSound(sound)
}

@Composable
actual fun ModalScrim() {
}

@Composable
actual fun rememberGamepadTouch(): (GamepadAction) -> Unit = { NativeShellHooks.press(it) }

@Composable
actual fun rememberAccessibilityAnnouncer(): ((String) -> Unit)? = null

actual val raisesKeyboardWithFocus: Boolean get() = false

@Composable
actual fun usesSystemKeyboard(): Boolean = true

@Composable
actual fun HostBackHandler(onBack: () -> Unit) {
}

@Composable
actual fun OwnFieldKeyboard(modifier: Modifier, active: Boolean) {
}

@Composable
actual fun menuRowWords(title: String): MenuRowWords = MenuRowWords.english(title)

@Composable
internal actual fun gameDetailWords(): GameDetailWords = GameDetailWords.english()

@Composable
internal actual fun permissionReviewWords(choice: String, effective: String): PermissionReviewWords = PermissionReviewWords.english(choice, effective)
