package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.droidtop.library.EsDeArtwork
import dev.droidtop.library.GameMediaLocator
import dev.droidtop.library.theme.EsDeCollectionKind
import dev.droidtop.library.theme.EsDeImageTypes
import dev.droidtop.library.theme.EsDeLetterCase
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.existingPathOrNull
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
        "grid" -> EsDeGrid(
            element, typedItems.map(EsDeListItem::primaryEntry), firstItemFocus, modifier, resolvedWidth, resolvedHeight,
            gamelist = gamelist,
            initialFocusIndex = initialFocusIndex,
            tileFontFamily = themeFontFamily(element),
            spokenList = { index -> Modifier.esDeSpokenList(typedItems, index) },
            image = { EsDePrimaryCoilImage(it) },
        )
        // textlist DOES get onFocusedIndexChanged now: it owns its own
        // cursor (real TextListComponent architecture, see EsDeTextList),
        // so a theme whose system view is a textlist rather than a
        // carousel gets the same real per-system theme reloading.
        "textlist" -> EsDeTextList(
            element, items.map(EsDeListItem::primaryEntry), firstItemFocus, modifier,
            onFocusedIndexChanged, resolvedWidth, resolvedHeight,
            gamelist = gamelist,
            initialFocusIndex = initialFocusIndex,
            rowFontFamily = themeFontFamily(element),
            spokenList = { index -> Modifier.esDeSpokenList(items, index) },
            image = { EsDePrimaryCoilImage(it) },
        )
        // "carousel", or no theme-declared element at all -- carousel is
        // ES-DE's own real default shape and the one droidtop already
        // shipped, so it's the honest fallback rather than an arbitrary one.
        else -> EsDeCarousel(
            element, typedItems.map(EsDeListItem::primaryEntry), firstItemFocus, modifier, onFocusedIndexChanged,
            resolvedWidth, resolvedHeight, onCamOffsetChanged, initialFocusIndex,
            itemFontFamily = element?.let { themeFontFamily(it) },
            spokenList = { index -> Modifier.esDeSpokenList(typedItems, index) },
            image = { EsDePrimaryCoilImage(it) },
        )
    }
}

private fun EsDeListItem.primaryEntry() = EsDePrimaryEntry(
    key, label, logoPath, onSelect, collectionKind, sourceSystemName, favorite, isSecondary,
)

@Composable
private fun EsDePrimaryCoilImage(request: EsDePrimaryImage) {
    AsyncImage(
        model = request.path,
        contentDescription = null,
        contentScale = request.contentScale,
        alignment = request.alignment,
        filterQuality = request.filterQuality,
        colorFilter = request.colorFilter,
        modifier = request.modifier,
    )
}

/** Real `letterCase` parsing, shared by every list widget (real ES-DE's own four values). */
internal fun esDeLetterCaseOf(value: String?): EsDeLetterCase = when (value) {
    "uppercase" -> EsDeLetterCase.UPPERCASE
    "lowercase" -> EsDeLetterCase.LOWERCASE
    "capitalize" -> EsDeLetterCase.CAPITALIZE
    else -> EsDeLetterCase.NONE
}
