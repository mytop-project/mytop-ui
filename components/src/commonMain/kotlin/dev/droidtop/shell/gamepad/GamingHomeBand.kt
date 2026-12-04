package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.STATUS_INSET
import dev.droidtop.shell.gamepad.Space

internal val HOME_BAND_HEIGHT = 48.dp

@Composable
fun GamingHomeBand(
    modifier: Modifier = Modifier,
    identity: @Composable BoxScope.() -> Unit = {},
    status: @Composable RowScope.() -> Unit,
) {
    val window = LocalShellWindow.current
    Box(
        modifier.fillMaxWidth()
            .heightIn(min = HOME_BAND_HEIGHT)
            .focusProperties { canFocus = false }
            .background(Brush.verticalGradient(0f to MenuTokens.Ground.copy(alpha = 0.6f), 1f to Color.Transparent)),
    ) {
        identity()
        Row(
            modifier = Modifier.align(Alignment.CenterEnd).padding(horizontal = window.edgePadding, vertical = STATUS_INSET),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Xs),
            content = status,
        )
    }
}
