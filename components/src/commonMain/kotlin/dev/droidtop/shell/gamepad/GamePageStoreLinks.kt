package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import dev.droidtop.shell.gamepad.GamingDetailFactRow

data class GamingEditableStoreLink(
    val label: String,
    val storeName: String,
    val onRemove: () -> Unit,
)

fun LazyListScope.gamingPageStoreLinks(
    reportedLinks: List<String>,
    editableLinks: List<GamingEditableStoreLink>,
    folderLinks: Map<String, List<GamingEditableStoreLink>>,
    showFolders: Boolean,
    canAdd: Boolean,
    canEdit: Boolean,
    onOpenPage: GamingPageFact<*>?,
    onToggleFolders: () -> Unit,
    onAdd: (String) -> Unit,
    openStatus: @Composable () -> Unit,
    editStatus: @Composable () -> Unit,
    folderActions: @Composable (String) -> Unit,
) {
    item(key = "thread:store-links") {
        Text("Store links", style = MaterialTheme.typography.titleMedium)
        reportedLinks.forEach { GamingDetailFactRow(gamingSourceLinkFact(it)) }
        editableLinks.forEach { EditableStoreLink(it, canEdit) }
        if (onOpenPage != null) {
            GamingDetailFactRow(onOpenPage, onSelect = onOpenPage.onActivate, useComposeFocus = true)
            openStatus()
        }
        TextButton(enabled = canAdd, onClick = { onAdd("") }) { Text("Link a store page…") }
        editStatus()
    }
    if (folderLinks.isNotEmpty()) item(key = "thread:folder-toggle") {
        TextButton(onClick = onToggleFolders) {
            Text(if (showFolders) "Hide folder store links" else "Show folder store links")
        }
    }
    if (showFolders) items(folderLinks.entries.toList(), key = { "store-folder:${it.key}" }) { (folder, links) ->
        Column {
            Text(folder)
            folderActions(folder)
            TextButton(enabled = canEdit, onClick = { onAdd(folder) }) { Text("Link a store page to this folder…") }
            links.forEach { EditableStoreLink(it, canEdit) }
        }
    }
}

@Composable
private fun EditableStoreLink(link: GamingEditableStoreLink, enabled: Boolean) {
    GamingDetailFactRow(gamingSourceLinkFact(link.label))
    TextButton(enabled = enabled, onClick = link.onRemove) { Text("Remove ${link.storeName} link…") }
}
