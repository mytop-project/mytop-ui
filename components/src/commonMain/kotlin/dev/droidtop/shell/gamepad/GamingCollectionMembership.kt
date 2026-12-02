package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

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
                items(rows, key = { "collection:${it.id}" }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(
                                value = row.containsGame,
                                enabled = !saving && !loading && onRetry == null,
                                role = Role.Switch,
                                onValueChange = { onToggle(row) },
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(row.name, Modifier.weight(1f))
                        ShellSwitch(row.containsGame)
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = !saving, onClick = onClose) { Text("Close") } },
        dismissButton = {
            if (onRetry != null) TextButton(enabled = !saving && !loading, onClick = onRetry) { Text("Retry") }
        },
    )
}
