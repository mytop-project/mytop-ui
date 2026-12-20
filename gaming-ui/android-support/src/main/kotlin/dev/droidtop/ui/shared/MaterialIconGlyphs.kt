package dev.droidtop.ui.shared

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.NoticeTone

/** OniiDroid's Material icons for the shared pages and notice cards ([UiGlyphs]). */
object MaterialIconGlyphs : UiGlyphs {
    override val chevron: ImageVector get() = Icons.Rounded.ChevronRight
    override val more: ImageVector get() = Icons.Filled.MoreHoriz
    override fun tone(tone: NoticeTone): ImageVector = tone.glyph()
}

/** What a screen draws with when it provides no [UiGlyphs]; mytop-ui declares it `expect`. */
fun defaultUiGlyphs(): UiGlyphs = MaterialIconGlyphs

/** The tone's glyph: circle i, triangle !, octagon !. */
fun NoticeTone.glyph(): ImageVector = when (this) {
    NoticeTone.Info -> Icons.Rounded.Info
    NoticeTone.Caution -> Icons.Rounded.Warning
    NoticeTone.Danger -> Icons.Rounded.Report
}
