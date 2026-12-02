package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

/** The running-app row, with host-specific artwork and actions. */
@Composable
fun GamingRunningAppRow(
    title: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    leading: @Composable () -> Unit = {},
    supporting: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val input = if (selected == null) {
        Modifier.onPad { press ->
            if (press.action != GamepadAction.A) return@onPad false
            onOpen()
            true
        }.onFocusChanged { focused = it.isFocused }.focusable()
    } else Modifier
    Row(
        modifier = modifier.fillMaxWidth().then(input).clip(MenuTokens.RowShape)
            .background(if (selected ?: focused) MenuTokens.SurfaceSelected else MenuTokens.Surface)
            .padRow(onClick = onOpen).heightIn(min = MenuTokens.RowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            supporting()
        }
        actions()
    }
}
