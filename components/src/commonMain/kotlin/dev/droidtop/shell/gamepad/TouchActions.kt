package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.activeHintLabel

/** The shared hint bar, its pills pressing through [rememberGamepadTouch] and read out through [rememberAccessibilityAnnouncer]. */
@Composable
fun TouchHintBar(
    hints: List<Pair<GamepadAction, String>>,
    modifier: Modifier = Modifier,
    background: Color = MenuTokens.HintBar,
) {
    GamingHintBar(
        hints = hints,
        labelFor = LocalGamingHintLabels.current ?: ::activeHintLabel,
        press = rememberGamepadTouch(),
        announce = rememberAccessibilityAnnouncer(),
        modifier = modifier,
        background = background,
    )
}
