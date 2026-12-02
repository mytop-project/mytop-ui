package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.Space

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
        TextButton(enabled = enabled, onClick = onOpen) { Text("Open folder") }
        TextButton(enabled = enabled, onClick = onRescan) { Text("Rescan folder") }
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
    Box {
        TextButton(enabled = enabled, onClick = { expanded = true }) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (expanded) menuContent()
            choices.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    enabled = enabled && id != selected,
                    onClick = {
                        expanded = false
                        onChoose(id)
                    },
                )
            }
        }
    }
}

private fun String.folderKindLabel() = replaceFirstChar { it.uppercase() }
