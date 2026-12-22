package dev.droidtop.shell.gamepad.theme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.DialogChoice
import dev.droidtop.shell.gamepad.DialogChoices
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.gamingMenuMove
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** The words of the offer, the same on every host (docs/SPEC.md 7f, mytop-project/tracker#532). */
object GamingThemeReadyOfferText {
    const val USE = "Use it"
    const val LATER = "Later"
    const val FOCUS_LABEL = "Theme ready"
    fun title(name: String): String = "Your theme is ready: $name"
}

/**
 * "Your theme is ready: <name>" with "Use it" and "Later": shown when a theme finished downloading while nobody was
 * choosing one (the recommended theme on first start), so the look never changes under the person. Opens on Use it;
 * B is Later. Neither choice is a danger. The host supplies the modal window, panel and focus handling, as for
 * [dev.droidtop.shell.gamepad.GamingConfirmation].
 */
@Composable
fun GamingThemeReadyOffer(
    name: String,
    onUse: () -> Unit,
    onLater: () -> Unit,
    move: (Int, Int, PadPress) -> Int = ::gamingMenuMove,
    host: @Composable (onPad: (PadPress) -> Boolean, content: @Composable () -> Unit) -> Unit,
) {
    val groups = remember {
        listOf(listOf(DialogChoice(GamingThemeReadyOfferText.USE)), listOf(DialogChoice(GamingThemeReadyOfferText.LATER)))
    }
    var selected by remember(name) { mutableIntStateOf(0) }
    fun choose(index: Int) = if (index == 0) onUse() else onLater()

    host({ press ->
        when (press.action) {
            GamepadAction.UP, GamepadAction.DOWN -> selected = move(selected, 2, press)
            GamepadAction.A -> choose(selected)
            GamepadAction.B, GamepadAction.BACK -> onLater()
            else -> Unit
        }
        true
    }) {
        Text(GamingThemeReadyOfferText.title(name), color = MenuTokens.OnSurface, style = TypeRole.rowTitle)
        DialogChoices(groups, selected) { index ->
            selected = index
            choose(index)
        }
    }
}
