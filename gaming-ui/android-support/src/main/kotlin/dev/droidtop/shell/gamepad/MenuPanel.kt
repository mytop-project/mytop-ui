package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.ui.shared.Motion
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress
import dev.droidtop.shell.gamepad.input.DeclareLayerHints
import dev.droidtop.shell.gamepad.input.GatePadInThisDialog
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.menuStep
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound

/** What the footer says while a [MenuPanel] is open and has no hints of its own to give. */
private val PANEL_HINTS = listOf(HintBinding(GamepadAction.A, "Select"), HintBinding(GamepadAction.B, "Back"))

/**
 * A modal menu panel with focus and the pad handled ONCE, here.
 *
 * A Compose Dialog silently drops key events unless something inside it
 * actually holds focus -- a real bug that shipped in this shell before
 * this existed (the gamelist options overlay ignored every D-pad press
 * on a real device). Surfaces built on this cannot reintroduce it.
 *
 * The panel takes the pad through the input pipeline (docs/SPEC.md 6e):
 * the dialog it sits in gets the pipeline's front ([GatePadInThisDialog]),
 * and [onPad] gets each press once, on the press, with a held direction
 * coming round at the chrome cadence -- so every menu built on this can be
 * held down to run through it, which none could while they acted on the
 * key's release. In the PREVIEW pass, so a row a tap gave focus to cannot
 * take the press first. The system back key is the dialog's own dismiss.
 *
 * The panel is a layer on the footer's hint bar ([DeclareLayerHints]): while
 * it is open the bar shows [hints], not the screen's underneath. A panel
 * that draws a hint row of its own passes an empty list so the two never show.
 *
 * The look and motion are Steam's modal panel (docs/SPEC.md 7k, "Sheets"):
 * [title] in the heading role at the top, the page behind dimmed to the
 * theme's scrim strength (its window's own dim, so nothing is painted
 * outside the panel), the panel gliding in from a touch smaller and
 * transparent over [Motion.PanelInMs], and, while rows remain below the
 * fold, its last [MoreFadeDp] fading out over a down arrow (DroidDeck's
 * AnchoredMenu, ui/SettingsWidgets.kt at 9310d19), so a long sheet says it
 * goes on. The fade is a layer only while there is more to scroll to.
 */
@Composable
fun MenuPanel(
    modifier: Modifier = Modifier,
    focusLabel: String = "Menu",
    hints: List<HintBinding> = PANEL_HINTS,
    title: String? = null,
    onPad: (PadPress) -> Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    GatePadInThisDialog()
    DeclareLayerHints(hints)
    ModalScrim()
    // Every modal shows and hides with its own cue (Steam's modal sounds, docs/SPEC.md "Interface sounds").
    androidx.compose.runtime.DisposableEffect(Unit) {
        EsDeNavigationSounds.play(UiSound.MODAL_SHOW)
        onDispose { EsDeNavigationSounds.play(UiSound.MODAL_HIDE) }
    }
    GamingMenuPanel(modifier, focusLabel, title, onPad, content)
}

/**
 * Dims everything behind the dialog this is drawn in to the theme's scrim
 * strength (Steam's modal scrim is 80 percent; the scrim role carries the
 * same): the window's own dim, so a panel that wraps its content paints
 * nothing outside itself. Outside a dialog it does nothing.
 */
@Composable
internal fun ModalScrim() {
    val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
    val strength = MenuTokens.Scrim.alpha
    androidx.compose.runtime.SideEffect { dialogWindow?.setDimAmount(strength) }
}

/**
 * Up or Down on a menu's cursor: ES-DE's menus stop at both ends
 * ([menuStep]); a move that happens plays the move cue, and a fresh press
 * at an end that goes nowhere plays the bump cue ([moveCue]).
 */
fun menuMove(index: Int, count: Int, press: PadPress): Int {
    val next = gamingMenuMove(index, count, press)
    moveCue(next != index, press.repeat)
    return next
}

/**
 * The one sound rule for a cursor step (docs/SPEC.md "Interface sounds"): [moved], the move cue;
 * not moved, the bump cue (Steam's "a press that went nowhere"), but only for a fresh press, so a
 * direction held against an end does not keep bumping.
 */
fun moveCue(moved: Boolean, repeat: Boolean) {
    when {
        moved -> EsDeNavigationSounds.play(UiSound.MOVE)
        !repeat -> EsDeNavigationSounds.play(UiSound.BUMP)
    }
}
