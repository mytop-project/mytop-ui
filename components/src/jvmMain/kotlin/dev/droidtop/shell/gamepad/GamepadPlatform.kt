package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.theme.UiSound

@Composable
actual fun rememberFocusRecoverySignal(): Int = 0

actual fun playUiSound(sound: UiSound) {
}

@Composable
actual fun ModalScrim() {
}

@Composable
actual fun rememberGamepadTouch(): (GamepadAction) -> Unit = {}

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
