package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.droidtop.shell.gamepad.input.padSelectable
import dev.droidtop.shell.gamepad.pc.GamingPageFact

/** The content-sized width shared by the value cells in one list. */
val LocalValueColumnWidth = compositionLocalOf<Dp?> { null }

@Composable
fun rememberGamingValueColumnWidth(values: List<String>): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyMedium
    val density = LocalDensity.current
    return remember(values, style, density) {
        val widest = values.maxOfOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width } ?: 0
        with(density) { widest.toDp() }.coerceIn(MenuTokens.ValueColumnMinWidth, MenuTokens.ValueColumnMaxWidth)
    }
}

@Composable
fun GamingRowTitle(title: String, modifier: Modifier = Modifier, danger: Boolean = false, maxLines: Int = 2) {
    Text(
        title,
        color = if (danger) MenuTokens.NoticeDanger else MenuTokens.OnSurface,
        fontWeight = FontWeight.Medium,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun GamingRowValue(value: String, ink: Color, maxLines: Int, path: Boolean, modifier: Modifier = Modifier) {
    Text(
        value,
        color = ink,
        style = TypeRole.value,
        textAlign = TextAlign.End,
        maxLines = if (path) 1 else maxLines,
        overflow = if (path) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun GamingFactRow(title: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = MenuTokens.RowSpacing / 2),
        horizontalArrangement = Arrangement.spacedBy(Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GamingRowTitle(title, Modifier.weight(1f))
        val width = LocalValueColumnWidth.current
        GamingRowValue(
            value, MenuTokens.Value, maxLines = 2, path = false,
            modifier = if (width == null) Modifier.weight(1f) else Modifier.widthIn(min = width, max = width),
        )
    }
}

/** Store metadata in the order used by the Details tab. */
fun gamingMetadataFacts(
    developer: String? = null,
    publisher: String? = null,
    released: String? = null,
    genre: String? = null,
    series: String? = null,
    rating: String? = null,
): List<Pair<String, String>> = listOf(
    "Developer" to developer,
    "Publisher" to publisher,
    "Released" to released,
    "Genre" to genre,
    "Series" to series,
    "Rating" to rating,
).mapNotNull { (label, value) -> value?.takeIf { it.isNotBlank() }?.let { label to it } }

@Composable
fun GamingRowSubtitle(text: String, maxLines: Int) {
    Text(
        text,
        color = MenuTokens.OnSurfaceMuted,
        style = MaterialTheme.typography.bodySmall,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

internal val LocalFocusedDetailText = compositionLocalOf<MutableState<Pair<Any, String>?>?> { null }

internal fun GamingPageFact<*>.detailText(): String =
    listOfNotNull(
        title.takeIf { it.length > 48 },
        value?.takeIf { path || it.length > 14 },
        subtitle,
        tip,
    ).distinct().joinToString("\n")

/** A detail fact can follow the shell cursor or use native Compose focus. */
@Composable
fun GamingDetailFactRow(
    fact: GamingPageFact<*>,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    showFullDescription: Boolean = false,
    useComposeFocus: Boolean = false,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    uniformSummaryLines: Int? = when {
        showFullDescription || fact.plainRow -> null
        fact.subtitle != null -> 2
        else -> 0
    },
    titleAdornment: (@Composable () -> Unit)? = null,
) {
    val window = LocalShellWindow.current
    var focused by remember { mutableStateOf(false) }
    val highlighted = if (useComposeFocus) focused else selected
    val detail = LocalFocusedDetailText.current
    if (useComposeFocus && focused && detail != null) {
        val owner = remember { Any() }
        val text = fact.detailText()
        DisposableEffect(detail, owner, text) {
            detail.value = owner to text
            onDispose { if (detail.value?.first === owner) detail.value = null }
        }
    }
    val interaction = when {
        useComposeFocus && onSelect != null -> Modifier.padSelectable(onFocus = { focused = it }, onPress = onSelect)
        useComposeFocus -> Modifier.onFocusChanged { focused = it.isFocused }.focusable()
        onSelect != null -> Modifier.padRow(onClick = onSelect, onLongClick = onLongClick)
        else -> Modifier
    }
    Row(
        modifier = modifier.gamingMenuRowFrame(
            highlighted,
            minHeight = uniformSummaryLines?.let { uniformRowHeight(it) },
            ownScrollKeeping = onSelect != null && !useComposeFocus,
        ).then(interaction)
            .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(Space.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
            if (titleAdornment == null) {
                GamingRowTitle(fact.title)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.Sm),
                ) {
                    GamingRowTitle(fact.title, Modifier.weight(1f, fill = false))
                    titleAdornment()
                }
            }
            fact.subtitle?.takeIf { uniformSummaryLines != 0 }?.let { description ->
                if (showFullDescription) {
                    SelectionContainer { GamingRowSubtitle(description, maxLines = Int.MAX_VALUE) }
                } else {
                    GamingRowSubtitle(description, maxLines = uniformSummaryLines ?: 2)
                }
            }
        }
        fact.value?.let { value ->
            val width = LocalValueColumnWidth.current
            GamingRowValue(
                value, if (highlighted) MenuTokens.OnSurface else MenuTokens.Value,
                maxLines = if (uniformSummaryLines == null) MenuTokens.ValueMaxLines else MenuTokens.UniformValueMaxLines,
                path = fact.path,
                modifier = Modifier.valueShare().widthIn(
                    min = width ?: MenuTokens.ValueColumnMinWidth,
                    max = MenuTokens.ValueColumnMaxWidth,
                ),
            )
        }
        fact.on?.let { on ->
            Box(contentAlignment = Alignment.CenterEnd) { ShellSwitch(on) }
        }
        if (fact.onActivate != null || fact.typed != null) {
            Text("›", color = MenuTokens.Placeholder, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * A row's value column never takes more than [MenuTokens.ValueMaxShare] of the width left to it. The shared value
 * column is up to [MenuTokens.ValueColumnMaxWidth] wide, and the Quick Menu's pane is about as wide as that, so a
 * long value pushed the title to zero width and an info row read as a bare value (rig, build 1715, Quick Menu >
 * Plugins > Sample, mytop-project/tracker#316). Capping the outer constraint leaves the inner width modifiers to settle
 * inside it, so it must come FIRST in the chain: after a fixed width it capped that width instead of the row's, and
 * a touch row's arrows (two 48 dp targets) left its value one letter wide ("A", "B" on a plugin's Permissions
 * screen at 1920x1080, rig, build 1768).
 */
fun Modifier.valueShare(): Modifier = layout { measurable, constraints ->
    val cap = if (constraints.hasBoundedWidth) (constraints.maxWidth * MenuTokens.ValueMaxShare).toInt() else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(minWidth = minOf(constraints.minWidth, cap), maxWidth = cap))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/**
 * The least height of a [uniformHeight] row: one title line plus
 * [summaryLines] lines of summary plus the row's padding, derived from the
 * CURRENT type scale (sp through the font scale the Text size setting
 * drives), so it grows with the setting. It used to make room for two title
 * lines on every row, which left single-line rows twice their height and
 * three rows to a page (mytop-project/tracker#664); a wrapped title now grows its
 * own row.
 */
@Composable
fun uniformRowHeight(summaryLines: Int = 2): androidx.compose.ui.unit.Dp {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val padding = LocalShellWindow.current.rowVerticalPadding
    val title = MaterialTheme.typography.bodyLarge
    val summary = MaterialTheme.typography.bodySmall
    return with(density) {
        fun line(style: androidx.compose.ui.text.TextStyle) =
            (if (style.lineHeight.isSpecified) style.lineHeight else style.fontSize * 1.4f).toDp()
        maxOf(MenuTokens.ListRowMinHeight, line(title) + line(summary) * summaryLines + padding * 2)
    }
}
