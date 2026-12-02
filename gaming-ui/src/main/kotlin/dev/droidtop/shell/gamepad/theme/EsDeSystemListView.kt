package dev.droidtop.shell.gamepad.theme

import dev.droidtop.shell.gamepad.padRow
import dev.droidtop.shell.gamepad.input.PadCadence
import dev.droidtop.shell.gamepad.input.onPad
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.droidtop.library.EsDeArtwork
import dev.droidtop.library.GameMediaLocator
import dev.droidtop.library.theme.EsDeCollectionKind
import dev.droidtop.library.theme.EsDeCarouselPlacement
import dev.droidtop.library.theme.EsDeImageTypes
import dev.droidtop.library.theme.EsDeCarouselType
import dev.droidtop.library.theme.EsDeGridConfig
import dev.droidtop.library.theme.EsDeGridLayout
import dev.droidtop.library.theme.EsDeHorizontalAlign
import dev.droidtop.library.theme.EsDeLetterCase
import dev.droidtop.library.theme.EsDePrimaryAlignment
import dev.droidtop.library.theme.EsDeVerticalAlign
import dev.droidtop.library.theme.EsDeSelectorLayer
import dev.droidtop.library.theme.EsDeTextListConfig
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.existingPathOrNull
import dev.droidtop.library.theme.strOrNull
import dev.droidtop.library.theme.esDeCarouselConfig
import dev.droidtop.library.theme.esDeEntryLabel
import dev.droidtop.library.theme.esDeGridConfig
import dev.droidtop.library.theme.esDeGridItemCenter
import dev.droidtop.library.theme.esDeGridScrollRow
import dev.droidtop.library.theme.esDeHorizontalReturnLengthPx
import dev.droidtop.library.theme.esDeHorizontalScrollSpeedPxPerSec
import dev.droidtop.library.theme.esDeHorizontalScrollState
import dev.droidtop.library.theme.esDeIndicatorPrefix
import dev.droidtop.library.theme.esDeTextListConfig
import dev.droidtop.library.theme.layoutEsDeCarousel
import dev.droidtop.library.theme.layoutEsDeGrid
import dev.droidtop.library.theme.layoutEsDeTextList
import dev.droidtop.shell.gamepad.esDeSwipeSteps
import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One item [EsDeSystemListView] can browse -- deliberately generic (not
 * tied to [dev.droidtop.library.LibraryEntry]) so both the Games system
 * list and a per-system game list (real, wired in
 * `GamepadShell.kt`'s `GamesSection` for themes with a real gamelist
 * list widget -- e.g. Art Book Next's own `<textlist>`/`<grid>`) reuse
 * the same real theme-driven renderers. Deliberately carries no per-item
 * chrome of its own -- no count line, no accent color -- because a real
 * ES-DE list widget draws an item as its own artwork (or its name as
 * text) plus whatever background/selector layers the THEME asked for,
 * and anything droidtop adds on top of that occupies a surface the theme
 * was meant to own.
 */
data class EsDeListItem(
    val key: String,
    val label: String,
    val logoPath: String?,
    val onSelect: () -> Unit,
    // Real ES-DE textlist `indicators`: a favorite gets a leading marker
    // before its name (GamelistBase.cpp:916-926). Always false for a
    // system-list item -- real ES-DE has no favorite concept for systems
    // either.
    val favorite: Boolean = false,
    // Real `TextListEntryType::SECONDARY`, which is what selects the
    // `secondaryColor`/`selectedSecondaryColor`/
    // `selectedSecondaryBackgroundColor` half of a textlist's real color
    // scheme. In real ES-DE exactly one thing is secondary: a FOLDER
    // entry in a gamelist (GamelistBase.cpp:955-958; system-view entries
    // are unconditionally PRIMARY, SystemView.cpp:888). droidtop's ROM
    // scan is flat and produces no folder entries at all yet, so nothing
    // sets this today -- the same standing gap the `folder` badge slot
    // documents. It is modeled rather than omitted because the color
    // rule that reads it is real, and half-implementing that rule would
    // silently paint folders in the wrong color the day folders land.
    val isSecondary: Boolean = false,
    /**
     * Which kind of system this entry IS, for the two real per-collection
     * letter-case properties (see [EsDeCollectionKind]). Only a system-view
     * entry is ever anything but NONE -- ES-DE picks between the two
     * properties per system in SystemView.cpp:835-849.
     */
    val collectionKind: EsDeCollectionKind = EsDeCollectionKind.NONE,
    /**
     * The system this entry's game really comes from, set only while a
     * COLLECTION's gamelist is being shown -- real ES-DE's
     * `getSourceFileData()->getSystem()->getName()`, which feeds the
     * `systemNameSuffix` " [SYSTEM]" label (GamelistBase.cpp:789-806). Null
     * outside a collection, which is the same condition as ES-DE's own
     * `isCollection && mSystemNameSuffix` guard.
     */
    val sourceSystemName: String? = null,
    // Where this item's game keeps its scraped media, so a carousel or
    // grid that declared an `<imageType>` can resolve THAT type instead of
    // always showing [logoPath]. Null for a system-list item (a system has
    // no per-game media) and for any game with no ES-DE media layout.
    // See dev.droidtop.library.GameMediaLocator.
    val mediaLocator: GameMediaLocator? = null,
)

/**
 * The image a `carousel`/`grid` entry should draw, honouring the
 * element's own `<imageType>`.
 *
 * Real ES-DE, ported from GridComponent.h:490-522 (CarouselComponent.h:
 * 548-580 is the same code): walk the declared types in the THEME's
 * order, take the first that has a file, and stop; `none` breaks the loop
 * immediately, which is the theme explicitly asking for the game's name
 * as text instead of an image.
 *
 * [defaultImage] is the element's own real `defaultImage` property, and it
 * is the LAST link of the chain in both real views:
 * `CarouselComponent::onDemandTextureLoad` (CarouselComponent.h:578-579,
 * `GridComponent`'s copy is identical) assigns it whenever the type walk
 * produced nothing, and the system view assigns it per entry the same way
 * (SystemView.cpp:615-618 reads it, :868/:880 puts it on every entry) so
 * that a system with no logo art of its own still draws something. That
 * makes it the answer to droidtop's most common real case: a system whose
 * `${system.theme}` logo the theme doesn't ship. The item's own name is
 * drawn as text only when this is null too.
 *
 * When the walk finds nothing, the chain ENDS at [defaultImage] and then
 * at the item's own name as text. It does NOT fall back to [logoPath] --
 * the entry's single pre-resolved artwork -- which is what droidtop used
 * to do. That divergence was removed deliberately: real ES-DE's
 * `CarouselComponent::onDemandTextureLoad` (CarouselComponent.h:549-580,
 * `GridComponent::onDemandTextureLoad` at GridComponent.h:447-520 is the
 * same code) runs the type walk, breaks on `none`, and then assigns
 * `entry.data.defaultImagePath` and nothing else
 * (CarouselComponent.h:577-578). A theme that asks for a marquee and
 * gets a cover instead is not showing the theme, and "our scraper mostly
 * writes covers" is a scraper gap, not a renderer rule.
 *
 * [gamelist] is real ES-DE's own `mGamelistView` gate, and it carries the
 * OTHER half of the same function: an undeclared `<imageType>` in a
 * gamelist is not "no image type", it is `marquee`
 * (CarouselComponent.h:485-486, GridComponent.h:452-453 both
 * `emplace_back("marquee")` on an empty list before the walk). A SYSTEM
 * carousel never reaches any of this -- its entries arrive with their
 * logo already assigned, so ES-DE's own `if (entry.data.imagePath == "")`
 * guard (CarouselComponent.h:549) skips the whole block -- which is why
 * [logoPath] is still the answer there.
 */
internal fun EsDeListItem.esDePrimaryImage(
    imageTypes: List<String>,
    defaultImage: String?,
    gamelist: Boolean,
): String? {
    // A system-view entry keeps its logo: ES-DE's walk is guarded on an
    // entry whose image path is still empty, and a system entry's never is.
    if (!gamelist) return logoPath ?: defaultImage
    // CarouselComponent.h:485-486 / GridComponent.h:452-453.
    val declared = imageTypes.ifEmpty { listOf("marquee") }
    val untilNone = declared.takeWhile { it != "none" }
    val resolved = mediaLocator?.let { EsDeArtwork.resolveImageTypes(it, untilNone) }
    // CarouselComponent.h:577-578: the chain's last link, for a hit and a
    // miss alike, is the element's own declared default.
    return resolved ?: defaultImage
}

/** One game's worked-out image for a gamelist: [path] null is a real miss. */
private class ResolvedImage(val path: String?)

/**
 * [EsDeSystemListView]'s per-game answers, filled off the main thread and
 * read in composition. [generation] is the [EsDeArtwork.mediaGeneration]
 * the whole map was last worked out against.
 */
private class ResolvedImages {
    val paths = java.util.concurrent.ConcurrentHashMap<GameMediaLocator, ResolvedImage>()

    @Volatile
    var generation = -1L
}

/** How many games one IO hop resolves before the list is redrawn with them. */
private const val RESOLVE_CHUNK = 256

/**
 * Renders [items] using whichever real shape the loaded theme's
 * [element] actually declares (carousel/grid/textlist), or a sensible
 * built-in carousel fallback when no theme/element is loaded. The
 * *shape itself* is theme data (ES-DE's own convention, checked against a
 * theme.xml: a view declares exactly one of
 * `<carousel>`/`<grid>`/`<textlist>`), not an app-level choice.
 */
@Composable
fun EsDeSystemListView(
    element: EsDeThemeElement?,
    items: List<EsDeListItem>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier = Modifier,
    onFocusedIndexChanged: (Int) -> Unit = {},
    // Real ES-DE `mGamelistView` -- true when this list is browsing GAMES
    // rather than systems. It decides both halves of the per-entry image
    // chain; see [esDePrimaryImage].
    gamelist: Boolean = false,
    // ES-DE's `mCamOffset` (CarouselComponent.h's own animated cursor
    // position): the continuous, fractional entry the primary component is
    // currently scrolled to. The system view's element layer is translated
    // by it (SystemView.cpp:1624-1637), so the whole screen moves in
    // lockstep with the carousel rather than on an animation of its own --
    // which is why it is reported out of the widget that owns it instead
    // of being re-derived. Only the carousel has one: droidtop's grid
    // delegates its cursor to LazyVerticalGrid's focus traversal and the
    // textlist steps its cursor instantly, so neither animates between
    // entries for a layer to follow.
    onCamOffsetChanged: ((Float) -> Unit)? = null,
    // Where the cursor starts: the entry the person last had focused in this
    // list, so a view rebuilt on Back lands where they left it rather than
    // on the first entry (mytop-project/tracker#642). Clamped to the entries.
    initialFocusIndex: Int = 0,
) {
    // Real ES-DE `fontSize`/`itemSize`/`itemSpacing` etc. are fractions of
    // the THEMED area (see LocalEsDeThemedAreaSize's own doc comment for
    // why that's not the same as the physical device screen). Null only
    // at the real "no active theme" fallback call site (GamepadShell.kt),
    // which has no themed area to be faithful to at all -- falls back to
    // the raw device screen via LocalConfiguration there, same as before
    // this composition local existed.
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val themedArea = LocalEsDeThemedAreaSize.current
    val resolvedWidth = themedArea?.width ?: configuration.screenWidthDp.dp
    val resolvedHeight = themedArea?.height ?: configuration.screenHeightDp.dp
    // Real `imageType` on the two primary elements that accept it
    // (`carousel` and `grid`; `textlist` has no image at all, and real
    // ES-DE's schema does not give it the property either). Resolved once
    // here, at the single dispatch point, rather than inside both widgets
    // -- one mechanism, and the per-item filesystem lookups are memoised
    // for as long as this list is composed rather than repeated per frame.
    //
    // Real ES-DE gates this on being a GAMELIST view (`mGamelistView` in
    // CarouselComponent.h:1367 / GridComponent.h:988) -- a SYSTEM carousel
    // shows system logos, which are theme art, not scraped game media. The
    // gate here is the same fact expressed through the data: a system-list
    // item carries no [EsDeListItem.mediaLocator], so nothing resolves and
    // its logo is kept.
    val imageTypes = remember(element) {
        if (element?.type == "carousel" || element?.type == "grid") {
            EsDeImageTypes.forPrimaryElement(element.valueOrNull<EsDeThemeValue.Str>("imageType")?.value)
        } else {
            emptyList()
        }
    }
    // Real `defaultImage` on `carousel`/`grid` -- the last link of the
    // per-entry image chain, see [esDePrimaryImage]. Real ES-DE checks the
    // file exists at theme-apply time (SystemView.cpp:615-617) and again
    // before drawing (CarouselComponent.h:343-344), so a theme pointing at
    // a missing file falls through to text rather than to a blank.
    val defaultImage = remember(element) {
        if (element?.type == "carousel" || element?.type == "grid") {
            element.existingPathOrNull("defaultImage")
        } else {
            null
        }
    }
    // A gamelist ALWAYS runs the chain, even with no `imageType` and no
    // `defaultImage` declared, because the implicit list is `marquee`
    // there and a miss must reach text rather than the pre-resolved
    // artwork. A system list only has work to do when the theme declared
    // a `defaultImage` for its logo-less systems, and that work touches
    // no disk.
    //
    // A gamelist's chain is a media lookup per game, and the list is the
    // WHOLE list ("All games" is the whole library), republished every
    // 250 ms while a walk runs. So it never runs in composition: each
    // game's answer is worked out once, on the IO dispatcher, kept in
    // [images] under its media locator, and composition only reads what
    // is already known. A game not worked out yet draws what a miss
    // draws (the default image, else its name) for the moment it takes.
    // The answers are kept across republishes and worked out again only
    // when the media folders themselves changed (EsDeArtwork's
    // mediaGeneration), so a walk's republish costs the new games alone.
    val images = remember(imageTypes, defaultImage) { ResolvedImages() }
    var imagesVersion by remember(images) { mutableIntStateOf(0) }
    if (gamelist) {
        LaunchedEffect(items, images) {
            val generation = EsDeArtwork.mediaGeneration
            val stale = images.generation != generation
            val pending = items.asSequence()
                .filter { it.mediaLocator != null && (stale || !images.paths.containsKey(it.mediaLocator)) }
                .distinctBy { it.mediaLocator }
                .toList()
            // In chunks, each drawn as it lands: a cancelled run (the
            // list changed again) keeps every chunk it finished.
            for (chunk in pending.chunked(RESOLVE_CHUNK)) {
                withContext(Dispatchers.IO) {
                    for (item in chunk) {
                        images.paths[item.mediaLocator!!] =
                            ResolvedImage(item.esDePrimaryImage(imageTypes, defaultImage, gamelist = true))
                    }
                }
                imagesVersion++
            }
            images.generation = generation
        }
    }
    val typedItems = remember(items, imageTypes, defaultImage, gamelist, imagesVersion) {
        when {
            gamelist -> items.map { item ->
                val known = item.mediaLocator?.let { images.paths[it] }
                item.copy(logoPath = known?.path ?: defaultImage)
            }
            defaultImage == null -> items
            else -> items.map { item ->
                item.copy(logoPath = item.esDePrimaryImage(imageTypes, defaultImage, gamelist = false))
            }
        }
    }
    when (element?.type) {
        // The grid doesn't get onFocusedIndexChanged wired through -- it
        // still delegates its cursor to LazyVerticalGrid's own focus
        // traversal and has no single cursor of its own to report.
        "grid" -> EsDeGrid(element, typedItems, firstItemFocus, modifier, resolvedWidth, resolvedHeight, gamelist = gamelist, initialFocusIndex = initialFocusIndex)
        // textlist DOES get onFocusedIndexChanged now: it owns its own
        // cursor (real TextListComponent architecture, see EsDeTextList),
        // so a theme whose system view is a textlist rather than a
        // carousel gets the same real per-system theme reloading.
        "textlist" -> EsDeTextList(
            element, items, firstItemFocus, modifier, onFocusedIndexChanged, resolvedWidth, resolvedHeight,
            gamelist = gamelist, initialFocusIndex = initialFocusIndex,
        )
        // "carousel", or no theme-declared element at all -- carousel is
        // ES-DE's own real default shape and the one droidtop already
        // shipped, so it's the honest fallback rather than an arbitrary one.
        else -> EsDeCarousel(
            element, typedItems.map { item ->
                EsDeCarouselEntry(item.key, item.label, item.logoPath, item.onSelect, item.collectionKind, item.sourceSystemName)
            }, firstItemFocus, modifier, onFocusedIndexChanged,
            resolvedWidth, resolvedHeight, onCamOffsetChanged, initialFocusIndex,
            itemFontFamily = element?.let { themeFontFamily(it) },
            spokenList = { index -> Modifier.esDeSpokenList(typedItems, index) },
            image = { request ->
                AsyncImage(
                    model = request.path,
                    contentDescription = null,
                    contentScale = request.contentScale,
                    alignment = request.alignment,
                    filterQuality = request.filterQuality,
                    colorFilter = request.colorFilter,
                    modifier = request.modifier,
                )
            },
        )
    }
}

/** Real `letterCase` parsing, shared by every list widget (real ES-DE's own four values). */
internal fun esDeLetterCaseOf(value: String?): EsDeLetterCase = when (value) {
    "uppercase" -> EsDeLetterCase.UPPERCASE
    "lowercase" -> EsDeLetterCase.LOWERCASE
    "capitalize" -> EsDeLetterCase.CAPITALIZE
    else -> EsDeLetterCase.NONE
}

/**
 * Real ES-DE `<textlist>` rendering -- a port of
 * `TextListComponent<T>::render()`, with the arithmetic living in
 * [layoutEsDeTextList]/[esDeTextListConfig] (runtime-common's own
 * `EsDeTextListLayout.kt`) so it can be unit tested off-device.
 *
 * ES-DE draws a FIXED window of rows (its own `startEntry`/`screenCount`
 * arithmetic) with ONE selector bar positioned at
 * `(cursor - startEntry) * entrySize + selectorVerticalOffset`, not a
 * scrolling list where the highlight is a per-row background, and so does
 * this. With that model, the real selector (`selectorWidth`/
 * `selectorHeight`/`selectorHorizontalOffset`/`selectorVerticalOffset`/
 * `selectorColor`/`selectorColorEnd`/`selectorGradientType`/
 * `selectorImagePath`), the real primary/secondary and selected/
 * selected-secondary color pairs, the real selected-row background
 * (`selectedBackgroundColor`/`selectedSecondaryBackgroundColor`/
 * `selectedBackgroundMargins`/`selectedBackgroundCornerRadius`), the real
 * `horizontalMargin`, the full real `letterCase` set and the real
 * `indicators` prefix all render.
 *
 * Horizontal row padding is ES-DE's `horizontalMargin`, whose default is
 * zero.
 *
 * Honestly still unimplemented, and NOT faked: the four
 * `textHorizontalScroll*` properties (real ES-DE scrolls a too-long row
 * horizontally rather than clipping it), `selectorImageTile` (a tiled
 * selector image needs a repeating image shader), `collectionIndicators`
 * (real ES-DE only shows those while a custom collection is being edited
 * IN the list, a mode droidtop has no equivalent of -- its collection
 * editor is a separate screen), and `fadeAbovePrimary`.
 */
@Composable
private fun EsDeTextList(
    element: EsDeThemeElement,
    items: List<EsDeListItem>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier,
    onFocusedIndexChanged: (Int) -> Unit,
    screenWidth: Dp,
    screenHeight: Dp,
    // Real ES-DE quicksysselect (mytop-project/tracker#43): Left/Right in a
    // GAMELIST textlist means "jump to the sibling system's gamelist",
    // the same convention the main system carousel and EsDeGrid's own
    // edge already have -- never "move within this list" (a vertical
    // textlist has no horizontal movement of its own to begin with). A
    // SYSTEM-level textlist (a theme that lists systems as text rather
    // than a carousel) swallows Left/Right: droidtop has no established
    // meaning for them there, and no theme to verify one against.
    gamelist: Boolean = false,
    initialFocusIndex: Int = 0,
) {
    // Real ES-DE default font size for a textlist. Fraction of the THEMED
    // area (see EsDeSystemListView's own screenWidth/screenHeight doc
    // comment), not a fixed 1080 reference.
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.045f
    val fontSizeDp = fontSizeFraction * esDeFontScreenSize(screenWidth, screenHeight).value
    val fontSizeSp = with(LocalDensity.current) { fontSizeDp.dp.toSp() }
    val rowFontFamily = themeFontFamily(element)

    var cursor by remember { mutableStateOf(initialFocusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }

    // Real `TextListComponent::input` -> `List::listInput`: the LIST owns
    // the cursor and the keys, rows are render output. Real ES-DE builds
    // its textlist with `ListLoopType::LIST_PAUSE_AT_END`, so unlike the
    // system carousel it deliberately does NOT wrap around.
    fun step(delta: Int): Boolean {
        if (items.isEmpty()) return true
        cursor = (cursor + delta).coerceIn(0, items.size - 1)
        onFocusedIndexChanged(cursor)
        android.util.Log.d("droidtop.input", "EsDeTextList.step delta=$delta index=$cursor")
        return true
    }

    BoxWithConstraints(
        modifier = (if (firstItemFocus != null) modifier.focusRequester(firstItemFocus) else modifier)
            .focusable()
            .esDeSpokenList(items, cursor)
            .clipToBounds()
            .esDeSwipeSteps(vertical = 1) { step(it) }
            .onPad(cadence = PadCadence.THEMED_LIST) { press ->
                when (press.action) {
                    GamepadAction.A -> {
                        items.getOrNull(cursor)?.onSelect?.invoke()
                        true
                    }
                    GamepadAction.UP -> step(-1)
                    GamepadAction.DOWN -> step(1)
                    // A gamelist leaves Left/Right to the sibling-system
                    // switch above it (GamesSection, GamepadShell.kt,
                    // tracker#43); a system list has no meaning for them.
                    GamepadAction.LEFT, GamepadAction.RIGHT -> !gamelist
                    else -> false
                }
            },
    ) {
        val listWidth = maxWidth.value
        val listHeight = maxHeight.value
        val config = remember(element, listWidth, listHeight, screenWidth, screenHeight, fontSizeDp) {
            esDeTextListConfig(
                element = element,
                width = listWidth,
                height = listHeight,
                screenWidth = screenWidth.value,
                screenHeight = screenHeight.value,
                fontSize = fontSizeDp,
            )
        }
        val window = layoutEsDeTextList(config, listHeight, cursor, items.size)

        // Real draw order (TextListComponent.h:331-345): the selector bar
        // first, every row on top of it.
        if (items.isNotEmpty() && window.startEntry < window.listCutoff) {
            val selectorModifier = Modifier
                .absoluteOffset(x = window.selectorX.dp, y = window.selectorY.dp)
                .size(width = config.selectorWidth.dp, height = config.selectorHeight.dp)
            if (config.selectorImagePath != null) {
                AsyncImage(
                    model = config.selectorImagePath,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    // Real `mSelectorImage.setColorShift(mSelectorColor)`
                    // -- a MULTIPLY over the image, not a replacement.
                    colorFilter = esDeImageColorFilter(
                        shift = colorOfPacked(config.selectorColor),
                        saturation = 1f,
                        brightness = 0f,
                        dimming = 1f,
                    ),
                    modifier = selectorModifier,
                )
            } else {
                val start = colorOfPacked(config.selectorColor)
                val end = colorOfPacked(config.selectorColorEnd)
                Box(
                    modifier = selectorModifier.background(
                        if (config.selectorColorGradientHorizontal) {
                            Brush.horizontalGradient(listOf(start, end))
                        } else {
                            Brush.verticalGradient(listOf(start, end))
                        },
                    ),
                )
            }
        }

        for (index in window.visibleIndices) {
            val item = items.getOrNull(index) ?: continue
            // Keyed by the entry, not the slot: a scroll by one row used to hand every slot the next entry's name, so
            // every row's text was laid out again; now a row moves with its entry and only its offset and the two
            // selection colors change (mytop-project/tracker#941, cause 4).
            key(item.key) {
                val selected = index == cursor
                // Real color selection (TextListComponent.h:373-384): the
                // primary/secondary pair is chosen by ENTRY TYPE, then the
                // selected variant of that pair by the cursor.
                val color = when {
                    item.isSecondary && selected -> config.selectedSecondaryColor
                    item.isSecondary -> config.secondaryColor
                    selected -> config.selectedColor
                    else -> config.primaryColor
                }
                val backgroundColor = when {
                    !selected -> 0L
                    item.isSecondary -> config.selectedSecondaryBackgroundColor
                    else -> config.selectedBackgroundColor
                }
                EsDeTextListRow(
                    item = item,
                    config = config,
                    color = colorOfPacked(color),
                    backgroundColor = colorOfPacked(backgroundColor),
                    fontSize = fontSizeSp,
                    fontFamily = rowFontFamily,
                    y = window.rowY(index).dp,
                    onSelect = {
                        cursor = index
                        onFocusedIndexChanged(index)
                        item.onSelect()
                    },
                )
            }
        }
    }
}

@Composable
private fun EsDeTextListRow(
    item: EsDeListItem,
    config: EsDeTextListConfig,
    color: Color,
    backgroundColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    y: Dp,
    onSelect: () -> Unit,
) {
    // Real name construction (GamelistBase.cpp:896-949): the indicator
    // prefix goes on first, and letterCase is applied to the whole
    // resulting string afterwards -- not the other way round.
    val label = esDeEntryLabel(
        name = esDeIndicatorPrefix(config.indicators, item.favorite) + item.label,
        letterCase = config.letterCase,
        collectionKind = item.collectionKind,
        letterCaseAutoCollections = config.letterCaseAutoCollections,
        letterCaseCustomCollections = config.letterCaseCustomCollections,
        systemNameSuffix = config.systemNameSuffix,
        letterCaseSystemNameSuffix = config.letterCaseSystemNameSuffix,
        sourceSystemName = item.sourceSystemName,
    )
    val marginStart = config.selectedBackgroundMarginsX
    val marginEnd = config.selectedBackgroundMarginsY
    val selectorHorizontalOffset = config.selectorHorizontalOffset
    val selectorHeight = config.selectorHeight
    val cornerRadius = config.selectedBackgroundCornerRadius
    val verticalOffset = config.selectorVerticalOffset
    val drawBackground = backgroundColor.alpha > 0f

    Box(
        modifier = Modifier
            .absoluteOffset(y = y)
            .fillMaxWidth()
            .height(config.entrySize.dp)
            .padding(horizontal = config.horizontalMargin.dp),
        contentAlignment = when (config.alignment) {
            EsDePrimaryAlignment.LEFT -> androidx.compose.ui.Alignment.CenterStart
            EsDePrimaryAlignment.CENTER -> androidx.compose.ui.Alignment.Center
            EsDePrimaryAlignment.RIGHT -> androidx.compose.ui.Alignment.CenterEnd
        },
    ) {
        Text(
            label,
            color = color,
            fontSize = fontSize,
            fontFamily = fontFamily,
            // Real ES-DE TextListComponent rows are strictly single-line
            // -- a long title is abbreviated (or horizontally scrolls,
            // its `textHorizontalScrolling` feature, not built here yet),
            // never wrapped, so a long title never paints over the next
            // row.
            // The row is built with a maxLength of the list's own width
            // (TextListComponent.h:209-213), and text that exceeds it
            // loses glyphs until an ellipsis fits (Font.cpp:1074-1078) --
            // so the end of a long title reads as cut on purpose rather
            // than as a word that stops mid-letter.
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier
                // Real selected-row background (TextListComponent.h:
                // 421-444): a rect exactly as wide as the row's own TEXT
                // plus its margins -- which is why this is drawn behind
                // the measured text node rather than as a row-wide
                // background -- offset by the selector's own horizontal
                // offset and drawn at the selector's height.
                .drawBehind {
                    if (!drawBackground) return@drawBehind
                    drawRoundRect(
                        color = backgroundColor,
                        topLeft = Offset(
                            (selectorHorizontalOffset - marginStart).dp.toPx(),
                            verticalOffset.dp.toPx(),
                        ),
                        size = Size(
                            size.width + (marginStart + marginEnd).dp.toPx(),
                            selectorHeight.dp.toPx(),
                        ),
                        cornerRadius = CornerRadius(cornerRadius.dp.toPx()),
                    )
                }
                // Real touch-input fix, reported directly: nothing in
                // Gaming mode responded to taps -- the list's own
                // container-level key handling only covers D-pad/gamepad.
                .padRow(onClick = onSelect),
        )
    }
}

/**
 * Real ES-DE `<grid>` rendering -- a port of
 * `GridComponent<T>::calculateLayout()`/`render()`, with the arithmetic
 * living in [layoutEsDeGrid]/[esDeGridConfig]/[esDeGridItemCenter]/
 * [esDeGridScrollRow] (runtime-common's own `EsDeGridLayout.kt`) so it
 * can be unit tested off-device.
 *
 * A grid entry in ES-DE is up to three stacked layers: a background, the
 * item image or its name as text, and the selector, which the theme
 * places above, between or below them via `selectorLayer`. That is what
 * this draws, in that order, with no tile chrome of its own: the surface
 * belongs to the theme's `backgroundColor`/`backgroundImage` and
 * `selectorColor`/`selectorImage` layers. Item spacing is AUTO-CALCULATED
 * from `itemScale` when a theme doesn't declare it, as in ES-DE.
 *
 * A system's item count is not drawn on the tile: ES-DE's mechanism for
 * it is a `systemdata` text element the theme places where it wants,
 * which droidtop renders.
 *
 * `imageType` is honored, through the same [esDePrimaryImage] the
 * carousel uses.
 *
 * `defaultImage`, `textBackgroundCornerRadius` and the
 * `imageColorEnd`/`imageGradientType`/`imageSelectedColorEnd`/
 * `imageSelectedGradientType` positional gradients are honored: see
 * [esDePrimaryImage] and [esDeColorShiftGradient].
 *
 * Honestly still unimplemented, and NOT faked: `imageCropPos`, the four
 * `textHorizontalScroll*` properties, and `fadeAbovePrimary`. Real ES-DE's own easing between
 * scroll rows and between item scales is not ported either -- the
 * resting positions are real, the motion between them is a plain Compose
 * animation.
 */
@Composable
private fun EsDeGrid(
    element: EsDeThemeElement,
    items: List<EsDeListItem>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier,
    screenWidth: Dp,
    screenHeight: Dp,
    // Same real quicksysselect convention as EsDeTextList's own
    // (mytop-project/tracker#43): a GAMELIST grid steps within its own row on
    // Left/Right same as always, but AT the row's edge, bubbles to the
    // sibling-system switch instead of doing nothing -- matching
    // GridPad's already-correct edge behaviour for droidtop's own
    // unthemed grids (GridPad.kt's own doc comment). A SYSTEM-level grid
    // keeps its previous always-consumed behaviour.
    gamelist: Boolean = false,
    initialFocusIndex: Int = 0,
) {
    val fontSizeFraction = element.valueOrNull<EsDeThemeValue.FloatValue>("fontSize")?.value ?: 0.045f
    val fontSizeSp = with(LocalDensity.current) { (fontSizeFraction * esDeFontScreenSize(screenWidth, screenHeight).value).dp.toSp() }
    val tileFontFamily = themeFontFamily(element)
    // Real `imageInterpolation` -- same real property, same two literals
    // as the carousel's; see esDeFilterQuality.
    val imageFilterQuality = esDeFilterQuality(element, "imageInterpolation") ?: FilterQuality.Low
    val imageFit = when (element.valueOrNull<EsDeThemeValue.Str>("imageFit")?.value) {
        "fill" -> ContentScale.FillBounds
        "cover" -> ContentScale.Crop
        else -> ContentScale.Fit
    }
    val imageCropAlignment = esDeCropAlignment(element, "imageCropPos")
    val config = remember(element, screenWidth, screenHeight) {
        esDeGridConfig(element, screenWidth.value, screenHeight.value)
    }

    var cursor by remember { mutableStateOf(initialFocusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val layout = remember(config, maxWidth, maxHeight) {
            layoutEsDeGrid(config, maxWidth.value, maxHeight.value)
        }

        val scrollRow = esDeGridScrollRow(layout, cursor)
        val animatedScrollRow by animateFloatAsState(
            targetValue = scrollRow,
            animationSpec = if (config.instantRowTransitions) snap() else tween(durationMillis = 250),
            label = "esDeGridScrollRow",
        )
        val scrollOffset = (config.itemSizeY + config.itemSpacingY) * animatedScrollRow

        // Real render window (GridComponent.h:692-728): whole rows only,
        // starting one row above the first visible one so a partially
        // scrolled row still draws.
        val visibleRows = kotlin.math.ceil(layout.visibleRows).toInt()
        val firstRow = kotlin.math.max(0, kotlin.math.ceil(animatedScrollRow).toInt() - 1)
        val startIndex = firstRow * layout.columns
        val endIndex = kotlin.math.min(items.size, startIndex + layout.columns * (visibleRows + 2))
        // Real draw order: every other entry first, the cursor's entry
        // last, so a scaled-up selected item is never overlapped by its
        // own neighbours.
        val drawOrder = (startIndex until endIndex).filter { it != cursor } +
            listOfNotNull(cursor.takeIf { it in startIndex until endIndex })

        // Real `GridComponent::input`: left/right step one entry, up/down
        // step a whole row. The GRID owns the cursor and the keys -- items
        // are render output with no focus identity of their own, the same
        // real architecture as the carousel and the textlist. This sits on
        // an inner full-size box rather than the outer one because the
        // column count it steps by is only known once the grid has been
        // measured.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (firstItemFocus != null) Modifier.focusRequester(firstItemFocus) else Modifier)
                .focusable()
                .esDeSpokenList(items, cursor)
                // A grid takes horizontal drags as columns and vertical
                // ones as whole rows, the same two meanings its own
                // Left/Right and Up/Down have.
                .esDeSwipeSteps(horizontal = 1, vertical = layout.columns) { delta ->
                    if (items.isNotEmpty()) {
                        cursor = (cursor + delta).coerceIn(0, items.size - 1)
                    }
                }
                .onPad(cadence = PadCadence.THEMED_LIST) { press ->
                    fun step(delta: Int): Boolean {
                        if (items.isNotEmpty()) cursor = (cursor + delta).coerceIn(0, items.size - 1)
                        android.util.Log.d("droidtop.input", "EsDeGrid.step delta=$delta index=$cursor")
                        return true
                    }
                    // Left/Right at a real edge of the current row: left to
                    // the sibling-system switch when this is a gamelist
                    // (tracker#43); consumed (a no-op) otherwise.
                    fun stepColumn(delta: Int): Boolean {
                        if (items.isEmpty()) return true
                        val atEdge = if (delta < 0) {
                            cursor % layout.columns == 0
                        } else {
                            cursor % layout.columns == layout.columns - 1 || cursor == items.lastIndex
                        }
                        if (!atEdge) cursor = (cursor + delta).coerceIn(0, items.size - 1)
                        android.util.Log.d("droidtop.input", "EsDeGrid.stepColumn delta=$delta atEdge=$atEdge index=$cursor")
                        return !atEdge || !gamelist
                    }
                    when (press.action) {
                        GamepadAction.A -> {
                            items.getOrNull(cursor)?.onSelect?.invoke()
                            true
                        }
                        GamepadAction.LEFT -> stepColumn(-1)
                        GamepadAction.RIGHT -> stepColumn(1)
                        GamepadAction.UP -> step(-layout.columns)
                        GamepadAction.DOWN -> step(layout.columns)
                        else -> false
                    }
                },
        ) {
            for (index in drawOrder) {
                val item = items.getOrNull(index) ?: continue
                // Keyed by the entry: the selected entry is drawn last, so slots by position changed entry on
                // every move (mytop-project/tracker#941).
                key(item.key) {
                    EsDeGridEntry(
                        item = item,
                        config = config,
                        layout = layout,
                        index = index,
                        scrollOffset = scrollOffset,
                        selected = index == cursor,
                        fontSize = fontSizeSp,
                        fontFamily = tileFontFamily,
                        imageContentScale = imageFit,
                        imageCropAlignment = imageCropAlignment,
                        imageFilterQuality = imageFilterQuality,
                        onSelect = {
                            cursor = index
                            item.onSelect()
                        },
                    )
                }
            }
        }
    }
}

/**
 * One grid entry: its real layers, drawn in real ES-DE's own order
 * (`GridComponent::render`'s per-entry block) -- the selector when
 * `selectorLayer` is `bottom`, then the background, then the selector
 * when it is `middle`, then the item itself, then the selector when it
 * is `top` (the real default).
 */
@Composable
private fun EsDeGridEntry(
    item: EsDeListItem,
    config: EsDeGridConfig,
    layout: EsDeGridLayout,
    index: Int,
    scrollOffset: Float,
    selected: Boolean,
    imageFilterQuality: FilterQuality,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    imageContentScale: ContentScale,
    imageCropAlignment: androidx.compose.ui.Alignment,
    onSelect: () -> Unit,
) {
    val center = esDeGridItemCenter(config, layout, index)
    val centerX = center.first
    val centerY = center.second - scrollOffset
    val scale by animateFloatAsState(
        targetValue = if (selected) config.itemScale else 1f,
        animationSpec = if (config.instantItemTransitions) snap() else tween(durationMillis = 250),
        label = "esDeGridItemScale",
    )
    val opacity = if (selected) 1f else config.unfocusedItemOpacity
    val saturation = if (selected) config.imageSaturation else (config.unfocusedItemSaturation ?: config.imageSaturation)
    val dimming = if (selected) 1f else config.unfocusedItemDimming

    // Real `scaleInwards` (GridComponent.h:834-856): an item on an edge
    // grows toward the middle of the grid instead of off it, which is
    // exactly a shifted scale origin.
    var originX = 0.5f
    var originY = 0.5f
    if (config.scaleInwards && scale != 1f) {
        if (index < layout.columns) originY = 0f
        if (index % layout.columns == 0) originX = 0f
        if (index % layout.columns == layout.columns - 1) originX = 1f
    }

    if (config.selectorLayer == EsDeSelectorLayer.BOTTOM && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity)
    }

    // Real background layer: an image when the theme gives one (color
    // shifted by backgroundColor if it gives that too), otherwise a rect
    // -- and NOTHING at all when the theme declares neither, which is
    // real ES-DE's own mHasBackgroundColor behavior and the reason this
    // element must not carry a built-in card of its own.
    if (config.backgroundImage != null) {
        AsyncImage(
            model = config.backgroundImage,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = config.backgroundColor?.let {
                esDeImageColorFilter(colorOfPacked(it), saturation, 0f, dimming)
            },
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.backgroundRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity },
        )
    } else {
        val backgroundColor = config.backgroundColor
        if (backgroundColor != null) {
            Box(
                modifier = Modifier
                    .placeGridLayer(centerX, centerY, config, config.backgroundRelativeScale, scale, originX, originY)
                    .graphicsLayer { alpha = opacity }
                    .clip(RoundedCornerShape(config.backgroundCornerRadius.dp))
                    .background(
                        esDeGradient(backgroundColor, config.backgroundColorEnd, config.backgroundGradientHorizontal),
                    ),
            )
        }
    }

    if (config.selectorLayer == EsDeSelectorLayer.MIDDLE && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity)
    }

    // The item itself -- an image, or its name as text when it has none,
    // which is real ES-DE's own fallback rather than a placeholder.
    if (item.logoPath != null) {
        // Real `imageColorEnd`/`imageSelectedColorEnd` positional gradient
        // -- see [esDeColorShiftGradient]; the flat shift drops out of the
        // ColorFilter when one is active so the color isn't applied twice.
        val shift = (if (selected) config.imageSelectedColor else config.imageColor)?.let { colorOfPacked(it) }
        val shiftEnd = (if (selected) config.imageSelectedColorEnd else config.imageColorEnd)?.let { colorOfPacked(it) }
        val horizontal =
            if (selected) config.imageSelectedGradientHorizontal else config.imageGradientHorizontal
        val gradient = esDeHasColorGradient(shift, shiftEnd)
        AsyncImage(
            model = item.logoPath,
            contentDescription = null,
            contentScale = imageContentScale,
            // Real `imageCropPos` (GridComponent.h:1074) -- the part of the
            // item image an `imageFit=cover` crop keeps.
            alignment = imageCropAlignment,
            filterQuality = imageFilterQuality,
            colorFilter = esDeImageColorFilter(
                if (gradient) null else shift,
                saturation,
                config.imageBrightness,
                dimming,
            ),
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.imageRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity }
                .clip(RoundedCornerShape(config.imageCornerRadius.dp))
                .esDeColorShiftGradient(shift, shiftEnd, horizontal)
                .padRow(onClick = onSelect),
        )
    } else {
        Box(
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.textRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity }
                // Real `textBackgroundCornerRadius` (GridComponent.h:394,
                // set on this exact fallback TextComponent and nothing
                // else) -- rounds the text item's own background box.
                .clip(RoundedCornerShape(config.textBackgroundCornerRadius.dp))
                .background(
                    colorOfPacked(if (selected) config.textSelectedBackgroundColor else config.textBackgroundColor),
                )
                .padRow(onClick = onSelect),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            // Same item-label path as the carousel, for the same reason: ES-DE
            // builds the grid's fallback item from the identical
            // TextComponent with the identical arguments
            // (GridComponent.h:386-397 against CarouselComponent.h:385-399),
            // so `lineSpacing` and the `textHorizontalScroll*` group behave
            // the same in both.
            EsDeItemLabel(
                label = esDeEntryLabel(
                    name = item.label,
                    letterCase = config.letterCase,
                    collectionKind = item.collectionKind,
                    letterCaseAutoCollections = config.letterCaseAutoCollections,
                    letterCaseCustomCollections = config.letterCaseCustomCollections,
                    systemNameSuffix = config.systemNameSuffix,
                    letterCaseSystemNameSuffix = config.letterCaseSystemNameSuffix,
                    sourceSystemName = item.sourceSystemName,
                ),
                color = colorOfPacked(if (selected) config.textSelectedColor else config.textColor),
                width = (config.itemSizeX * config.textRelativeScale * scale).dp,
                height = (config.itemSizeY * config.textRelativeScale * scale).dp,
                fontSize = fontSize,
                fontFamily = fontFamily,
                lineSpacing = config.lineSpacing,
                textAlign = TextAlign.Center,
                scrolling = if (config.textHorizontalScrolling) {
                    EsDeItemLabelScroll(
                        speed = config.textHorizontalScrollSpeed,
                        delayMs = config.textHorizontalScrollDelayMs,
                        gap = config.textHorizontalScrollGap,
                    )
                } else {
                    null
                },
            )
        }
    }

    if (config.selectorLayer == EsDeSelectorLayer.TOP && selected) {
        EsDeGridSelector(config, centerX, centerY, scale, originX, originY, opacity)
    }
}

/**
 * The grid's real selector layer -- an image when the theme gives one
 * (color shifted by `selectorColor` if it gives that too), a rounded
 * gradient rect when it gives only a color, and nothing at all when it
 * gives neither, which is real ES-DE's own `mHasSelectorColor` gate.
 */
@Composable
private fun EsDeGridSelector(
    config: EsDeGridConfig,
    centerX: Float,
    centerY: Float,
    scale: Float,
    originX: Float,
    originY: Float,
    opacity: Float,
) {
    if (config.selectorImage != null) {
        AsyncImage(
            model = config.selectorImage,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = config.selectorColor?.let { esDeImageColorFilter(colorOfPacked(it), 1f, 0f, 1f) },
            modifier = Modifier
                .placeGridLayer(centerX, centerY, config, config.selectorRelativeScale, scale, originX, originY)
                .graphicsLayer { alpha = opacity },
        )
        return
    }
    val selectorColor = config.selectorColor ?: return
    Box(
        modifier = Modifier
            .placeGridLayer(centerX, centerY, config, config.selectorRelativeScale, scale, originX, originY)
            .graphicsLayer { alpha = opacity }
            .clip(RoundedCornerShape(config.selectorCornerRadius.dp))
            .background(esDeGradient(selectorColor, config.selectorColorEnd, config.selectorGradientHorizontal)),
    )
}

/**
 * Places one of a grid entry's layers: a box of `itemSize *
 * relativeScale` centred on the item's own cell centre, scaled about
 * [originX]/[originY] -- which is real `calculateOffsetPos`'s own result
 * expressed the way Compose expresses it.
 */
private fun Modifier.placeGridLayer(
    centerX: Float,
    centerY: Float,
    config: EsDeGridConfig,
    relativeScale: Float,
    scale: Float,
    originX: Float,
    originY: Float,
): Modifier {
    val width = config.itemSizeX * relativeScale
    val height = config.itemSizeY * relativeScale
    return this
        .absoluteOffset(x = (centerX - width / 2f).dp, y = (centerY - height / 2f).dp)
        .size(width = width.dp, height = height.dp)
        .graphicsLayer {
            transformOrigin = TransformOrigin(originX, originY)
            scaleX = scale
            scaleY = scale
        }
}

/** Real two-stop gradient, in whichever direction the element's own `*GradientType` asked for. */
private fun esDeGradient(start: Long, end: Long, horizontal: Boolean): Brush {
    val colors = listOf(colorOfPacked(start), colorOfPacked(end))
    return if (horizontal) Brush.horizontalGradient(colors) else Brush.verticalGradient(colors)
}

/** Real packed-RRGGBBAA to Compose color, for the layout layer's own color fields (which stay graphics-type-free). */
private fun colorOfPacked(packed: Long): Color = colorOf(EsDeThemeValue.Color(packed))
