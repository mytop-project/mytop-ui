package dev.droidtop.ui.shared.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.MenuTokens

private val WindowListMinimum = 200.dp

/** Keep the window list beside the controls only when roughly one window button fits. */
fun windowsFitBeside(barWidth: Dp, controlsWidth: Dp): Boolean =
    barWidth - controlsWidth >= WindowListMinimum

/** A compact taskbar control. The host supplies its current input target height. */
@Composable
fun TaskbarControl(
    minimumHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.padding(horizontal = 3.dp).heightIn(min = minimumHeight),
        shape = MenuTokens.RowShape,
        color = MenuTokens.Card,
        contentColor = MenuTokens.OnSurface,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
