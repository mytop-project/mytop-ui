package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection

/** Places a menu and its outside-tap target inside a full-size host overlay. */
@Composable
fun GamingAnchoredMenuLayout(
    anchor: AnchorRect,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val edgePadding = LocalShellWindow.current.edgePadding
    val marginPx = with(density) { edgePadding.roundToPx() }
    val gapPx = with(density) { GamingAnchoredMenuSize.gap.roundToPx() }
    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}.padRow(silent = true) { onDismiss() })
        Layout(modifier = Modifier.fillMaxSize(), content = { Box { content() } }) { measurables, constraints ->
            val panel = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
            val position = anchoredMenuPosition(
                anchor = anchor,
                panelWidth = panel.width,
                panelHeight = panel.height,
                windowWidth = constraints.maxWidth,
                windowHeight = constraints.maxHeight,
                margin = marginPx,
                gap = gapPx,
                rtl = layoutDirection == LayoutDirection.Rtl,
            )
            layout(constraints.maxWidth, constraints.maxHeight) { panel.place(position) }
        }
    }
}
