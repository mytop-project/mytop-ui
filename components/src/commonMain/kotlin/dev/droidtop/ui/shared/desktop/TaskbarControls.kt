package dev.droidtop.ui.shared.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.MenuTokens

private val WindowListMinimum = 200.dp

/** Keep the window list beside the controls only when roughly one window button fits. */
fun windowsFitBeside(barWidth: Dp, controlsWidth: Dp): Boolean =
    barWidth - controlsWidth >= WindowListMinimum

/** Flat desktop panel chrome, not a Gaming card. The host supplies its current
 * input target size; keep the entire target clickable even when its content is small.
 */
@Composable
fun TaskbarControl(
    minimumHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.widthIn(min = minimumHeight).heightIn(min = minimumHeight),
        shape = RectangleShape,
        color = Color.Transparent,
        contentColor = MenuTokens.OnSurface,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}
