package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import dev.droidtop.library.theme.EsDeCollectionKind
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.esDeGamelistTitles

data class EsDePrimaryEntry(
    val key: String,
    val label: String,
    val logoPath: String?,
    val onSelect: () -> Unit,
    val collectionKind: EsDeCollectionKind = EsDeCollectionKind.NONE,
    val sourceSystemName: String? = null,
    val favorite: Boolean = false,
    val isSecondary: Boolean = false,
)

/** Applies a theme's collection naming rules to games supplied by either library. */
fun esDeGamelistEntries(
    element: EsDeThemeElement?,
    inCollection: Boolean,
    games: List<EsDePrimaryEntry>,
): List<EsDePrimaryEntry> {
    val labels = esDeGamelistTitles(
        element, inCollection, games.map(EsDePrimaryEntry::label), games.map(EsDePrimaryEntry::sourceSystemName),
    )
    return games.mapIndexed { index, game ->
        game.copy(label = labels[index], sourceSystemName = game.sourceSystemName.takeIf { inCollection })
    }
}

data class EsDePrimaryImage(
    val path: String,
    val contentScale: ContentScale,
    val alignment: Alignment,
    val filterQuality: FilterQuality,
    val colorFilter: ColorFilter?,
    val modifier: Modifier,
)

/** Renders the primary browser declared by an ES-DE view. */
@Composable
fun EsDePrimaryList(
    element: EsDeThemeElement?,
    items: List<EsDePrimaryEntry>,
    firstItemFocus: FocusRequester?,
    modifier: Modifier,
    screenWidth: Dp,
    screenHeight: Dp,
    gamelist: Boolean = false,
    initialFocusIndex: Int = 0,
    fontFamily: FontFamily? = null,
    onFocusedIndexChanged: (Int) -> Unit = {},
    onCamOffsetChanged: ((Float) -> Unit)? = null,
    describeEntry: (EsDePrimaryEntry, Int, Int) -> String = ::defaultEsDeEntryDescription,
    image: @Composable (EsDePrimaryImage) -> Unit,
) {
    val spokenList: (Int) -> Modifier = { index ->
        val item = items.getOrNull(index)
        val announcement = item?.let { describeEntry(it, index + 1, items.size) }.orEmpty()
        Modifier.esDeCurrentEntrySemantics(item, announcement)
    }
    when (element?.type) {
        "grid" -> EsDeGrid(
            element, items, firstItemFocus, modifier, screenWidth, screenHeight,
            gamelist = gamelist,
            initialFocusIndex = initialFocusIndex,
            tileFontFamily = fontFamily,
            spokenList = spokenList,
            onFocusedIndexChanged = onFocusedIndexChanged,
            image = image,
        )
        "textlist" -> EsDeTextList(
            element, items, firstItemFocus, modifier, onFocusedIndexChanged, screenWidth, screenHeight,
            gamelist = gamelist,
            initialFocusIndex = initialFocusIndex,
            rowFontFamily = fontFamily,
            spokenList = spokenList,
            image = image,
        )
        else -> EsDeCarousel(
            element, items, firstItemFocus, modifier, onFocusedIndexChanged, screenWidth, screenHeight,
            onCamOffsetChanged = onCamOffsetChanged,
            initialFocusIndex = initialFocusIndex,
            itemFontFamily = fontFamily,
            spokenList = spokenList,
            image = image,
        )
    }
}

/** Places the primary browser in the theme's coordinate space. */
fun Modifier.esDePrimaryBounds(element: EsDeThemeElement, viewWidth: Dp, viewHeight: Dp): Modifier {
    val (width, height) = sizeOf(element, viewWidth, viewHeight)
    val (x, y) = positionOf(element, viewWidth, viewHeight, width, height)
    return absoluteOffset(x = x, y = y).size(width, height)
}

internal fun defaultEsDeEntryDescription(item: EsDePrimaryEntry, position: Int, count: Int): String =
    esDePrimaryAnnouncement(item, "$position of $count", "favourite")

fun esDePrimaryAnnouncement(item: EsDePrimaryEntry, position: String, favourite: String): String =
    listOfNotNull(item.label, favourite.takeIf { item.favorite }, item.sourceSystemName, position)
        .filter(String::isNotBlank).joinToString(", ")

internal fun Modifier.esDeCurrentEntrySemantics(
    item: EsDePrimaryEntry?,
    announcement: String,
): Modifier = clearAndSetSemantics {
    contentDescription = announcement
    liveRegion = LiveRegionMode.Polite
    if (item != null) {
        onClick {
            item.onSelect()
            true
        }
    }
}
