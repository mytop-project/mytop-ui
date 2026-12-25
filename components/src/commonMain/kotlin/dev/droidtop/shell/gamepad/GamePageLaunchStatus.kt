package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.settings.GamingQuitPrompt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.droidtop.shell.gamepad.GamingLoadingStatus
import dev.droidtop.shell.gamepad.gameDetailWords
import dev.droidtop.shell.gamepad.ShellChip

@Composable
fun GamingPageLaunchStatus(
    checking: Boolean,
    runningStatusUnavailable: Boolean,
    selectedFolder: String?,
    preferredVersion: String?,
    canRetry: Boolean,
    canSetUpRunner: Boolean,
    onRetry: (() -> Unit)?,
    onSetUpRunner: (() -> Unit)?,
    launchError: @Composable () -> Unit,
    runningError: @Composable () -> Unit,
) {
    if (checking) GamingLoadingStatus("Reading launch options…") else launchError()
    if (runningStatusUnavailable) {
        Text(gameDetailWords().runningUnknown)
        runningError()
    }
    if (onRetry != null) ShellChip("Retry game controls", enabled = canRetry, onClick = onRetry)
    selectedFolder?.let { Text("Selected game folder: $it", style = MaterialTheme.typography.bodySmall) }
    preferredVersion?.let {
        Text("Using a different folder than preferred version $it.", style = MaterialTheme.typography.bodySmall)
    }
    if (onSetUpRunner != null) {
        ShellChip("Set up Windows games…", enabled = canSetUpRunner, onClick = onSetUpRunner)
    }
}

@Composable
fun GamingPageRunningStatus(
    runningQuittable: Boolean?,
    runningStatusUnavailable: Boolean,
    quitRequested: Boolean,
    canQuit: Boolean,
    onQuit: () -> Unit,
    result: @Composable () -> Unit,
) {
    when (runningQuittable) {
        true -> ShellChip(
            if (quitRequested) GamingQuitPrompt.ACTION_AGAIN else "Quit game",
            enabled = canQuit && !runningStatusUnavailable,
            onClick = onQuit,
        )
        false -> if (!runningStatusUnavailable) Text("This game is running. ${GamingQuitPrompt.EXTERNAL}")
        null -> Unit
    }
    result()
}
