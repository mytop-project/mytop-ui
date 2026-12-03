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
    val selected: Set<String>,
    val label: (String) -> String = { it },
    val choose: (Set<String>) -> Unit,
)

/** The facet and option rows used by both filter sheets. */
data class GamingFilterRow(
    val title: String,
    val value: String?,
    val chevron: Boolean = false,
    val danger: Boolean = false,
    val subtitle: String? = null,
    val onLongClick: (() -> Unit)? = null,
    val action: () -> Unit,
)

fun gamingFilterFacetRow(
    title: String,
    selected: Set<String>,
    label: (String) -> String,
    open: () -> Unit,
): GamingFilterRow {
    val value = when (selected.size) {
        0 -> null
        1 -> label(selected.first())
        else -> "${selected.size} selected"
    }
    return GamingFilterRow(title, value, chevron = true, action = open)
}

fun gamingFilterOptionRow(
    title: String,
    selected: Boolean,
    count: Int? = null,
    choose: () -> Unit,
): GamingFilterRow {
    val value = listOfNotNull("✓".takeIf { selected }, count?.toString()).joinToString(" ").ifEmpty { null }
    return GamingFilterRow(title, value, action = choose)
}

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
        (facet.options + facet.selected).distinct().map { option ->
            val checked = option in facet.selected
            gamingFilterOptionRow(facet.label(option), checked) {
                facet.choose(if (checked) facet.selected - option else facet.selected + option)
            }
        } + GamingFilterRow("Back", null) { navigation.back(onDismiss) }
    } else {
        facets.filter { it.options.isNotEmpty() || it.selected.isNotEmpty() }.map { choice ->
            gamingFilterFacetRow(choice.title, choice.selected, choice.label) {
                navigation.open(choice.title)
            }
        } + toggles.map { (label, enabled, toggle) ->
            GamingFilterRow(label, if (enabled) "On" else "Off", action = toggle)
        } + GamingFilterRow("Clear filters", null, danger = true, action = onClear)
    }
    GamingLibraryFilterDialog(
        navigation = navigation,
        rowCount = rows.size,
        title = facet?.title ?: "Filter library",
        onActivate = { rows.getOrNull(it)?.action?.invoke() },
        onClear = onClear,
        onDismiss = onDismiss,
        dialog = dialog,
    ) { current ->
        rows.forEachIndexed { position, row ->
            GamingLibraryFilterChoice(row, position, current, navigation)
        }
    }
}

/** A pointer activation selects the same row that a pad activation would use. */
@Composable
fun GamingLibraryFilterChoice(
    row: GamingFilterRow,
    position: Int,
    selected: Int,
    navigation: GamingFilterNavigation<*>,
) {
    GamingLibraryChoiceRow(
        title = row.title,
        value = row.value,
        subtitle = row.subtitle,
        chevron = row.chevron,
        danger = row.danger,
        selected = position == selected,
        onLongClick = row.onLongClick,
    ) {
        navigation.index = position
        row.action()
    }
}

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
