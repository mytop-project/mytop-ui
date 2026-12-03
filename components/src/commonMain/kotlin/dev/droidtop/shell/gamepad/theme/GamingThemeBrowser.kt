package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ProgressLook
import dev.droidtop.shell.gamepad.ShellLoading
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.padRow
import kotlinx.coroutines.delay

/** The theme catalog surface. The host supplies catalog data, previews, and downloads. */
@Composable
fun <Entry> GamingThemeBrowser(
    title: String,
    loadingLabel: String,
    entries: List<Entry>,
    entryKey: (Entry) -> String,
    loading: Boolean,
    fetchStatus: String?,
    fetching: Boolean,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    offlineNotice: @Composable () -> Unit = {},
    footer: @Composable (Modifier) -> Unit,
    row: @Composable (Entry, Modifier) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    val emptyFocus = remember { FocusRequester() }
    LaunchedEffect(entries.isEmpty(), loading) {
        if (entries.isEmpty() && !loading) runCatching { emptyFocus.requestFocus() }
    }
    LaunchedEffect(entries) {
        if (entries.isEmpty()) return@LaunchedEffect
        repeat(10) {
            if (runCatching { firstFocus.requestFocus(FocusDirection.Enter) }.getOrDefault(false)) return@LaunchedEffect
            delay(50)
        }
    }
    Box(modifier.fillMaxSize().onPad { press ->
        if (press.action == GamepadAction.B) {
            onDismiss()
            true
        } else false
    }) {
        Column(Modifier.fillMaxSize().padding(horizontal = LocalShellWindow.current.edgePadding, vertical = 24.dp)) {
            Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(16.dp))
            offlineNotice()
            if (entries.isNotEmpty() && fetchStatus != null) {
                ThemeFetchStatus(fetchStatus, fetching, Modifier.padding(bottom = 8.dp))
            }
            when {
                loading -> Text(loadingLabel, color = MenuTokens.OnSurfaceMuted)
                entries.isEmpty() -> Column(
                    Modifier.focusRequester(emptyFocus)
                        .onPad { press ->
                            if (onRetry != null && press.action == GamepadAction.A) {
                                onRetry()
                                true
                            } else false
                        }
                        .focusable()
                        .padRow(enabled = onRetry != null) { onRetry?.invoke() },
                ) {
                    ThemeFetchStatus(fetchStatus ?: "Fetching the theme list…", fetching)
                }
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = MenuTokens.HintBarRoom),
                ) {
                    itemsIndexed(entries, key = { _, entry -> entryKey(entry) }) { index, entry ->
                        row(entry, if (index == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    }
                }
            }
        }
        footer(Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ThemeFetchStatus(text: String, fetching: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (fetching) {
            ShellLoading(Modifier.width(ProgressLook.InlineLoadingWidth))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = MenuTokens.OnSurfaceMuted)
    }
}
