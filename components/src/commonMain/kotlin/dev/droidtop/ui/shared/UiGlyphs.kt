package dev.droidtop.ui.shared

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.NoticeTone
import dev.droidtop.ui.icons.MaterialSymbols

/**
 * The few glyphs the shared pages and notice cards draw themselves, by role (tracker #1002, step A3). A program with
 * the Material icon library draws those; one without it (the Linux and Windows native targets) draws the vendored
 * [MaterialSymbols]. [LocalUiGlyphs] starts as [defaultUiGlyphs], so no screen has to provide one.
 */
interface UiGlyphs {
    /** The chevron at the end of a card that opens its details. */
    val chevron: ImageVector

    /** The overflow dots of a page's button bar. */
    val more: ImageVector

    /** The tone's glyph: circle i, triangle !, octagon !. */
    fun tone(tone: NoticeTone): ImageVector
}

/** [UiGlyphs] drawn from the vendored Material Symbols. */
object SymbolGlyphs : UiGlyphs {
    override val chevron: ImageVector get() = MaterialSymbols.chevron
    override val more: ImageVector get() = MaterialSymbols.more
    override fun tone(tone: NoticeTone): ImageVector = when (tone) {
        NoticeTone.Info -> MaterialSymbols.info
        NoticeTone.Caution -> MaterialSymbols.warning
        NoticeTone.Danger -> MaterialSymbols.report
    }
}

val LocalUiGlyphs = staticCompositionLocalOf<UiGlyphs> { defaultUiGlyphs() }
