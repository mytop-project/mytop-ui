package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.gameDetailWords
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.GamingInPlaceTextField
import dev.droidtop.shell.gamepad.LocalValueColumnWidth
import dev.droidtop.shell.gamepad.rememberGamingValueColumnWidth
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

fun gamingDetailMetadataFact(label: String, value: String) =
    GamingPageFact<Nothing>(label, value, tab = PageTab.DETAILS, plainRow = true)

/** Detail sections supplied by a host with native focus and editable metadata. */
fun LazyListScope.gamingFocusedGameDetails(
    metadata: List<Pair<String, String>>,
    titleDraft: String?,
    savingTitle: Boolean,
    notes: String,
    editingNotes: Boolean,
    savingNotes: Boolean,
    actionsEnabled: Boolean,
    onRename: () -> Unit,
    onSaveTitle: (String) -> Unit,
    titleStatus: @Composable () -> Unit,
    onEditNotes: () -> Unit,
    onSaveNotes: (String) -> Unit,
    notesStatus: @Composable () -> Unit,
) {
    if (metadata.isNotEmpty()) {
        item(key = "detail:metadata") { GamingDetailMetadata(metadata) }
    }
    item(key = "detail:rename") {
        val renameFocus = remember { FocusRequester() }
        var restoreFocus by remember { mutableStateOf(false) }
        val renameAvailable = titleDraft == null && actionsEnabled && !savingTitle
        LaunchedEffect(renameAvailable, restoreFocus) {
            if (renameAvailable && restoreFocus) {
                requestFocusWhenAttached(renameFocus, "Rename game")
                restoreFocus = false
            }
        }
        Column {
            if (titleDraft != null) {
                GamingInPlaceTextField(
                    initial = titleDraft,
                    hint = "Game name",
                    title = "Title",
                    onDone = onSaveTitle,
                    onFinishFromInput = { restoreFocus = true },
                )
                Text(gameDetailWords().savesOnExit, style = MaterialTheme.typography.bodySmall)
            } else {
                titleStatus()
                ShellChip(
                    if (savingTitle) "Saving…" else "Rename game…",
                    modifier = Modifier.focusRequester(renameFocus),
                    enabled = renameAvailable,
                    onClick = onRename,
                )
            }
        }
    }
    item(key = "game-notes") {
        GamingGameNotes(notes, editingNotes, savingNotes, actionsEnabled, onEditNotes, onSaveNotes, notesStatus)
    }
}

@Composable
private fun GamingDetailMetadata(facts: List<Pair<String, String>>) {
    val width = rememberGamingValueColumnWidth(facts.map { it.second })
    CompositionLocalProvider(LocalValueColumnWidth provides width) {
        Column {
            for ((label, value) in facts) {
                GamingDetailFactRow(gamingDetailMetadataFact(label, value), useComposeFocus = true)
            }
        }
    }
}

@Composable
private fun GamingGameNotes(
    text: String,
    editing: Boolean,
    saving: Boolean,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDone: (String) -> Unit,
    status: @Composable () -> Unit,
) {
    Column {
        if (editing) {
            GamingInPlaceTextField(
                initial = text,
                hint = "Notes on this computer",
                title = "Game notes",
                multiline = true,
                onDone = onDone,
            )
            Text(gameDetailWords().savesOnExit, style = MaterialTheme.typography.bodySmall)
        } else {
            if (text.isNotBlank()) Text(text)
            status()
            ShellChip(
                if (saving) "Saving…" else "Edit notes on this computer",
                enabled = enabled && !saving,
                onClick = onEdit,
            )
        }
    }
}

/** A store or source link and the action available for it. */
fun gamingSourceLinkFact(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    tip: String? = null,
    onActivate: (() -> Unit)? = null,
) = GamingPageFact<Nothing>(
    title, value, subtitle, onActivate, tip = tip, tab = PageTab.THREAD, plainRow = true,
)
