package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.droidtop.shell.gamepad.input.GatePadInThisDialog
import dev.droidtop.shell.gamepad.input.HideSystemBarsInThisDialog
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound

@Composable
fun SidePanelFrame(
    edge: PanelEdge,
    onDismiss: () -> Unit,
    panelWidth: (screen: Dp) -> Dp = { it },
    bottomMaxHeight: Float = 0.72f,
    floatMargin: Dp = 0.dp,
    scrim: Color = MenuTokens.PanelVeil,
    topInset: Dp = 0.dp,
    footer: (@Composable (close: () -> Unit) -> Unit)? = null,
    content: @Composable (width: Dp, close: () -> Unit) -> Unit,
) {
    GamingSidePanelFrame(
        edge = edge,
        onDismiss = onDismiss,
        panelWidth = panelWidth,
        bottomMaxHeight = bottomMaxHeight,
        floatMargin = floatMargin,
        scrim = scrim,
        topInset = topInset,
        footer = footer,
        dialog = { close, panel -> AndroidSidePanelDialog(close, panel) },
        onPanelOpened = { EsDeNavigationSounds.play(UiSound.PANEL_OPEN) },
        onPanelClosed = { EsDeNavigationSounds.play(UiSound.PANEL_CLOSE) },
        content = content,
    )
}

@Composable
fun AndroidSidePanelDialog(close: () -> Unit, panel: @Composable () -> Unit) {
    ShellDialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GatePadInThisDialog()
        HideSystemBarsInThisDialog()
        CompositionLocalProvider(LocalShellWindow provides currentShellWindow()) { panel() }
    }
}
