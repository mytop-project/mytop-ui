package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space

/** The theme selection controls. The host provides access to its theme files. */
@Composable
fun GamingThemeSelection(
    selectedTheme: String?,
    bundledThemes: Map<String, String>,
    busy: Boolean,
    onSelectTheme: (String) -> Unit,
    onPickTheme: () -> Unit,
    onUseDefault: () -> Unit,
    status: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        Text("Gaming Mode theme", style = MaterialTheme.typography.titleMedium)
        val selectedLabel = selectedTheme?.let { bundledThemes[it] ?: it }
        Text(selectedLabel ?: "Default appearance", style = MaterialTheme.typography.bodySmall)
        for ((id, label) in bundledThemes) {
            ShellChip(label, on = id == selectedTheme, enabled = !busy && id != selectedTheme) {
                onSelectTheme(id)
            }
        }
        ShellChip("Choose theme file…", enabled = !busy, onClick = onPickTheme)
        if (selectedTheme != null) {
            ShellChip("Use default appearance", enabled = !busy, onClick = onUseDefault)
        }
        status()
    }
}
