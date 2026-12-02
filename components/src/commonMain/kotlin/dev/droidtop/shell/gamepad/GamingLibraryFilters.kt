package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.PadPress

data class GamingLibraryFacet(
    val title: String,
    val options: List<String>,
    val current: String?,
    val label: (String) -> String = { it },
    val choose: (String?) -> Unit,
)

@Composable
fun GamingLibraryFilters(
    facets: List<GamingLibraryFacet>,
    toggles: List<Triple<String, Boolean, () -> Unit>>,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    dialog: @Composable (() -> Unit, @Composable () -> Unit) -> Unit,
) {
    val navigation = remember { GamingFilterNavigation<String>() }
    val facet = facets.firstOrNull { it.title == navigation.facet }
    val rows = if (facet != null) {
        (listOf(null) + facet.options).map { option ->
            FilterRow(
                option?.let(facet.label) ?: "Any ${facet.title.lowercase()}",
                "✓".takeIf { option == facet.current },
            ) { facet.choose(option) }
        }
    } else {
        facets.filter { it.options.isNotEmpty() || it.current != null }.map { choice ->
            FilterRow(choice.title, choice.current?.let(choice.label), chevron = true) {
                navigation.open(choice.title)
            }
        } + toggles.map { (label, enabled, toggle) ->
            FilterRow(label, if (enabled) "On" else "Off", action = toggle)
        } + FilterRow("Clear filters", null, danger = true, action = onClear)
    }
    GamingLibraryFilterDialog(
        navigation = navigation,
        rowCount = rows.size,
        title = facet?.title ?: "Filter library",
        onActivate = { rows[it].action() },
        onClear = onClear,
        onDismiss = onDismiss,
        dialog = dialog,
    ) { current ->
        rows.forEachIndexed { position, row ->
            GamingLibraryChoiceRow(
                row.title, row.value, current == position, chevron = row.chevron, danger = row.danger,
            ) {
                navigation.index = position
                row.action()
            }
        }
    }
}

private data class FilterRow(
    val title: String,
    val value: String?,
    val chevron: Boolean = false,
    val danger: Boolean = false,
    val action: () -> Unit,
)

/** One filter dialog input path with room for each host's window and hints. */
@Composable
fun GamingLibraryFilterDialog(
    navigation: GamingFilterNavigation<*>,
    rowCount: Int,
    title: String,
    inputEnabled: Boolean = true,
    onMove: (moved: Boolean, repeat: Boolean) -> Unit = { _, _ -> },
    onActivate: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    dialog: @Composable (() -> Unit, @Composable () -> Unit) -> Unit,
    panel: @Composable (Modifier, String, (PadPress) -> Boolean, @Composable ColumnScope.() -> Unit) -> Unit =
        { modifier, label, onPad, content ->
            GamingMenuPanel(modifier, "Library filters", label, onPad, content)
        },
    content: @Composable ColumnScope.(selected: Int) -> Unit,
) {
    val goBack = { navigation.back(onDismiss) }
    dialog(goBack) {
        val current = navigation.indexFor(rowCount)
        LaunchedEffect(navigation, rowCount) { navigation.reconcile(rowCount) }
        val modifier = Modifier.width(LocalShellWindow.current.panelWidth(560.dp))
        panel(modifier, title, { press ->
            inputEnabled && handleGamingLibraryFilterPress(
                press, current, rowCount,
                onMove = {
                    onMove(it != current, press.repeat)
                    navigation.index = it
                },
                onActivate = onActivate,
                onBack = goBack,
                onClear = onClear,
                onClose = onDismiss,
            )
        }) {
            content(current)
        }
    }
}
