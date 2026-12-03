package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.pressableRow
import dev.droidtop.shell.gamepad.requestFocusWhenAttached
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space

/** Keeps repeated requests for the same theme from running concurrently. */
class GamingThemeOperations<Key> {
    private val active = mutableStateMapOf<Key, Unit>()

    fun isRunning(key: Key): Boolean = key in active

    suspend fun run(key: Key, action: suspend () -> Unit) {
        if (isRunning(key)) return
        active[key] = Unit
        try {
            action()
        } finally {
            active.remove(key)
        }
    }
}

/** The theme selection controls. The host provides access to its theme files. */
@Composable
fun GamingThemeSelection(
    selectedTheme: String?,
    bundledThemes: Map<String, String>,
    busy: Boolean,
    onSelectTheme: (String) -> Unit,
    onPickTheme: () -> Unit,
    onUseDefault: () -> Unit,
    selectedThemeLabel: String? = null,
    status: @Composable () -> Unit,
) {
    val pickerFocus = remember { FocusRequester() }
    var defaultFocused by remember { mutableStateOf(false) }
    var returnToPicker by remember { mutableStateOf(false) }
    LaunchedEffect(selectedTheme, busy, returnToPicker) {
        if (!busy && selectedTheme == null && returnToPicker) {
            requestFocusWhenAttached(pickerFocus, "Choose theme file")
            returnToPicker = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        Text("Gaming Mode theme", style = MaterialTheme.typography.titleMedium)
        val selectedLabel = selectedTheme?.let { selectedThemeLabel ?: bundledThemes[it] ?: it }
        Text(selectedLabel ?: "Default appearance", style = MaterialTheme.typography.bodySmall)
        for ((id, label) in bundledThemes) {
            GamingThemeRow(
                name = label,
                status = if (id == selectedTheme) "Selected" else "Bundled theme",
                enabled = !busy && id != selectedTheme,
                retainFocusWhenDisabled = true,
                onChoose = { onSelectTheme(id) },
            )
        }
        ShellChip(
            "Choose theme file…",
            modifier = Modifier.focusRequester(pickerFocus),
            enabled = !busy,
            retainFocusWhenDisabled = true,
            onClick = onPickTheme,
        )
        if (selectedTheme != null) {
            ShellChip(
                "Use default appearance",
                modifier = Modifier.onFocusChanged { defaultFocused = it.isFocused },
                enabled = !busy,
                retainFocusWhenDisabled = true,
                onClick = {
                    returnToPicker = defaultFocused
                    onUseDefault()
                },
            )
        }
        status()
    }
}

/** A theme entry with optional artwork and metadata supplied by the host. */
@Composable
fun GamingThemeRow(
    name: String,
    status: String,
    modifier: Modifier = Modifier,
    byline: String? = null,
    warning: String? = null,
    enabled: Boolean = true,
    retainFocusWhenDisabled: Boolean = false,
    image: (@Composable (Modifier) -> Unit)? = null,
    onChoose: () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth()
            .pressableRow(
                onClick = onChoose,
                shape = RoundedCornerShape(12.dp),
                rest = MenuTokens.Card,
                enabled = enabled,
                retainFocusWhenDisabled = retainFocusWhenDisabled,
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        image?.invoke(Modifier.width(140.dp).height(90.dp).clip(RoundedCornerShape(8.dp)))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium)
                warning?.let { Text(it, color = MenuTokens.NoticeDanger, style = MaterialTheme.typography.labelSmall) }
            }
            byline?.takeIf(String::isNotBlank)?.let {
                Text(it, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodySmall)
            }
            Text(status, color = MenuTokens.Accent, style = MaterialTheme.typography.bodySmall)
        }
    }
}
