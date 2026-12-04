package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.TouchHintBar

/**
 * A hint row built from [HintBinding]s: [TouchHintBar] over exactly the
 * actions that are bound on this screen right now, with the same
 * background/modifier shape every other row uses. The shell's own footer
 * ([ButtonHintFooter] in GamepadShell), the Quick Menu's Notifications
 * row, the Launcher's games row and the settings-host rows all draw
 * through this one component, so "only what dispatches" is decided once
 * instead of re-decided per screen.
 */
@Composable
fun HintRow(
    bindings: List<HintBinding>,
    modifier: Modifier = Modifier,
    background: Color = MenuTokens.HintBar,
) {
    TouchHintBar(
        hints = rememberHintList(bindings),
        modifier = modifier,
        background = background,
    )
}

/**
 * Makes the `Dialog` this is called from a layer of its own on the hint bar:
 * while it is composed, the footer shows [bindings] (the panel's own A and B)
 * instead of the screen's underneath. An empty [bindings] hides the bar for a
 * layer that draws its own. Called once per modal surface, by [MenuPanel].
 * [menusReachable] keeps the Start and R2 menu pills on the bar, for a layer
 * that answers those two presses itself (the PC game page).
 */
@Composable
fun DeclareLayerHints(bindings: List<HintBinding>, menusReachable: Boolean = false) {
    val host = LocalFocusedHints.current ?: return
    val token = remember { Any() }
    val window = androidx.compose.ui.platform.LocalView.current.rootView
    SideEffect { host.pushLayer(token, bindings, menusReachable, window) }
    DisposableEffect(host, token) { onDispose { host.popLayer(token) } }
}

/**
 * The shell's footer: the focused element's declared hints, or [fallback]
 * (what the screen means by a press when nothing declares), then the
 * [trailing] ones that hold everywhere. The ONE hint row of a screen the
 * shell draws; the declared list is read here, inside
 * this composable, so a change in it recomposes only the row.
 */
@Composable
fun FocusedHintRow(
    fallback: List<HintBinding>,
    modifier: Modifier = Modifier,
    background: Color = MenuTokens.HintBar,
    // The shell's two menu pills ([ShellMenuHints]): what the shell means on
    // every screen, so a declaration names only what is the focused
    // element's own.
    leading: List<HintBinding> = emptyList(),
    trailing: List<HintBinding> = emptyList(),
) {
    val host = LocalFocusedHints.current
    HintRow(
        bindings = footerBindings(
            layer = host?.layerBindings,
            layerMenus = host?.layerMenus == true,
            declared = host?.bindings,
            fallback = fallback,
            leading = leading,
            trailing = trailing,
        ),
        modifier = modifier,
        background = background,
    )
}
