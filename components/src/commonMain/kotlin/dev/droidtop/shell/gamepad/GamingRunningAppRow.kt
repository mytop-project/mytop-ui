package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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

/** Scrollable Quick Menu pane for running apps and games. */
@Composable
fun GamingRunningAppsPane(
    empty: Boolean,
    modifier: Modifier = Modifier,
    loadingLabel: String? = null,
    emptyLabel: String = "Nothing running",
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(MenuTokens.RowSpacing),
    ) {
        val status = loadingLabel ?: emptyLabel.takeIf { empty }
        if (status != null) {
            Text(status, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
        }
        content()
    }
}

/** The running-app row, with host-specific artwork and actions. */
@Composable
fun GamingRunningAppRow(
    title: String,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    leading: @Composable () -> Unit = {},
    subtitle: String? = null,
    supporting: @Composable () -> Unit = {},
    openLabel: String? = null,
    closeLabel: String = "Close",
    closeEnabled: Boolean = true,
    onClose: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val input = if (selected == null) {
        Modifier.onPad { press ->
            if (press.action != GamepadAction.A || onOpen == null) return@onPad false
            onOpen()
            true
        }.onFocusChanged { focused = it.isFocused }.focusable(enabled = onOpen != null || onClose != null)
    } else Modifier
    val closeInput = if (selected == null && onClose != null) Modifier.onPad(preview = true) { press ->
        if (press.action != GamepadAction.X) return@onPad false
        if (closeEnabled) onClose()
        true
    } else Modifier
    Row(
        modifier = modifier.fillMaxWidth().then(closeInput).then(input).clip(MenuTokens.RowShape)
            .background(if (selected ?: focused) MenuTokens.SurfaceSelected else MenuTokens.Surface)
            .then(if (onOpen != null) Modifier.padRow(onClickLabel = openLabel, onClick = onOpen) else Modifier)
            .heightIn(min = MenuTokens.RowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            if (subtitle != null) {
                Text(subtitle, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            supporting()
        }
        actions()
        if (onClose != null) {
            GamingRunningAppAction(
                closeLabel,
                selected = selected?.let { false },
                enabled = closeEnabled,
                onClick = onClose,
            )
        }
    }
}

@Composable
fun GamingRunningAppAction(
    label: String,
    selected: Boolean? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val selfFocused = selected == null
    val highlighted = selected ?: focused
    val input = if (selfFocused && enabled) {
        Modifier.onPad { press ->
            if (press.action != GamepadAction.A) return@onPad false
            onClick()
            true
        }.onFocusChanged { focused = it.isFocused }.focusable()
    } else Modifier
    Box(
        modifier = modifier.then(input).padding(horizontal = 4.dp).clip(Corners.Crisp)
            .background(if (highlighted) MenuTokens.Selected else MenuTokens.CardInset)
            .padRow(enabled = enabled, onClick = onClick)
            .heightIn(min = 48.dp).widthIn(min = 64.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val ink = when {
            !enabled -> MenuTokens.OnSurfaceDisabled
            highlighted -> MenuTokens.OnSelected
            else -> MenuTokens.OnSurface
        }
        Text(label, color = ink, style = MaterialTheme.typography.labelMedium)
    }
}
