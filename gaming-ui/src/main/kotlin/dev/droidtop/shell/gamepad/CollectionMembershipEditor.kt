package dev.droidtop.shell.gamepad

import androidx.compose.ui.res.stringResource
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
import androidx.compose.runtime.key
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
import kotlinx.coroutines.CancellationException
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
internal fun CollectionMembershipEditor(entry: LibraryEntry, library: Library, onDismiss: () -> Unit): Unit = key(library, entry.id) {
    val scope = rememberCoroutineScope()
    var collections by remember { mutableStateOf<List<CollectionEntity>>(emptyList()) }
    var membership by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loaded by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler { if (!saving) onDismiss() }

    LaunchedEffect(reloadToken) {
        loaded = false
        loadFailed = false
        try {
            collections = library.getCollections()
            membership = collections.filter { library.isCollectionMember(it.id, entry) }.map { it.id }.toSet()
            loaded = true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            android.util.Log.w("GamingCollections", "Could not read collection membership", failure)
            loadFailed = true
        }
    }

    fun save(change: suspend () -> Boolean) {
        if (saving || !loaded) return
        saving = true
        saveFailed = false
        scope.launch {
            try {
                saveFailed = !change()
                if (!saveFailed) CollectionsRefresh.bump()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.util.Log.w("GamingCollections", "Could not save collection membership", failure)
                saveFailed = true
            } finally {
                saving = false
            }
        }
    }

    GamingCollectionMembershipEditor(
        title = stringResource(R.string.collections_title),
        gameTitle = entry.title,
        rows = collections.map { GamingCollectionMembership(it.id, it.name, it.id in membership) },
        background = Modifier.groundBackground(),
        enabled = loaded && !saving,
        canClose = !saving,
        onClose = onDismiss,
        onToggle = { collection ->
            save {
                val newState = library.toggleCollectionMembership(collection.id, entry)
                if (newState != null) {
                    membership = if (newState) membership + collection.id else membership - collection.id
                }
                newState != null
            }
        },
        status = {
            when {
                loadFailed -> {
                    Text(stringResource(R.string.collections_load_failed))
                    ShellChip(stringResource(R.string.collections_retry), onClick = { reloadToken++ })
                }
                !loaded -> GamingLoadingStatus(stringResource(R.string.loading))
                saving -> GamingLoadingStatus(stringResource(R.string.collections_saving))
                saveFailed -> Text(stringResource(R.string.collections_save_failed))
            }
        },
        createCollection = { name, created ->
            save {
                if (library.createCollectionWithGame(name, entry) == null) return@save false
                created()
                loaded = false
                reloadToken++
                true
            }
        },
        nameField = { name, change, editable ->
            OutlinedTextField(
                value = name,
                onValueChange = change,
                enabled = editable,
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
            OwnFieldKeyboard()
        },
    ) {
        if (!loaded) return@GamingCollectionMembershipEditor
        // A store's collection is rewritten at the store's next sync; a copy is the person's own.
        items(collections.filter { StoreCollections.isImported(it.id) }) { imported ->
            CollectionActionRow(stringResource(R.string.collections_copy_own, imported.name), enabled = !saving) {
                save {
                    if (library.copyCollection(imported.id) == null) return@save false
                    loaded = false
                    reloadToken++
                    true
                }
            }
        }

    }
}

@Composable
private fun CollectionActionRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.fillMaxWidth().pressableRow(onClick = onClick, enabled = enabled).padding(12.dp),
        color = MenuTokens.OnSurface,
        style = MaterialTheme.typography.bodyLarge,
    )
}
