package dev.droidtop.shell.gamepad.input

actual fun activeConfirmLabel(): String = "A"

@androidx.compose.runtime.Composable
actual fun rememberHostWindowToken(): Any? = null

@androidx.compose.runtime.Composable
actual fun hostScreenWidthDp(): Int =
    with(androidx.compose.ui.platform.LocalDensity.current) {
        (androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width / density).toInt()
    }

@androidx.compose.runtime.Composable
actual fun GatePadInThisDialog() {
}

actual fun activeHintLabel(action: GamepadAction): String = action.name
