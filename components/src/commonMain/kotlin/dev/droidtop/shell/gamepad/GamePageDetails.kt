package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.GamingInPlaceTextField
import dev.droidtop.shell.gamepad.LocalValueColumnWidth
import dev.droidtop.shell.gamepad.rememberGamingValueColumnWidth

fun gamingDetailMetadataFact(label: String, value: String) =
    GamingPageFact<Nothing>(label, value, tab = PageTab.DETAILS, plainRow = true)

@Composable
fun GamingDetailMetadata(facts: List<Pair<String, String>>) {
    val width = rememberGamingValueColumnWidth(facts.map { it.second })
    CompositionLocalProvider(LocalValueColumnWidth provides width) {
        Column {
            for ((label, value) in facts) {
                GamingDetailFactRow(gamingDetailMetadataFact(label, value))
            }
        }
    }
}

@Composable
fun GamingGameNotes(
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
            Text("Press Esc or move focus to save.", style = MaterialTheme.typography.bodySmall)
        } else {
            if (text.isNotBlank()) Text(text)
            status()
            TextButton(enabled = enabled && !saving, onClick = onEdit) {
                Text(if (saving) "Saving…" else "Edit notes on this computer")
            }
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
