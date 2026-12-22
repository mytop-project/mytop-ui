package dev.droidtop.shell.gamepad

import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.CatalogIcon
import dev.droidtop.ui.icons.MaterialSymbols

/**
 * [CatalogVisuals] with the vendored Material Symbols ([MaterialSymbols]) for its glyphs, for a program that has no
 * Material icon library (the Linux and Windows native targets). It leaves [Picture] to the program, because loading an
 * image from a file or an address is the program's own image loader.
 */
abstract class MaterialSymbolsVisuals : CatalogVisuals {
    override fun glyph(icon: CatalogIcon): ImageVector? = MaterialSymbols.glyph(icon)

    override fun namedGlyph(name: String?): ImageVector? = MaterialSymbols.facet(name)
}

/** [MaterialSymbolsVisuals] with no image loader: a picture from a file or an address is not drawn. */
object SymbolOnlyVisuals : MaterialSymbolsVisuals() {
    @androidx.compose.runtime.Composable
    override fun Picture(source: String, modifier: androidx.compose.ui.Modifier) {
    }
}
