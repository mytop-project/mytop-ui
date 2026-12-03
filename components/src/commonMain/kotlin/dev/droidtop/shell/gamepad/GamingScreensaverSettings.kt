package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.library.settings.ScreensaverContent
import dev.droidtop.library.settings.ScreensaverLook
import dev.droidtop.library.settings.ScreensaverMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamingScreensaverSettings(
    mode: ScreensaverMode,
    look: ScreensaverLook,
    saving: Boolean,
    onMode: (ScreensaverMode) -> Unit,
    onLook: (ScreensaverLook) -> Unit,
    showHeading: Boolean = true,
    firstControl: Modifier = Modifier,
    status: @Composable () -> Unit,
) {
    if (showHeading) Text("Screensaver", style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
        for ((index, choice) in ScreensaverMode.entries.withIndex()) {
            ShellChip(
                choice.label,
                modifier = if (index == 0) firstControl else Modifier,
                on = mode == choice,
                enabled = !saving,
                retainFocusWhenDisabled = true,
                onClick = { onMode(choice) },
            )
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
        for (content in ScreensaverContent.entries) {
            ShellChip(
                content.label,
                on = look.content == content,
                enabled = !saving,
                retainFocusWhenDisabled = true,
            ) {
                onLook(look.copy(content = content))
            }
        }
        ShellChip("Dim", on = look.dim, enabled = !saving, retainFocusWhenDisabled = true) {
            onLook(look.copy(dim = !look.dim))
        }
        ShellChip("Show game name", on = look.showName, enabled = !saving, retainFocusWhenDisabled = true) {
            onLook(look.copy(showName = !look.showName))
        }
    }
    status()
}
