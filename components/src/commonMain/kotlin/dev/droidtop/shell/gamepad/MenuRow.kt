package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.ui.icons.MaterialSymbols
import dev.droidtop.ui.shared.tabularFigures
import dev.droidtop.library.settings.CatalogIcon
import dev.droidtop.library.settings.NoticeTone
import dev.droidtop.ui.shared.LocalNoticePalette
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState

/*
 * The Gaming shell's shared menu language, in one place. Its colours
 * and measures are [MenuTokens], in DesignTokens.kt with the rest of the
 * design system (docs/SPEC.md 7k); the row anatomy is here.
 *
 * Every menu-ish surface in this shell (settings catalogs, the gamelist
 * options overlay, the Quick Menu, the metadata and collection editors,
 * the display chooser) used to pick its own greys, its own row padding
 * and its own idea of what "selected" looks like -- 43 hand-written
 * colors across five files, which is exactly why the menus read as
 * unfinished next to the themed views. These are the tokens and the row
 * anatomy all of them share now.
 *
 * The rules the anatomy encodes, so surfaces stop re-deciding them:
 * - Every row sits on a faint card. SELECTION BRIGHTENS THAT CARD; it
 *   never materialises a slab under text that was previously floating.
 * - Titles are one line, subtitles at most two, so rows keep a uniform
 *   height and a list scans as a column instead of a ragged stack.
 * - A value and a chevron are different things: a chevron means "this
 *   opens", a value means "this is set to". Nothing renders a chevron
 *   in a value's place.
 * - Unset reads as a dim placeholder, never as loud as a real value.
 */

/**
 * List padding shared by every full-screen menu list, as a LazyColumn's
 * own `contentPadding` -- with the room the hint bar takes at the bottom.
 *
 * A padding MODIFIER on a lazy list shrinks its viewport, so its last row
 * ends exactly where the hint bar begins and the bar draws over it (rig:
 * "the bottom row is clipped under the hint bar with no fade"). As
 * CONTENT padding the same space scrolls with the list and the last row
 * comes clear.
 */
val MenuListContentPadding: PaddingValues
    @androidx.compose.runtime.Composable
    @androidx.compose.runtime.ReadOnlyComposable
    get() = PaddingValues(
        start = LocalShellWindow.current.edgePadding,
        end = LocalShellWindow.current.edgePadding,
        top = 12.dp,
        bottom = MenuTokens.HintBarRoom,
    )

/** A screen-level menu header: name first, explanation second, both quiet. */
@Composable
fun MenuHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier, iconFile: String? = null) {
    // The same gutter the list below it uses. A fixed 48dp here put the
    // header a third of a phone's width in from rows indented 16dp.
    Column(modifier.padding(horizontal = LocalShellWindow.current.edgePadding).padding(top = 18.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A plugin panel's own icon before its name (tracker#515).
            if (iconFile != null) {
                CatalogGlyph(LocalCatalogVisuals.current, null, iconFile, MenuTokens.OnSurface, Modifier.padding(end = Space.Sm).size(28.dp))
            }
            Text(
                title,
                color = MenuTokens.OnSurface,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        subtitle?.let {
            Text(
                it,
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * The one row anatomy. [value] is what the setting is set to; [chevron]
 * says the row opens something; [accent] paints a leading rail for rows
 * that carry an identity color (a system's own, say).
 */
@Composable
fun MenuRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    placeholder: Boolean = false,
    adjustable: Boolean = false,
    chevron: Boolean = false,
    selected: Boolean = false,
    danger: Boolean = false,
    accent: Color? = null,
    // A category glyph (docs/SPEC.md 7k) -- rows that OPEN something carry
    // one, so the list scans by shape the way a polished console settings
    // list does, rather than every row reading identically (settings
    // polish pass, 2026-09-25).
    icon: CatalogIcon? = null,
    // A picture in place of [icon] (a store's cached mark, mytop-project/tracker#503).
    iconFile: String? = null,
    // A plugin facet's icon name, drawn with droidtop's glyph for it where there is no [icon] or [iconFile].
    glyphName: String? = null,
    // A letter on a plate in place of [icon] while [iconFile] is missing (a store's initial, CatalogItem.iconLetter).
    iconLetter: String? = null,
    onClick: (() -> Unit)? = null,
    // Long-press is the touch route to Y on a row (the same convention
    // the shell's cards use for their detail).
    onLongClick: (() -> Unit)? = null,
    // A supporting line wraps in full by default (docs/SPEC.md "Text in rows
    // and tiles"); a caller only ever passes a limit for a surface that is
    // not a settings row.
    subtitleLines: Int = Int.MAX_VALUE,
    // True for a row in a SCROLLING list (the Settings catalog): the row is
    // at least [uniformRowHeight] tall, one title line and its summary lines
    // plus padding, so single-line rows (nearly all) share one height and a
    // page shows five or six of them, and a title that wraps to its second
    // line grows the row rather than being cut (mytop-project/tracker#664). What
    // does not fit two lines is ellipsized (the full text is on the focus
    // line and in the Info sheet).
    uniformHeight: Boolean = false,
    // How many summary lines a [uniformHeight] row makes room for: two
    // where a page shows summaries, none for a settings row, whose
    // explanation is on the focus line (docs/SPEC.md 7k, "Explanations").
    uniformSummaryLines: Int = 2,
    // The row's least height when it is not [uniformHeight]; null is [MenuTokens.RowMinHeight]. Still at least one
    // touch target where fingers are the input.
    minHeight: Dp? = null,
    // A toggle drawn as a switch in the value column (on/off), instead of
    // a value text. Null: not a toggle.
    switchOn: Boolean? = null,
    // A navigational row can display a system's state without itself changing that state.
    switchIsToggle: Boolean = true,
    // A slider's position (0..1), drawn as a short track before its value.
    // Null: not a slider.
    sliderFraction: Float? = null,
    // An [adjustable] row is stepped with Left/Right on the pad. A touch
    // screen has no Left/Right, so on one the two arrows this row
    // already draws become the two targets that call this -- without it
    // a slider in Settings has no touch route at all, in either
    // direction, and a cycling choice only has a forwards one.
    onAdjust: ((Int) -> Unit)? = null,
    // True from a caller that already keeps the selected row in view
    // itself (docs/SPEC.md "Settings scrolling polish", 2026-09-28): the
    // Settings catalog's own LazyColumn and its Choice picker both run a
    // `LazyListState.keepInView` on every selection change, edge-aware
    // and non-animated-jump (see keepInView's own doc comment). Before
    // this flag, EVERY row still also armed its own BringIntoViewRequester
    // below, so a single Up/Down press fired two independent scroll
    // animations against the same LazyListState at once -- the real
    // cause of "settings scrolling isn't smooth" (owner, tracker#2):
    // `dumpsys gfxinfo` showed the jank, two competing scrolls is why.
    // Left false (the original always-on behaviour) for every menu built
    // on a plain `verticalScroll` Column with no scroll-keeping of its
    // own (Quick Menu, PcGameMenu, GamelistOptionsMenu and friends),
    // which still need MenuRow to scroll itself into view.
    ownScrollKeeping: Boolean = false,
    // A job's progress (CatalogItem.progress): a thin bar under the title, the title then one line so
    // the row keeps its height. Null: not a job.
    progress: Float? = null,
    // How that job's bar moves (CatalogItem.progressLook, mytop-project/tracker#643); a finished job's row, which has no
    // bar, draws its check or cross beside the title.
    progressLook: dev.droidtop.library.settings.JobLook? = dev.droidtop.library.settings.JobLook.of(progress),
    // A job counted in parts (CatalogItem.progressParts): its bar in that many segments (mytop-project/tracker#738).
    progressParts: Int = 0,
    // A job's compact status (CatalogItem.progressIcon/progressValue, mytop-project/tracker#886): the icon before the bar
    // and the fixed-width value after it ("1.2/3.4 GB").
    progressIcon: dev.droidtop.library.settings.JobIcon? = null,
    progressValue: String? = null,
    // One status glyph beside the title (CatalogItem.statusMark, mytop-project/tracker#644): a plugin that needs you.
    statusMark: dev.droidtop.library.settings.StatusMark? = null,
    // A leading picture the caller draws (an app's own icon in the task manager's list); [accent] and
    // [icon] win when given, since a row carries one leading mark at most.
    leading: (@Composable () -> Unit)? = null,
    // A short tag on the row beside its title (CatalogItem.chip, one of RowTag's words): "Unofficial". A fact, drawn on
    // the row, not a tooltip.
    chip: String? = null,
    // The tag's tone (RowTag.tone): a red "Incompatible with your version" (mytop-project/tracker#932); neutral when null.
    chipTone: NoticeTone? = null,
    // The value drawn as a state chip (ChoiceItem.toned): in [valueTone]'s colours, or neutral when it has none
    // (mytop-project/tracker#519).
    valueChip: Boolean = false,
    // The value is a place (a folder, a path): one line, cut in the middle, so its start (the volume) and its end
    // (the folder that is the game) both show (mytop-project/tracker#672).
    valuePath: Boolean = false,
    valueTone: NoticeTone? = null,
    // The row has Info (a sentence beyond its title): a 20dp glyph says so, and a screen reader hears
    // "More info available" (docs/SPEC.md 7k, "Explanations").
    info: Boolean = false,
    // A tap on the info glyph: Info, never the row's own action. Without it the glyph was part of the row, so a tap
    // meant to read about an armed confirm row confirmed it (rig, build 1908, trusting a plugin origin).
    // Some surfaces already provide a status line and need only the accessible
    // bar. Suppress both the explicit value and the selected-row percentage.
    showProgressValue: Boolean = true,
    onInfo: (() -> Unit)? = null,
) {
    val words = menuRowWords(title)
    val spokenSwitchState = switchOn?.let { if (it) words.on else words.off }
    val decreaseLabel = words.decrease
    val increaseLabel = words.increase
    val window = LocalShellWindow.current
    val columnWidth = LocalValueColumnWidth.current
    val fontScale = LocalDensity.current.fontScale
    // A value stepped by two touch arrows ([AdjustArrow]) where fingers are the input.
    val touchStepper = value != null && adjustable && onAdjust != null && window.touchFirst
    val frame = modifier
        .gamingMenuRowFrame(
            selected = selected,
            minHeight = if (uniformHeight) uniformRowHeight(uniformSummaryLines) else minHeight,
            ownScrollKeeping = ownScrollKeeping,
        )
        .then(if (switchOn != null) Modifier.semantics {
            stateDescription = spokenSwitchState!!
            if (onClick != null && switchIsToggle) {
                role = Role.Switch
                toggleableState = ToggleableState(switchOn)
            }
        } else Modifier)
        // Touch works on every row, always -- the shell is
        // gamepad-first, never gamepad-only.
        .then(
            when {
                onClick != null && onLongClick != null -> Modifier.padRow(onClick = onClick, onLongClick = onLongClick)
                onClick != null -> Modifier.padRow(onClick = onClick)
                else -> Modifier
            },
        )
        .padding(horizontal = 16.dp, vertical = window.rowVerticalPadding)

    val hasLeadingMark = accent != null || icon != null || iconFile != null || iconLetter != null ||
        LocalCatalogVisuals.current.namedGlyph(glyphName) != null || leading != null
    val leadingMark: @Composable () -> Unit = {
        if (accent != null) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(32.dp)
                    .clip(Corners.Icon)
                    .background(accent),
            )
            Spacer(Modifier.width(12.dp))
        } else if (icon != null || iconFile != null || iconLetter != null || LocalCatalogVisuals.current.namedGlyph(glyphName) != null) {
            CatalogGlyph(
                LocalCatalogVisuals.current,
                icon,
                iconFile,
                tint = if (selected) MenuTokens.OnSurface else MenuTokens.OnSurfaceMuted,
                modifier = Modifier.size(24.dp),
                glyphName = glyphName,
                letter = iconLetter,
            )
            Spacer(Modifier.width(16.dp))
        } else if (leading != null) {
            leading()
            Spacer(Modifier.width(16.dp))
        }
    }

    val titleColumn: @Composable (Modifier) -> Unit = { columnModifier ->
        Column(columnModifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GamingRowTitle(
                    title = title,
                    danger = danger,
                    maxLines = when {
                        progress != null || progressLook != null || chip != null -> 1
                        // Past 130 percent text a phone-width row cannot fit a two-word name in two lines beside its
                        // switch or value; a third line keeps it whole and the row grows.
                        fontScale > LARGE_TEXT_SCALE -> 3
                        else -> 2
                    },
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (progress == null && progressLook != null) {
                    Spacer(Modifier.width(Space.Sm))
                    dev.droidtop.ui.shared.JobMark(progressLook, shellJobColors())
                }
                if (statusMark != null) {
                    Spacer(Modifier.width(Space.Sm))
                    dev.droidtop.ui.shared.StatusGlyph(statusMark, MenuTokens.Accent)
                }
                if (chip != null) {
                    Spacer(Modifier.width(Space.Sm))
                    // Capped, so a tag never takes the title's room (mytop-project/tracker#677); the words are RowTag's.
                    val palette = LocalNoticePalette.current
                    StatusChip(
                        chip,
                        ink = chipTone?.let { palette.on(it) } ?: MenuTokens.OnSurface,
                        fill = chipTone?.let { palette.plate(it) } ?: MenuTokens.SurfaceSelected,
                        modifier = Modifier.widthIn(max = ROW_TAG_MAX_WIDTH),
                    )
                }
            }
            if (progress != null) {
                GamingJobProgress(
                    fraction = progress,
                    look = progressLook ?: requireNotNull(dev.droidtop.library.settings.JobLook.of(progress)),
                    parts = progressParts,
                    leading = if (progressIcon != null) {
                        { JobIconGlyph(progressIcon, MenuTokens.OnSurfaceMuted, Modifier.size(16.dp)) }
                    } else null,
                    trailing = when {
                        !showProgressValue -> null
                        progressValue != null -> {
                            { CompactValue(progressValue, MaterialTheme.typography.labelSmall.tabularFigures(), MenuTokens.OnSurfaceMuted) }
                        }
                        selected && progress >= 0f && progressLook == dev.droidtop.library.settings.JobLook.ACTIVE -> {
                            {
                                Text(
                                    "${(progress * 100).toInt()}%",
                                    color = MenuTokens.OnSurfaceMuted,
                                    style = MaterialTheme.typography.labelSmall.tabularFigures(),
                                    maxLines = 1,
                                )
                            }
                        }
                        else -> null
                    },
                )
            }
            // Wraps in full: rows grow with their text, so nothing is cut
            // (owner, tracker#154). The Info sheet still shows the row whole.
            subtitle?.takeIf { !uniformHeight || uniformSummaryLines > 0 }?.let {
                GamingRowSubtitle(it, maxLines = if (uniformHeight) uniformSummaryLines else subtitleLines)
            }
        }
    }

    // The slider and the value. [stacked]: on their own line under the title, the slider taking the line's room and
    // the value its own, so neither is squeezed to share a phone's width with the title.
    val controls: @Composable RowScope.(Boolean) -> Unit = { stacked ->
        if (sliderFraction != null) {
            if (!stacked) Spacer(Modifier.width(16.dp))
            ShellSlider(sliderFraction, selected, if (stacked) Modifier.weight(1f) else Modifier.width(SLIDER_WIDTH))
        }
        if (value != null) {
            if (!stacked || sliderFraction != null) Spacer(Modifier.width(16.dp))
            // One shared column across the screen's rows (content-sized to
            // the widest value, so the arrows line up), else per-row. Beside the title the value takes no more than
            // its share of the row ([valueShare]); on its own line it has the line.
            val share = if (stacked) Modifier else Modifier.valueShare()
            val valueLines = if (uniformHeight) MenuTokens.UniformValueMaxLines else MenuTokens.ValueMaxLines
            val valueColor = when {
                placeholder -> MenuTokens.Placeholder
                selected -> MenuTokens.OnSurface
                else -> MenuTokens.Value
            }
            if (touchStepper) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = share.then(if (columnWidth != null) Modifier.width(columnWidth + window.pressTarget * 2) else Modifier),
                ) {
                    AdjustArrow("‹", decreaseLabel) { onAdjust!!(-1) }
                    if (valueChip) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = if (columnWidth != null) Modifier.weight(1f) else Modifier,
                        ) { ValueChip(value, valueTone) }
                    } else {
                        Text(
                            value,
                            color = valueColor,
                            style = TypeRole.value,
                            textAlign = if (columnWidth != null) TextAlign.Center else TextAlign.Unspecified,
                            maxLines = valueLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (columnWidth != null) {
                                Modifier.weight(1f)
                            } else {
                                Modifier.widthIn(max = MenuTokens.ValueColumnMaxWidth)
                            },
                        )
                    }
                    AdjustArrow("›", increaseLabel) { onAdjust!!(+1) }
                }
            } else if (valueChip) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = share.then(
                        if (columnWidth != null) {
                            Modifier.widthIn(min = columnWidth, max = MenuTokens.ValueColumnMaxWidth)
                        } else {
                            Modifier.widthIn(min = MenuTokens.ValueColumnMinWidth, max = MenuTokens.ValueColumnMaxWidth)
                        },
                    ),
                ) {
                    if (selected && adjustable) Text("‹ ", color = valueColor, style = TypeRole.value)
                    ValueChip(value, valueTone)
                    if (selected && adjustable) Text(" ›", color = valueColor, style = TypeRole.value)
                }
            } else {
                GamingRowValue(
                    value = if (selected && adjustable) "‹ $value ›" else value,
                    ink = valueColor,
                    maxLines = valueLines,
                    path = valuePath,
                    modifier = share.then(
                        if (columnWidth != null) {
                            // The shared width is a minimum, not a box: a value measured narrower than it draws
                            // (the rig wrapped "Review" as "Revie/w", mytop-project/tracker#480) still gets the room it needs.
                            Modifier.widthIn(min = columnWidth, max = MenuTokens.ValueColumnMaxWidth)
                        } else {
                            Modifier.widthIn(min = MenuTokens.ValueColumnMinWidth, max = MenuTokens.ValueColumnMaxWidth)
                        },
                    ),
                )
            }
        }
    }

    val endMarks: @Composable RowScope.() -> Unit = {
        if (switchOn != null) {
            Spacer(Modifier.width(16.dp))
            // In the shared value column, so switches line up with the
            // values of the rows around them. Not in a phone-width window: there the column's width is the title's
            // room at large text, and the switch's right edge lines up with the values without it.
            Box(
                modifier = Modifier.valueShare().then(columnWidth?.takeIf { !window.compact }?.let { Modifier.width(it) } ?: Modifier),
                contentAlignment = Alignment.CenterEnd,
            ) { ShellSwitch(switchOn) }
        }
        if (info) {
            Spacer(Modifier.width(8.dp))
            Icon(
                MaterialSymbols.info,
                contentDescription = "More info available",
                tint = MenuTokens.OnSurfaceMuted,
                modifier = if (onInfo != null) {
                    Modifier
                        .clip(Corners.Pill)
                        .padRow(onClick = onInfo)
                        .size(if (window.touchFirst) window.pressTarget else 20.dp)
                        .wrapContentSize()
                        .size(20.dp)
                } else {
                    Modifier.size(20.dp)
                },
            )
        }
        if (chevron) {
            Spacer(Modifier.width(8.dp))
            Text("›", color = MenuTokens.Placeholder, style = MaterialTheme.typography.bodyLarge)
        }
    }

    val oneLine: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            leadingMark()
            titleColumn(Modifier.weight(1f))
            controls(false)
            endMarks()
        }
    }

    // Only a slider or a touch stepper can crowd the title out: everything else in the value column is capped at its
    // share of the row. Those rows measure their room and, where the title would get less than
    // [ROW_TITLE_MIN_WIDTH] at the current text size, put the controls on a line of their own under it.
    if (sliderFraction == null && !touchStepper) {
        Box(frame, contentAlignment = Alignment.CenterStart) { oneLine() }
        return
    }
    val leadingRoom = when {
        accent != null -> 16.dp
        hasLeadingMark -> 40.dp
        else -> 0.dp
    }
    val controlsRoom = (if (sliderFraction != null) SLIDER_WIDTH + 16.dp else 0.dp) +
        (if (value != null) 16.dp + (columnWidth ?: MenuTokens.ValueColumnMinWidth) + (if (touchStepper) window.pressTarget * 2 else 0.dp) else 0.dp)
    BoxWithConstraints(frame, contentAlignment = Alignment.CenterStart) {
        val stacked = rowControlsStack(maxWidth, leadingRoom, controlsRoom, fontScale)
        if (!stacked) {
            oneLine()
        } else {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    leadingMark()
                    titleColumn(Modifier.weight(1f))
                    endMarks()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth().padding(start = leadingRoom, top = Space.Sm),
                ) { controls(true) }
            }
        }
    }
}

/**
 * Whether a row [width] wide puts its slider or touch stepper ([controls] of room) on a line of its own under its
 * title: when beside them the title, after its [leading] mark, would get less than [ROW_TITLE_MIN_WIDTH] at
 * [fontScale]. A phone's width does this at any text size; a wide window only at very large text. Pure.
 */
internal fun rowControlsStack(width: Dp, leading: Dp, controls: Dp, fontScale: Float): Boolean =
    width - leading - controls < ROW_TITLE_MIN_WIDTH * fontScale.coerceAtLeast(1f)

/** A slider's length beside its row's title. On a line of its own under the title it takes the line. */
private val SLIDER_WIDTH = 120.dp

/**
 * The least width a row's title gets beside a slider or touch stepper, at text size 100 percent (it grows with the
 * text): room for a two-word setting name on one line, so a title is never cut to a word or a letter a line.
 */
private val ROW_TITLE_MIN_WIDTH = 140.dp

/** The text size past which a row's title may take a third line. */
private const val LARGE_TEXT_SCALE = 1.3f

/**
 * The shell's one status chip (DroidDeck's Chip, ui/FrontEndWidgets.kt at 9310d19): a fact in
 * small capitals on a pill of [fill] with a hairline of its own [ink], so it reads over art and
 * over a page alike. A capsule's corner marks and a place's header facts are both this chip.
 */
/** A setting's value as a state chip: [tone]'s plate and text, or the neutral chip when it has none. */
@Composable
private fun ValueChip(text: String, tone: NoticeTone?) {
    val palette = LocalNoticePalette.current
    if (tone == null) {
        StatusChip(text, ink = MenuTokens.OnSurface, fill = MenuTokens.SurfaceSelected)
    } else {
        StatusChip(text, ink = palette.on(tone), fill = palette.plate(tone))
    }
}

@Composable
fun StatusChip(text: String, ink: Color, fill: Color, modifier: Modifier = Modifier) {
    Text(
        text.labelCase(),
        color = ink,
        style = TypeRole.eyebrow,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(fill, Corners.Pill)
            .border(1.dp, ink.copy(alpha = 0.3f), Corners.Pill)
            .padding(horizontal = Space.Sm, vertical = Space.Hair),
    )
}

/**
 * One side of a touch-adjustable row's value: the arrow the row already
 * draws, given a real 48dp target around it. It steps the value through
 * the same [adjustCatalogItem] path Left/Right does -- the arrow is a
 * second way in, never a second definition.
 */
@Composable
private fun AdjustArrow(glyph: String, label: String, onPress: () -> Unit) {
    Box(
        modifier = Modifier
            .size(LocalShellWindow.current.pressTarget)
            .clip(Corners.Pill)
            .padRow(onClick = onPress)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick { onPress(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium)
    }
}

/** The widest a row's tag ([MenuRow]'s chip) may draw: room for "Anti-features" at the label size, never more. */
private val ROW_TAG_MAX_WIDTH = 120.dp
