package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.droidtop.shell.gamepad.GamingDetailFactRow

/** Versions tab layout for launchers with selectable versions and local folder management. */
fun <Folder> LazyListScope.gamingPageVersions(
    versions: List<GamingPageFact<*>>,
    folders: List<Folder>,
    folderKey: (Folder) -> String,
    updates: List<GamingPageFact<*>>,
    versionStatus: @Composable () -> Unit = {},
    folderStatus: @Composable () -> Unit = {},
    updateStatus: @Composable () -> Unit = {},
    folderControls: @Composable (Folder) -> Unit,
) {
    if (versions.isNotEmpty()) {
        item(key = "versions:heading") {
            Text("Versions", style = MaterialTheme.typography.titleMedium)
            versionStatus()
        }
        val keys = gamingFactRowKeys("versions:preference", versions)
        itemsIndexed(versions, key = { index, _ -> keys[index] }) { _, fact ->
            GamingDetailFactRow(fact, onSelect = fact.onActivate, useComposeFocus = true)
        }
    }
    if (folders.isNotEmpty()) {
        item(key = "versions:folders") {
            Text("Local folders", style = MaterialTheme.typography.titleMedium)
            folderStatus()
        }
        items(folders, key = { "local-folder:${folderKey(it)}" }) { folderControls(it) }
    }
    if (updates.isNotEmpty()) {
        item(key = "versions:updates") {
            Text("Updates found", style = MaterialTheme.typography.titleMedium)
            Text("Get the update from its source, then add the updated game folder.")
            updateStatus()
        }
        val keys = gamingFactRowKeys("versions:available", updates)
        itemsIndexed(updates, key = { index, _ -> keys[index] }) { _, fact ->
            GamingDetailFactRow(fact, onSelect = fact.onActivate, useComposeFocus = true)
        }
    }
    if (versions.isEmpty() && folders.isEmpty() && updates.isEmpty()) {
        item(key = "empty:${PageTab.VERSIONS.name}") { GamingEmptyPageTab(PageTab.VERSIONS) }
    }
}
