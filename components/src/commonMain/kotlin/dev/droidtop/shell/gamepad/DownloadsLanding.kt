package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.JobLook
import dev.droidtop.library.settings.NestedScreenItem

/** The dashboard's real job sections, not acquisition or configuration rows. */
internal fun isDownloadsJobGroup(groupId: String?): Boolean = groupId in setOf(
    "plugin_jobs_current", "plugin_jobs_waiting", "plugin_jobs_paused",
    "plugin_jobs_attention", "plugin_jobs_recent",
)

/** Unknown, nonfinite and out-of-range reports are not pictures of progress. */
internal fun downloadsKnownProgress(value: Float?): Float? =
    value?.takeIf { it.isFinite() && it in 0f..1f }

/** A host's explicit active, unknown-length sentinel uses the existing Working shimmer, never a fraction. */
internal fun downloadsJobProgress(value: Float?, look: JobLook?): Float? =
    downloadsKnownProgress(value) ?: (-1f).takeIf { value == -1f && look == JobLook.CHECKING }

@Composable
internal fun DownloadsSectionHeading(title: String) {
    Text(title, color = MenuTokens.OnSurface, style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 5.dp).semantics { heading() })
}

/**
 * The Downloads landing's own transfer card. Its detail action is the exact
 * catalog item; focus, back stack, stable ID and controller dispatch are
 * owned by CatalogNavigator. Artwork comes only from the host's actual job.
 */
@Composable
internal fun DownloadsJobCard(
    item: NestedScreenItem,
    selected: Boolean,
    onClick: () -> Unit,
    onInfo: () -> Unit,
) {
    val visuals = LocalCatalogVisuals.current
    val known = downloadsKnownProgress(item.progress)
    val progress = downloadsJobProgress(item.progress, item.progressLook)
    MenuRow(
        title = item.title,
        subtitle = item.subtitle,
        selected = selected,
        chevron = true,
        minHeight = 72.dp,
        subtitleLines = 3,
        ownScrollKeeping = true,
        leading = {
            Box(Modifier.size(56.dp).clip(Corners.Crisp), contentAlignment = Alignment.Center) {
                CatalogGlyph(visuals, item.icon, item.iconFile,
                    tint = MenuTokens.OnSurfaceMuted,
                    modifier = Modifier.size(if (item.iconFile != null) 56.dp else 32.dp))
            }
        },
        progress = progress,
        progressLook = item.progressLook,
        progressParts = if (known != null) item.progressParts else 0,
        progressIcon = if (progress != null) item.progressIcon else null,
        // The Downloads card already has a status line and a progress bar.
        // Do not repeat the old value at the far right of that bar.
        showProgressValue = false,
        statusMark = item.statusMark,
        onClick = onClick,
        onLongClick = onInfo,
    )
}
