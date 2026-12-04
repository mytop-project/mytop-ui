package dev.droidtop.shell.gamepad.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import dev.droidtop.shell.gamepad.esDeSwipeSteps
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadCadence
import dev.droidtop.shell.gamepad.input.onPad

/** Routes touch, keyboard and controller input to the ES-DE carousel's cursor. */
fun Modifier.esDeCarouselInput(
    vertical: Boolean,
    fastScrolling: Boolean,
    onStep: (delta: Int, byPad: Boolean, repeat: Boolean) -> Boolean,
    onRelease: () -> Unit,
    onSelect: () -> Unit,
): Modifier = esDeSwipeSteps(
    horizontal = if (vertical) 0 else 1,
    vertical = if (vertical) 1 else 0,
) { onStep(it, false, false) }
    .onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp && event.key in directionKeys) onRelease()
        false
    }
    .onPad(cadence = if (fastScrolling) PadCadence.THEMED_CAROUSEL_FAST else PadCadence.THEMED_CAROUSEL) { press ->
        when (press.action) {
            GamepadAction.A -> {
                onSelect()
                true
            }
            GamepadAction.LEFT, GamepadAction.RIGHT -> {
                if (!vertical) onStep(if (press.action == GamepadAction.LEFT) -1 else 1, true, press.repeat)
                true
            }
            // A horizontal carousel lets Up reach the focus target above it, including the safe-mode banner.
            GamepadAction.UP -> vertical && onStep(-1, true, press.repeat)
            GamepadAction.DOWN -> {
                if (vertical) onStep(1, true, press.repeat)
                true
            }
            else -> false
        }
    }

private val directionKeys = setOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown)
