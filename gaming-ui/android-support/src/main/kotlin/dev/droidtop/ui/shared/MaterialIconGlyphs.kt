package dev.droidtop.ui.shared

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.JobIcon
import dev.droidtop.library.settings.NoticeTone
import dev.droidtop.library.settings.StatusMark

/** OniiDroid's Material icons for the shared pages and notice cards ([UiGlyphs]). */
object MaterialIconGlyphs : UiGlyphs {
    override val chevron: ImageVector get() = Icons.Rounded.ChevronRight
    override val more: ImageVector get() = Icons.Filled.MoreHoriz
    override fun tone(tone: NoticeTone): ImageVector = tone.glyph()
    override fun status(mark: StatusMark): ImageVector? = when (mark) {
        StatusMark.WORKING -> null
        StatusMark.ATTENTION -> Icons.Outlined.ErrorOutline
        StatusMark.ERROR -> Icons.Outlined.Report
        StatusMark.SIGNED_IN -> Icons.Outlined.CheckCircle
        StatusMark.SIGNED_OUT -> Icons.Outlined.NoAccounts
        StatusMark.SYNCED -> Icons.Outlined.CloudDone
        StatusMark.OFFLINE -> Icons.Outlined.CloudOff
    }
    override fun job(icon: JobIcon): ImageVector = when (icon) {
        JobIcon.DOWNLOAD -> Icons.Outlined.Download
        JobIcon.UPLOAD -> Icons.Outlined.Upload
        JobIcon.INSTALL -> Icons.Outlined.InstallMobile
        JobIcon.UPDATE -> Icons.Outlined.SystemUpdate
        JobIcon.VERIFY -> Icons.Outlined.FactCheck
        JobIcon.SYNC -> Icons.Outlined.Sync
        JobIcon.SCAN -> Icons.Outlined.FindInPage
        JobIcon.WORK -> Icons.Outlined.HourglassTop
    }
}

/** What a screen draws with when it provides no [UiGlyphs]; mytop-ui declares it `expect`. */
fun defaultUiGlyphs(): UiGlyphs = MaterialIconGlyphs

/** The tone's glyph: circle i, triangle !, octagon !. */
fun NoticeTone.glyph(): ImageVector = when (this) {
    NoticeTone.Info -> Icons.Rounded.Info
    NoticeTone.Caution -> Icons.Rounded.Warning
    NoticeTone.Danger -> Icons.Rounded.Report
}
