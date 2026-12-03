package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

data class GamingCollectionMembership(val id: String, val name: String, val containsGame: Boolean)

/** The Gaming Mode membership editor, with host-supplied reads, writes, and additional actions. */
@Composable
fun GamingCollectionMembershipEditor(
    title: String,
    gameTitle: String,
    rows: List<GamingCollectionMembership>,
    onToggle: (GamingCollectionMembership) -> Unit,
    onClose: () -> Unit,
    background: Modifier = Modifier.gamingThemeGround(),
    enabled: Boolean = true,
    canClose: Boolean = true,
    status: @Composable () -> Unit = {},
    createCollection: ((String, () -> Unit) -> Unit)? = null,
    nameField: @Composable (String, (String) -> Unit, Boolean) -> Unit = { name, change, editable ->
        OutlinedTextField(
            value = name,
            onValueChange = change,
            label = { Text("Collection name") },
            enabled = editable,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    },
    additionalRows: LazyListScope.() -> Unit = {},
) {
    var draft by remember { mutableStateOf<String?>(null) }
    val back = remember { FocusRequester() }
    var initialFocusPlaced by remember { mutableStateOf(false) }
    LaunchedEffect(back, canClose) {
        if (canClose && !initialFocusPlaced) {
            initialFocusPlaced = requestFocusWhenAttached(back, "Collections Back")
        }
    }
    Column(
        Modifier.fillMaxSize().then(background)
            .padding(horizontal = LocalShellWindow.current.edgePadding, vertical = 32.dp)
            .onPad { press ->
                when (press.action) {
                    GamepadAction.B, GamepadAction.BACK -> {
                        if (canClose) onClose()
                        true
                    }
                    else -> false
                }
            },
    ) {
        Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.headlineSmall)
        Text(
            gameTitle,
            color = MenuTokens.OnSurfaceMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(bottom = MenuTokens.HintBarRoom),
        ) {
            item(key = "status") { status() }
            gamingCollectionMembershipRows(rows, enabled, onToggle)
            additionalRows()
            if (createCollection != null) item(key = "new-collection") {
                val name = draft
                if (name == null) {
                    ShellChip(
                        "+ New collection",
                        enabled = enabled,
                        retainFocusWhenDisabled = true,
                        onClick = { draft = "" },
                    )
                } else {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        nameField(name, { draft = it }, enabled)
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShellChip(
                                "Create",
                                primary = true,
                                enabled = enabled && name.isNotBlank(),
                                retainFocusWhenDisabled = true,
                                onClick = { createCollection(name.trim()) { draft = null } },
                            )
                            ShellChip("Cancel", enabled = canClose, onClick = { draft = null })
                        }
                    }
                }
            }
        }
        ShellChip(
            "Back",
            modifier = Modifier.padding(top = 16.dp).focusRequester(back),
            enabled = canClose,
            onClick = onClose,
        )
    }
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
                .focusable(enabled = enabled || focused)
                .focusProperties { canFocus = false }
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
