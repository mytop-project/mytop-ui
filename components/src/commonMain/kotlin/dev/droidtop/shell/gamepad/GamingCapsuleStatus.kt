package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.QuickGlyphIcon

/** The state shown in the top-left corner of a Gaming Mode game card. */
enum class CapsuleStatus { DOWNLOADING, WAITING, PAUSED, FAILED, UPDATE, NOT_INSTALLED, MISSING, INSTALLED, WISHLIST }

/** What [status] is called: the badge's words for TalkBack and the focus line. Pure. */
fun capsuleStatusWord(status: CapsuleStatus): String = when (status) {
    CapsuleStatus.UPDATE -> "Update"
    CapsuleStatus.DOWNLOADING -> "Downloading"
    CapsuleStatus.WAITING -> "Waiting"
    CapsuleStatus.PAUSED -> "Paused"
    CapsuleStatus.FAILED -> "Failed"
    CapsuleStatus.NOT_INSTALLED -> "Not installed"
    CapsuleStatus.WISHLIST -> "Wishlist"
    CapsuleStatus.MISSING -> "Missing"
    CapsuleStatus.INSTALLED -> "Installed"
}

/** Draws a status badge with the same label, colors, and available glyphs on both hosts. */
@Composable
fun BoxScope.GamingCapsuleStatusBadge(
    status: CapsuleStatus,
    additionalIcon: @Composable (Color, Modifier) -> Unit = { _, _ -> },
) {
    val fill = when (status) {
        CapsuleStatus.UPDATE -> MenuTokens.Affirmative
        CapsuleStatus.DOWNLOADING -> MenuTokens.Selected
        else -> MenuTokens.Scrim
    }
    val ink = when (status) {
        CapsuleStatus.UPDATE, CapsuleStatus.DOWNLOADING -> MenuTokens.OnSelected
        CapsuleStatus.FAILED, CapsuleStatus.MISSING -> MenuTokens.NoticeDanger
        CapsuleStatus.INSTALLED -> MenuTokens.Affirmative
        else -> MenuTokens.OnSurface
    }
    GamingCapsuleStatusBadge(capsuleStatusWord(status), fill, ink) { modifier ->
        when (status) {
            CapsuleStatus.UPDATE -> QuickGlyphIcon(QuickGlyph.UPDATE, ink, modifier)
            CapsuleStatus.NOT_INSTALLED -> QuickGlyphIcon(QuickGlyph.DOWNLOAD, ink, modifier)
            else -> additionalIcon(ink, modifier)
        }
    }
}
