package dev.droidtop.ui.shared

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.JobIcon
import dev.droidtop.library.settings.NoticeTone
import dev.droidtop.library.settings.StatusMark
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

    /** A status mark's glyph ([StatusGlyph]); null for [StatusMark.WORKING], which is drawn as a turning ring. */
    fun status(mark: StatusMark): ImageVector?

    /** What a job does, as a glyph ([dev.droidtop.shell.gamepad.JobIconGlyph]). */
    fun job(icon: JobIcon): ImageVector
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
    override fun status(mark: StatusMark): ImageVector? = when (mark) {
        StatusMark.WORKING -> null
        StatusMark.ATTENTION -> symbol("error")
        StatusMark.ERROR -> MaterialSymbols.report
        StatusMark.SIGNED_IN -> symbol("check_circle")
        StatusMark.SIGNED_OUT -> symbol("no_accounts")
        StatusMark.SYNCED -> symbol("cloud_done")
        StatusMark.OFFLINE -> symbol("cloud_off")
    }
    override fun job(icon: JobIcon): ImageVector = symbol(
        when (icon) {
            JobIcon.DOWNLOAD -> "download"
            JobIcon.UPLOAD -> "upload"
            JobIcon.INSTALL -> "install_mobile"
            JobIcon.UPDATE -> "system_update"
            JobIcon.VERIFY -> "fact_check"
            JobIcon.SYNC -> "sync"
            JobIcon.SCAN -> "find_in_page"
            JobIcon.WORK -> "hourglass_top"
        },
    )

    // Every name here is vendored (scripts/vendor_material_symbols.py, UI table).
    private fun symbol(name: String): ImageVector = MaterialSymbols.named(name)!!
}

val LocalUiGlyphs = staticCompositionLocalOf<UiGlyphs> { defaultUiGlyphs() }
