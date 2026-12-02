package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

private val folderKinds = listOf("game", "mod", "patch", "translation")
private val defaultLanguages = mapOf("" to "Unspecified", "mtl" to "Machine translated")

/** Versions tab controls for a library adapter that can edit local folders. */
@Composable
fun GamingPageFolderControls(
    path: String,
    version: String?,
    kind: String,
    language: String,
    baseVersion: String?,
    baseVersions: List<String>,
    enabled: Boolean,
    languages: Map<String, String>?,
    loadLanguages: suspend () -> Unit,
    onKind: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onBaseVersion: (String) -> Unit,
    folderActions: @Composable () -> Unit,
    languageStatus: @Composable () -> Unit,
) {
    Column {
        Text(path)
        version?.takeIf(String::isNotBlank)?.let {
            Text("Version: $it", style = MaterialTheme.typography.bodySmall)
        }
        folderActions()
        FolderSetting(
            label = "Folder type: ${kind.folderKindLabel()}",
            enabled = enabled,
            selected = kind,
            choices = folderKinds.map { it to it.folderKindLabel() },
            onChoose = onKind,
        )
        val languageLabel = languages?.get(language) ?: defaultLanguages[language] ?: language
        FolderSetting(
            label = "Language: $languageLabel",
            enabled = enabled,
            selected = language,
            choices = languages?.let { defaultLanguages.toList() + it.toList().sortedBy { (_, label) -> label } }.orEmpty(),
            onChoose = onLanguage,
        ) {
            LaunchedEffect(Unit) { loadLanguages() }
            if (languages == null) languageStatus()
        }
        if (kind in folderKinds.drop(1)) {
            Text(baseVersion?.let { "Base version: $it" } ?: "No base version linked")
            FolderSetting(
                label = "Change base version…",
                enabled = enabled && (baseVersions.isNotEmpty() || baseVersion != null),
                selected = null,
                choices = listOf("" to "Unlink base version") + baseVersions.map { it to it },
                onChoose = onBaseVersion,
            )
        }
    }
}

@Composable
fun GamingPageFolderActions(
    enabled: Boolean,
    onOpen: () -> Unit,
    onRescan: () -> Unit,
    status: @Composable () -> Unit = {},
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
        ShellChip("Open folder", enabled = enabled, onClick = onOpen)
        ShellChip("Rescan folder", enabled = enabled, onClick = onRescan)
    }
    status()
}

@Composable
private fun FolderSetting(
    label: String,
    enabled: Boolean,
    selected: String?,
    choices: List<Pair<String, String>>,
    onChoose: (String) -> Unit,
    menuContent: @Composable () -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val firstChoiceFocus = remember { FocusRequester() }
    val firstEnabledIndex = if (enabled) choices.indexOfFirst { it.first != selected } else -1
    LaunchedEffect(expanded, firstEnabledIndex) {
        if (expanded && firstEnabledIndex >= 0) {
            requestFocusWhenAttached(firstChoiceFocus, label)
        }
    }
    Box {
        ShellChip(label, enabled = enabled, onClick = { expanded = true })
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.onPad { press ->
                if (press.action != GamepadAction.B && press.action != GamepadAction.BACK) return@onPad false
                expanded = false
                true
            },
        ) {
            if (expanded) menuContent()
            choices.forEachIndexed { index, (id, name) ->
                val available = enabled && id != selected
                val select = {
                    expanded = false
                    onChoose(id)
                }
                val focusModifier = if (index == firstEnabledIndex) Modifier.focusRequester(firstChoiceFocus) else Modifier
                DropdownMenuItem(
                    text = { Text(name) },
                    enabled = available,
                    modifier = focusModifier.onPad { press ->
                        if (!available || press.action != GamepadAction.A) return@onPad false
                        select()
                        true
                    },
                    onClick = select,
                )
            }
        }
    }
}

private fun String.folderKindLabel() = replaceFirstChar { it.uppercase() }
