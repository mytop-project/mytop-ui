package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.focusable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.gamingFavouriteActionLabel
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadModality
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.labelCase
import dev.droidtop.shell.gamepad.padRow
import dev.droidtop.shell.gamepad.selectionFrame

/** The action band's buttons, in the order they are drawn and the cursor moves along them. */
enum class PageButton { PRIMARY, RUN_WITH, EDIT_METADATA, OPTIONS, FAVOURITE }

/** The dropdown beside Play, and its menu's title. */
const val RUN_WITH = "How it runs"

/** The two buttons beside the primary action, and the panels they open (mytop-project/tracker#845). */
const val EDIT_METADATA = "Edit metadata"
const val OPTIONS = "Options"

/**
 * The band's buttons: the dropdown beside Play when runner rows are available ([hasRunWith]), Edit
 * metadata only on a page that has metadata to edit ([hasEditMetadata]). Pure.
 */
fun pageButtons(hasEditMetadata: Boolean, hasRunWith: Boolean = false): List<PageButton> =
    PageButton.entries.filter {
        (it != PageButton.EDIT_METADATA || hasEditMetadata) && (it != PageButton.RUN_WITH || hasRunWith)
    }

/**
 * Whether the X hint names the primary verb: not while the cursor is on the primary action, where A already says it
 * (mytop-project/tracker#660: "A Play" and "X Play" side by side, one action named twice in a bar that runs short in
 * portrait). X still plays from there; the bar just names it once. Pure.
 */
fun xNamesPlay(zone: PageZone, button: PageButton): Boolean = !(zone == PageZone.ACTIONS && button == PageButton.PRIMARY)

fun pageActionLabel(button: PageButton, primaryVerb: String): String = when (button) {
    PageButton.PRIMARY -> primaryVerb
    PageButton.RUN_WITH -> RUN_WITH
    PageButton.EDIT_METADATA -> EDIT_METADATA
    PageButton.OPTIONS -> OPTIONS
    PageButton.FAVOURITE -> "Favourite"
}

data class StripFact(val label: String, val value: String, val note: String? = null)

data class GamingPrimaryAction(
    val verb: String,
    val detailText: String,
    val pressable: Boolean,
    val progress: Float? = null,
    val look: dev.droidtop.library.settings.JobLook? = null,
)

@Composable
fun GamingPageActionBand(
    primaryAction: GamingPrimaryAction,
    favourite: Boolean,
    buttons: List<PageButton>,
    selectedButton: PageButton?,
    strip: List<StripFact>,
    portrait: Boolean,
    // Where Play is, for the launch to grow out of (PageFlood.kt).
    onPlayPlaced: (LayoutCoordinates) -> Unit = {},
    primaryModifier: Modifier = Modifier,
    // Where Edit metadata and Options are, for their menus to open beside ([anchorFor]).
    editModifier: Modifier = Modifier,
    optionsModifier: Modifier = Modifier,
    runWithModifier: Modifier = Modifier,
    onPress: (PageButton) -> Unit,
    secondaryEnabled: Boolean = true,
    optionsMenu: @Composable () -> Unit = {},
    runWithMenu: @Composable () -> Unit = {},
    useComposeFocus: Boolean = false,
    artLed: Boolean = false,
) {
    val (verb, detailText, pressable, progress, look) = primaryAction
    fun selectionFor(button: PageButton): Boolean? =
        if (useComposeFocus) null else selectedButton == button

    val actionVisibility = remember { BringIntoViewRequester() }
    fun Modifier.revealAction(action: PageButton): Modifier =
        if ((portrait || artLed) && action == selectedButton) bringIntoViewRequester(actionVisibility) else this

    LaunchedEffect(portrait, artLed, selectedButton, buttons, verb) {
        if ((portrait || artLed) && selectedButton != null) {
            androidx.compose.runtime.withFrameNanos { }
            actionVisibility.bringIntoView()
        }
    }

    // Play, and right beside it the arrow that opens how it runs (Steam's split Play button): one unit.
    val primary: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Hair), verticalAlignment = Alignment.CenterVertically) {
            ShellChip(
                verb,
                modifier = primaryModifier.onGloballyPositioned(onPlayPlaced).revealAction(PageButton.PRIMARY),
                primary = true,
                large = true,
                enabled = pressable,
                retainFocusWhenDisabled = useComposeFocus,
                selected = selectionFor(PageButton.PRIMARY),
                onClick = { onPress(PageButton.PRIMARY) },
            )
            if (PageButton.RUN_WITH in buttons) {
                Box {
                    PageIconButton(
                        glyph = "▾",
                        description = RUN_WITH,
                        on = false,
                        enabled = secondaryEnabled,
                        selected = selectionFor(PageButton.RUN_WITH),
                        onClick = { onPress(PageButton.RUN_WITH) },
                        modifier = runWithModifier.revealAction(PageButton.RUN_WITH),
                    )
                    runWithMenu()
                }
            }
        }
    }
    val rest: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) {
            if (PageButton.EDIT_METADATA in buttons) {
                ShellChip(
                    EDIT_METADATA,
                    enabled = secondaryEnabled,
                    modifier = editModifier.revealAction(PageButton.EDIT_METADATA),
                    selected = selectionFor(PageButton.EDIT_METADATA),
                    onClick = { onPress(PageButton.EDIT_METADATA) },
                )
            }
            Box {
                ShellChip(
                    OPTIONS,
                    enabled = secondaryEnabled,
                    modifier = optionsModifier.revealAction(PageButton.OPTIONS),
                    selected = selectionFor(PageButton.OPTIONS),
                    onClick = { onPress(PageButton.OPTIONS) },
                )
                optionsMenu()
            }
            PageIconButton(
                glyph = if (favourite) "★" else "☆",
                description = gamingFavouriteActionLabel(favourite),
                on = favourite,
                enabled = secondaryEnabled,
                selected = selectionFor(PageButton.FAVOURITE),
                onClick = { onPress(PageButton.FAVOURITE) },
                modifier = Modifier.revealAction(PageButton.FAVOURITE),
            )
        }
    }
    val detail: @Composable () -> Unit = {
        if (detailText.isNotBlank()) {
            Text(
                detailText,
                color = if (pressable) MenuTokens.Value else MenuTokens.OnSurfaceMuted,
                style = TypeRole.supporting,
                modifier = Modifier.padding(top = Space.Sm),
            )
        }
    }
    if (artLed) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = Space.Sm).clip(Corners.Tile)
                .background(MenuTokens.Card).padding(Space.Md),
            verticalArrangement = Arrangement.spacedBy(Space.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                primary()
                rest()
            }
            // The actual job's progress and explanation belong together, above factual metadata.
            val known = gamingGameProgress(progress)
            (look ?: dev.droidtop.library.settings.JobLook.of(known))?.let { state ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.Md), verticalAlignment = Alignment.CenterVertically) {
                    dev.droidtop.shell.gamepad.ShellProgressBar(
                        known ?: -1f,
                        Modifier.weight(1f),
                        state,
                    )
                    known?.let {
                        Text("${(it * 100).toInt()}%", style = TypeRole.value, color = MenuTokens.OnSurface)
                    }
                }
            }
            detail()
            if (strip.isNotEmpty()) GamePageFactsPanel(strip)
        }
        return
    }
    Column(modifier = Modifier.padding(top = Space.Sm)) {
        if (portrait) {
            // Four buttons outgrow a phone's width: the row scrolls sideways rather than clipping one.
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                primary()
                rest()
            }
            // Why the button says what it says sits right under it, before the facts (mytop-project/tracker#657); a
            // download's line is its time left and stays under its bar.
            if (look == null) detail()
            if (strip.isNotEmpty()) PageFactsStrip(strip, Modifier.fillMaxWidth().padding(top = Space.Sm))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                primary()
                if (strip.isNotEmpty()) {
                    PageFactsStrip(strip, Modifier.weight(1f).padding(horizontal = Space.Xl))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                rest()
            }
        }
        // The download's bar: how far, seen rather than read (mytop-project/tracker#643); the line under it says the time left.
        look?.let { look ->
            dev.droidtop.shell.gamepad.ShellProgressBar(
                progress ?: -1f,
                Modifier.fillMaxWidth().padding(top = Space.Sm),
                look,
            )
        }
        if (!portrait || look != null) detail()
    }
}

/**
 * A small square button for the cursor to rest on (Steam's favourite beside the status panel): a glyph, never a
 * word, with a spoken description. At rest it is a quiet plate; under the cursor it turns solid, as every quiet
 * button does.
 */
@Composable
private fun PageIconButton(
    glyph: String,
    description: String,
    on: Boolean,
    selected: Boolean?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val isSelected = selected ?: focused
    val lit = isSelected && PadModality.showsFocus
    val focus = if (selected == null) {
        Modifier
            .onPad { press ->
                if (enabled && press.action == GamepadAction.A) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled)
    } else {
        Modifier
    }
    val ink = when {
        lit -> MenuTokens.OnSelected
        on -> MenuTokens.Favourite
        else -> MenuTokens.OnSurface
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = description }
            .then(focus)
            .padRow(enabled = enabled, onClick = onClick)
            .selectionFrame(isSelected, Corners.Crisp, selectedFill = MenuTokens.Selected),
    ) {
        Text(glyph, color = ink, style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * The status panel beside Play (Steam's): each fact a small capitals label over its value, quiet, scrolling
 * sideways rather than clipping at a large text size.
 */
@Composable
private fun PageFactsStrip(facts: List<StripFact>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Space.Xl),
    ) {
        facts.forEach { (label, value, note) ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                Text(label.labelCase(), color = MenuTokens.OnSurfaceMuted, style = TypeRole.eyebrow, maxLines = 1)
                Text(value, color = MenuTokens.OnSurface, style = TypeRole.value, maxLines = 1)
                if (note != null) Text(note, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting, maxLines = 1)
            }
        }
    }
}

/** Theme-owned supporting facts; each label wraps as a unit instead of hiding between buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamePageFactsPanel(facts: List<StripFact>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.Xl),
        verticalArrangement = Arrangement.spacedBy(Space.Sm),
        maxItemsInEachRow = 4,
    ) {
        facts.forEach { (label, value, note) ->
            Column(
                modifier = Modifier.widthIn(min = 96.dp, max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(Space.Hair),
            ) {
                Text(label, color = MenuTokens.OnSurfaceMuted, style = TypeRole.eyebrow)
                Text(value, color = MenuTokens.OnSurface, style = TypeRole.value)
                note?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
