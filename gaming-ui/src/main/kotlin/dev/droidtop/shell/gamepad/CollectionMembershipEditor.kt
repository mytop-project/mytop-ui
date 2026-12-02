package dev.droidtop.shell.gamepad

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.droidtop.library.Library
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.consoles.CollectionEntity
import dev.droidtop.library.stores.StoreCollections
import kotlinx.coroutines.launch

/**
 * Real per-game collection membership editor -- droidtop's own real UI
 * for the custom-collections data layer (`CollectionEntity`/
 * `CollectionMemberEntity`, see `RomDatabase.kt`'s own doc comments),
 * droidtop's equivalent of real ES-DE's `toggleGameInCollection` (no
 * dedicated real ES-DE GUI screen for this specifically -- it's normally
 * a context-menu toggle per collection there too, same real shape this
 * screen gives it). Lists every real custom collection with its current
 * membership state for [entry], toggle on tap/A, plus a real "create new
 * collection" row that reveals an inline name field and creates +
 * immediately joins the new collection in one real action.
 */
@Composable
internal fun CollectionMembershipEditor(entry: LibraryEntry, library: Library, onDismiss: () -> Unit) {
    // The system back key; the pad's B is the onPad handler below.
    androidx.activity.compose.BackHandler { onDismiss() }
    val scope = rememberCoroutineScope()
    var collections by remember { mutableStateOf<List<CollectionEntity>>(emptyList()) }
    var membership by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loaded by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var creatingNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    LaunchedEffect(reloadToken) {
        collections = library.getCollections()
        membership = collections.filter { library.isCollectionMember(it.id, entry) }.map { it.id }.toSet()
        loaded = true
    }

    GamingCollectionMembershipEditor(
        title = stringResource(R.string.collections_title),
        gameTitle = entry.title,
        rows = collections.map { GamingCollectionMembership(it.id, it.name, it.id in membership) },
        background = Modifier.groundBackground(),
        enabled = loaded,
        onClose = onDismiss,
        onToggle = { collection ->
            scope.launch {
                val newState = library.toggleCollectionMembership(collection.id, entry) ?: return@launch
                membership = if (newState) membership + collection.id else membership - collection.id
                CollectionsRefresh.bump()
            }
        },
        status = {
            if (!loaded) GamingLoadingStatus(stringResource(R.string.loading))
        },
    ) {
        if (!loaded) return@GamingCollectionMembershipEditor
        // A store's collection is rewritten at the store's next sync; a copy is the person's own.
        items(collections.filter { StoreCollections.isImported(it.id) }) { imported ->
            CollectionActionRow("Copy ${imported.name} as my collection") {
                scope.launch {
                    library.copyCollection(imported.id) ?: return@launch
                    reloadToken++
                    CollectionsRefresh.bump()
                }
            }
        }
        item {
            if (creatingNew) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(R.string.collection_name)) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(showKeyboardOnFocus = raisesKeyboardWithFocus),
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = MenuTokens.OnSurface,
                            unfocusedTextColor = MenuTokens.OnSurface,
                            focusedLabelColor = MenuTokens.OnSurface,
                            unfocusedLabelColor = MenuTokens.OnSurfaceMuted,
                        ),
                        modifier = Modifier.fillMaxWidth().opensFocused("Collection name"),
                    )
                    // On a screen Android draws no keyboard on (the add-on display), droidtop's own (SPEC 4c, tracker#314).
                    OwnFieldKeyboard()
                    Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ShellChip("Create", primary = true, onClick = {
                            val name = newName.trim()
                            if (name.isNotEmpty()) {
                                scope.launch {
                                    val created = library.createCollection(name) ?: return@launch
                                    library.toggleCollectionMembership(created.id, entry)
                                    newName = ""
                                    creatingNew = false
                                    reloadToken++
                                    CollectionsRefresh.bump()
                                }
                            }
                        })
                        ShellChip("Cancel", onClick = { creatingNew = false; newName = "" })
                    }
                }
            } else {
                CollectionActionRow("+ New collection") { creatingNew = true }
            }
        }
    }
}

@Composable
private fun CollectionActionRow(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.fillMaxWidth().pressableRow(onClick = onClick).padding(12.dp),
        color = MenuTokens.OnSurface,
        style = MaterialTheme.typography.bodyLarge,
    )
}
