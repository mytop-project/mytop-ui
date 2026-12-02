package dev.droidtop.shell.gamepad.pc

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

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
    loading: @Composable (String) -> Unit,
    launchError: @Composable () -> Unit,
    runningError: @Composable () -> Unit,
) {
    if (checking) loading("Reading launch options…") else launchError()
    if (runningStatusUnavailable) {
        Text("Could not check whether the game is running.")
        runningError()
    }
    if (onRetry != null) TextButton(enabled = canRetry, onClick = onRetry) { Text("Retry game controls") }
    selectedFolder?.let { Text("Selected game folder: $it", style = MaterialTheme.typography.bodySmall) }
    preferredVersion?.let {
        Text("Using a different folder than preferred version $it.", style = MaterialTheme.typography.bodySmall)
    }
    if (onSetUpRunner != null) {
        TextButton(enabled = canSetUpRunner, onClick = onSetUpRunner) { Text("Set up Windows games…") }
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
        true -> Button(enabled = canQuit && !runningStatusUnavailable, onClick = onQuit) {
            Text(if (quitRequested) "Request quit again" else "Quit game")
        }
        false -> if (!runningStatusUnavailable) Text("This game is running. Quit it from the game or its launcher.")
        null -> Unit
    }
    result()
}
