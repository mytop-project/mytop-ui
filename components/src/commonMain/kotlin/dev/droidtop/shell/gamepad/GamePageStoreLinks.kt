package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.ShellChip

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
        reportedLinks.forEach { GamingDetailFactRow(gamingSourceLinkFact(it), useComposeFocus = true) }
        editableLinks.forEach { EditableStoreLink(it, canEdit) }
        if (onOpenPage != null) {
            GamingDetailFactRow(onOpenPage, onSelect = onOpenPage.onActivate, useComposeFocus = true)
            openStatus()
        }
        ShellChip("Link a store page…", enabled = canAdd, onClick = { onAdd("") })
        editStatus()
    }
    if (folderLinks.isNotEmpty()) item(key = "thread:folder-toggle") {
        ShellChip(
            if (showFolders) "Hide folder store links" else "Show folder store links",
            onClick = onToggleFolders,
        )
    }
    if (showFolders) items(folderLinks.entries.toList(), key = { "store-folder:${it.key}" }) { (folder, links) ->
        Column {
            GamingDetailFactRow(gamingSourceLinkFact("Game folder", value = folder).copy(path = true), useComposeFocus = true)
            folderActions(folder)
            ShellChip("Link a store page to this folder…", enabled = canEdit, onClick = { onAdd(folder) })
            links.forEach { EditableStoreLink(it, canEdit) }
        }
    }
}

@Composable
private fun EditableStoreLink(link: GamingEditableStoreLink, enabled: Boolean) {
    GamingDetailFactRow(gamingSourceLinkFact(link.label), useComposeFocus = true)
    ShellChip("Remove ${link.storeName} link…", enabled = enabled, onClick = link.onRemove)
}
