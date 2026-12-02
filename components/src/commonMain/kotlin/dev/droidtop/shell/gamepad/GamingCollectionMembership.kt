package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

data class GamingCollectionMembership(val id: String, val name: String, val containsGame: Boolean)

@Composable
fun GamingCollectionMembershipDialog(
    rows: List<GamingCollectionMembership>,
    loading: Boolean,
    saving: Boolean,
    onClose: () -> Unit,
    onRetry: (() -> Unit)?,
    onToggle: (GamingCollectionMembership) -> Unit,
    status: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!saving) onClose() },
        title = { Text("Collections for this game") },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
                item(key = "status") {
                    status()
                    if (!loading && onRetry == null && rows.isEmpty()) Text("No collections yet.")
                }
                gamingCollectionMembershipRows(rows, enabled = !saving && !loading && onRetry == null, onToggle = onToggle)
            }
        },
        confirmButton = { TextButton(enabled = !saving, onClick = onClose) { Text("Close") } },
        dismissButton = {
            if (onRetry != null) TextButton(enabled = !saving && !loading, onClick = onRetry) { Text("Retry") }
        },
    )
}

/** The same membership controls work in the shell editor and in a dialog. */
fun LazyListScope.gamingCollectionMembershipRows(
    rows: List<GamingCollectionMembership>,
    enabled: Boolean = true,
    onToggle: (GamingCollectionMembership) -> Unit,
) {
    items(rows, key = { "collection:${it.id}" }) { row ->
        var focused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .onPad { press ->
                    if (!enabled || press.action != GamepadAction.A) return@onPad false
                    onToggle(row)
                    true
                }
                .onFocusChanged { focused = it.isFocused }
                .toggleable(
                    value = row.containsGame,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { onToggle(row) },
                )
                .selectionFrame(focused, Corners.Crisp, row = true)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(row.name, Modifier.weight(1f), color = MenuTokens.OnSurface)
            ShellSwitch(row.containsGame)
        }
    }
}
