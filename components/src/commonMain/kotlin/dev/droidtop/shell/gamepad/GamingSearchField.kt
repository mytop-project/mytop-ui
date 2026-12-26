package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.menuStep
import dev.droidtop.shell.gamepad.input.onPad

/** A cursor of -1 is the search field. A null result leaves the directional press to the field. */
fun gamingSearchMove(current: Int, count: Int, action: GamepadAction): Int? = when (action) {
    GamepadAction.DOWN -> when {
        count == 0 -> null
        current < 0 -> 0
        else -> menuStep(current, count, 1)
    }
    GamepadAction.UP -> when {
        current < 0 -> null
        current == 0 -> -1
        else -> menuStep(current, count, -1)
    }
    else -> null
}

/** Shared search panel. The host supplies its window input and any keyboard insets. */
@Composable
fun GamingSearchPanel(
    title: String,
    modifier: Modifier = Modifier,
    viewport: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = GamingSearchPanel(title, modifier, viewport, wideDiscovery = false, content = content)

/** Wider discovery presentation in the original search host, capped by its actual window. */
@Composable
fun GamingSearchPanel(
    title: String,
    modifier: Modifier = Modifier,
    viewport: Modifier = Modifier,
    wideDiscovery: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.width(LocalShellWindow.current.panelWidth(if (wideDiscovery) 960.dp else 560.dp))
            .then(modifier)
            .clip(MenuTokens.OverlayShape)
            .background(MenuTokens.OverlaySurface)
            .then(viewport)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MenuTokens.OnSurface,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

/** The shared search result row with artwork supplied by the host. */
@Composable
fun GamingSearchResultRow(
    action: ActionRow,
    selected: Boolean,
    value: String? = null,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
    cover: (@Composable (Modifier) -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    titleAdornment: (@Composable () -> Unit)? = null,
) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) requester.bringIntoView()
    }
    val rowSelected = selected
    Row(Modifier.bringIntoViewRequester(requester), verticalAlignment = Alignment.CenterVertically) {
        icon()
        cover?.invoke(Modifier.padding(end = 8.dp).size(width = 48.dp, height = 64.dp).clip(Corners.Crisp))
        GamingSheetActionRow(
            action = action,
            selected = selected,
            activate = action.onSelect,
            value = value,
            modifier = modifier.weight(1f).semantics { this.selected = rowSelected },
            leading = leading,
            titleAdornment = titleAdornment,
        )
    }
}

/** Artwork-first acquisition card. One existing action and one stable cursor stop, not a new route. */
@Composable
fun GamingDiscoveryCard(
    title: String,
    provenance: String,
    detail: String?,
    availability: String,
    selected: Boolean,
    onSelect: () -> Unit,
    cover: (@Composable (Modifier) -> Unit)? = null,
) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) requester.bringIntoView() }
    val cardSelected = selected
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .bringIntoViewRequester(requester)
            .heightIn(min = 112.dp)
            .clip(Corners.Tile)
            .selectionFrame(
                selected, Corners.Tile, rest = MenuTokens.Card,
                selectedFill = MenuTokens.CardFocused, restOutline = MenuTokens.CardOutline,
            )
            .semantics { this.selected = cardSelected }
            .padRow(onClick = onSelect)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(76.dp, 104.dp).clip(Corners.Tile).background(MenuTokens.CardInset),
            contentAlignment = Alignment.Center,
        ) {
            // An initial is a neutral placeholder, not invented game artwork.
            Text(title.take(1), style = MaterialTheme.typography.headlineMedium, color = MenuTokens.OnSurfaceMuted)
            cover?.invoke(Modifier.matchParentSize())
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(provenance, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.labelMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            detail?.takeIf(String::isNotBlank)?.let {
                Text(it, color = MenuTokens.OnSurfaceMuted, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(availability, color = MenuTokens.OnSurface, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun GamingSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    onSubmit: (() -> Unit)? = null,
    submitWithConfirm: Boolean = true,
    cursorOnField: Boolean? = null,
) {
    val style = MaterialTheme.typography.bodyLarge
    var focused by remember { mutableStateOf(false) }
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(cursorOnField) {
        if (cursorOnField == true) bringIntoView.bringIntoView()
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = if (onSubmit == null) KeyboardActions.Default else KeyboardActions(onSearch = { onSubmit() }),
        textStyle = style.copy(color = MenuTokens.OnSurface),
        cursorBrush = SolidColor(MenuTokens.Accent),
        decorationBox = { inner ->
            Box {
                if (value.text.isEmpty()) Text(placeholder, style = style, color = MenuTokens.OnSurfaceMuted)
                inner()
            }
        },
        modifier = Modifier.fillMaxWidth().then(modifier)
            .semantics { contentDescription = placeholder }
            .bringIntoViewRequester(bringIntoView)
            .then(if (onSubmit == null || !submitWithConfirm) Modifier else Modifier.onPad(preview = true) { press ->
                if (press.action != GamepadAction.A) return@onPad false
                onSubmit()
                true
            })
            .onFocusChanged { focused = it.isFocused }
            .focusRing(focused && cursorOnField != false, Corners.Crisp)
            .clip(Corners.Crisp)
            .background(MenuTokens.SurfaceSelected)
            .padding(12.dp),
    )
}
