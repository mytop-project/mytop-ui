package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import dev.droidtop.library.settings.CatalogIcon

/**
 * The pictures the Settings renderer draws, which each program supplies from its own icon set and image loader
 * (tracker #1002, step A3): Material icons are not published for the Linux and Windows native targets, so a common
 * renderer asks for a glyph by meaning and gets a vector or nothing. A program that has no glyph for a meaning returns
 * null and the row is drawn without one (or with its letter, see [CatalogGlyph]).
 */
interface CatalogVisuals {
    /** The glyph for a catalog entry's [CatalogIcon]. */
    fun glyph(icon: CatalogIcon): ImageVector?

    /** The glyph for a plugin facet's icon name (docs/plugin-api.md, "Icons are names"); null for a name outside the set. */
    fun namedGlyph(name: String?): ImageVector?

    /** A picture from a file path or an https address, in its own colours, loaded off the main thread. */
    @Composable
    fun Picture(source: String, modifier: Modifier)
}

/**
 * The pictures a [dev.droidtop.shell.gamepad.MenuRow] draws when its screen provides none: starts as
 * [defaultCatalogVisuals], which the program answers (OniiDroid: its Material icons and image loader).
 */
val LocalCatalogVisuals = staticCompositionLocalOf<CatalogVisuals> { defaultCatalogVisuals() }

/**
 * A catalog row's leading picture: [iconFile] (a store's cached mark, mytop-project/tracker#503) when there is one, drawn
 * by [visuals]; else [letter] on a plate (a store's initial before its mark is cached, CatalogItem.iconLetter); else
 * [icon]'s glyph, tinted. Nothing for none.
 */
@Composable
fun CatalogGlyph(
    visuals: CatalogVisuals,
    icon: CatalogIcon?,
    iconFile: String?,
    tint: Color,
    modifier: Modifier,
    glyphName: String? = null,
    letter: String? = null,
) {
    val named = if (icon == null && iconFile == null && letter == null) visuals.namedGlyph(glyphName) else null
    val glyph = icon?.let { visuals.glyph(it) }
    when {
        iconFile != null -> visuals.Picture(iconFile, modifier)
        letter != null -> Box(
            modifier.background(MenuTokens.Card, Corners.Icon),
            contentAlignment = Alignment.Center,
        ) {
            Text(letter, color = tint, style = TypeRole.value, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        glyph != null -> Icon(glyph, contentDescription = null, tint = tint, modifier = modifier)
        named != null -> Icon(named, contentDescription = null, tint = tint, modifier = modifier)
    }
}
