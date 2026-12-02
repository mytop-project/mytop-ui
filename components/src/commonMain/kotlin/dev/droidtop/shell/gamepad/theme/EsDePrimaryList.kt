package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import dev.droidtop.library.theme.EsDeCollectionKind
import dev.droidtop.library.theme.EsDeThemeElement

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
    spokenList: (Int) -> Modifier = { Modifier },
    image: @Composable (EsDePrimaryImage) -> Unit,
) {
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
