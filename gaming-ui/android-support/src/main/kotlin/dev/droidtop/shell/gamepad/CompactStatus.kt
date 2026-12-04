package dev.droidtop.shell.gamepad

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import dev.droidtop.library.settings.JobIcon

/**
 * The compact status (owner, 2026-11-05, mytop-project/tracker#886; docs/DESIGN-LANGUAGE.md "Status is an icon and a
 * value"): what a job does as an icon, its words for a screen reader.
 */
@Composable
fun JobIconGlyph(icon: JobIcon, tint: Color, modifier: Modifier = Modifier) {
    Icon(vectorOf(icon), contentDescription = icon.words, tint = tint, modifier = modifier)
}

private fun vectorOf(icon: JobIcon): ImageVector = when (icon) {
    JobIcon.DOWNLOAD -> Icons.Outlined.Download
    JobIcon.UPLOAD -> Icons.Outlined.Upload
    JobIcon.INSTALL -> Icons.Outlined.InstallMobile
    JobIcon.UPDATE -> Icons.Outlined.SystemUpdate
    JobIcon.VERIFY -> Icons.Outlined.FactCheck
    JobIcon.SYNC -> Icons.Outlined.Sync
    JobIcon.SCAN -> Icons.Outlined.FindInPage
    JobIcon.WORK -> Icons.Outlined.HourglassTop
}
