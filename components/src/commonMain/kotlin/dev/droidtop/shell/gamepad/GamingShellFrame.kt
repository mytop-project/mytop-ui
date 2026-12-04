package dev.droidtop.shell.gamepad

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.LocalShellMenus
import dev.droidtop.shell.gamepad.input.ShellMenus
import dev.droidtop.ui.shared.Motion

/** Places the page, status and help row within the Gaming Mode window. */
@Composable
fun <Screen : Any> ColumnScope.GamingShellFrame(
    screenKey: Screen,
    focusAnchor: FocusRequester,
    helpOwner: HelpRowOwner,
    helpClaim: HelpRowClaim,
    helpSlot: EsDeHelpRowSlot?,
    helpRow: @Composable (Color) -> Unit,
    status: @Composable (Modifier) -> Unit,
    animateScreenChanges: Boolean = true,
    themedHelpRow: (@Composable () -> Unit)? = null,
    menus: ShellMenus? = LocalShellMenus.current,
    shoulderStrips: ShoulderStripRegistry? = LocalShoulderStrips.current,
    screen: @Composable (Screen) -> Unit,
) {
    val portrait = LocalShellWindow.current.portrait
    Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
        // Keep shell-level pad actions available before any page has focus.
        Spacer(Modifier.size(0.dp).focusRequester(focusAnchor).focusable())
        CompositionLocalProvider(
            LocalHelpRowOwner provides helpOwner,
            LocalShellMenus provides menus,
            LocalShoulderStrips provides shoulderStrips,
        ) {
            if (animateScreenChanges) {
                Crossfade(
                    targetState = screenKey,
                    animationSpec = Motion.screen(),
                    label = "shell screen",
                    modifier = Modifier.fillMaxSize(),
                ) { key ->
                    Box(Modifier.fillMaxSize().blockGamingPageInput(key != screenKey)) {
                        screen(key)
                    }
                }
            } else {
                screen(screenKey)
            }
        }
        status(Modifier.align(Alignment.TopEnd))
        if (helpOwner == HelpRowOwner.THEME) themedHelpRow?.invoke()
        if (helpOwner == HelpRowOwner.SHELL && helpClaim == HelpRowClaim.THEME) {
            val slot = helpSlot ?: EsDeHelpRowSlot.esDeDefault(vertical = portrait)
            // Position the row relative to the anchor specified by the ES-DE theme.
            Box(
                modifier = Modifier.fillMaxWidth().layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val height = constraints.maxHeight
                    layout(constraints.maxWidth, height) {
                        val y = slot.posY * height - slot.originY * placeable.height
                        placeable.place(0, y.toInt().coerceIn(0, (height - placeable.height).coerceAtLeast(0)))
                    }
                },
            ) { helpRow(Color.Transparent) }
        }
    }
    if (helpOwner == HelpRowOwner.SHELL && helpClaim != HelpRowClaim.THEME) {
        helpRow(MenuTokens.HintBar)
    }
}

/** Keeps the page in composition behind the launch screen and blocks pointer input to it. */
@Composable
fun GamingLaunchOverlay(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        },
    ) { content() }
}
