package dev.droidtop.shell.gamepad.theme

import dev.droidtop.shell.gamepad.R
import androidx.compose.ui.res.stringResource
import dev.droidtop.shell.gamepad.groundBackground
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.droidtop.library.theme.ThemeAssets
import dev.droidtop.library.theme.ThemeDownloader
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.HintRow
import dev.droidtop.shell.gamepad.input.LocalShellMenus
import dev.droidtop.shell.gamepad.input.PressWords
import dev.droidtop.shell.gamepad.input.ShellMenuHints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.withContext

/**
 * Browse and download ES-DE community themes (`ThemeDownloader`,
 * `ThemeAssets`). Reads the parsed theme index
 * (`ThemeDownloader.parseThemesList`), and fetches it itself -- one raw
 * HTTPS file, `ThemeDownloader.syncThemesList` -- when it is missing or
 * more than a week old (docs/SPEC.md 7f, "Browse themes"): the empty
 * state used to send the person back to a separate "Sync theme index"
 * row in Settings (UI pass 2026-09-24, M3).
 *
 * Downloading/updating a theme (`ThemeDownloader.downloadOrUpdateTheme`)
 * writes into `ThemeAssets.userThemesDir`, the exact same directory
 * `ThemeAssets.discoverThemes` already scans -- a newly downloaded theme
 * becomes selectable from Settings' own "Theme" cycle-link immediately,
 * no separate registration step.
 *
 * `ThemeDownloader.withStallWatchdog` (rig, p2-rig-theme-browser-fetch-
 * hang) is what every sync below actually runs through: real progress --
 * JGit's own transport for the theme clones ("Receiving objects",
 * counts), real byte counts for the raw index file -- drives the
 * visible status line, and a stall watchdog (shared with the onboarding
 * background download -- see that object's own doc comment) tells a
 * genuinely stuck transfer apart from a slow-but-working one, since a
 * real theme repo's own full history can be legitimately large and a
 * multi-minute first clone on an ordinary connection is expected, not
 * itself a bug (`ThemeDownloader`'s own doc comment).
 */
@Composable
fun ThemeBrowserScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val downloads = remember { GamingThemeOperations<String>() }
    var entries by remember { mutableStateOf<List<ThemeDownloader.ThemeDownloadEntry>>(emptyList()) }
    var installedDirNames by remember { mutableStateOf<Set<String>>(emptySet()) }
    var statusByDirName by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    // What the index fetch is doing, or why it failed; null once there is
    // a list to show.
    var fetchStatus by remember { mutableStateOf<String?>(null) }
    var fetchFailed by remember { mutableStateOf(false) }
    // Whether a fetch (index or a per-theme download) is actively running
    // -- drives the spinner, separate from [loading] (first paint only).
    var fetchRunning by remember { mutableStateOf(false) }
    val offline by dev.droidtop.ui.shared.rememberOffline()

    suspend fun refresh() {
        withContext(Dispatchers.IO) {
            // ES-DE's own list, then the themes plugins offer (docs/plugin-api.md 3 C7), each marked with its plugin.
            entries = ThemeDownloader.parseThemesList(ThemeAssets.userThemesDir(context)) +
                runCatching { dev.droidtop.library.integrations.PluginThemes.entries(context) }.getOrDefault(emptyList())
            installedDirNames = ThemeAssets.discoverThemes(context).map { it.name }.toSet()
        }
    }
    suspend fun fetchIndex() {
        fetchFailed = false
        fetchRunning = true
        fetchStatus = "Fetching the theme list…"
        val result = ThemeDownloader.withStallWatchdog(onProgress = { task, completed, total ->
            fetchStatus = if (total > 0) "$task… $completed/$total" else "$task…"
        }) { progress, isCancelled ->
            ThemeDownloader.syncThemesList(ThemeAssets.userThemesDir(context), progress, isCancelled)
        }
        fetchRunning = false
        refresh()
        fetchFailed = (result.status == ThemeDownloader.ThemeSyncStatus.FAILED ||
            result.status == ThemeDownloader.ThemeSyncStatus.CANCELLED) && entries.isEmpty()
        fetchStatus = when {
            result.status == ThemeDownloader.ThemeSyncStatus.CANCELLED && entries.isEmpty() ->
                "Timed out waiting for a response. Check the connection, then ${PressWords.confirm} to try again."
            fetchFailed -> "Could not fetch the theme list. Check the connection, then ${PressWords.confirm} to try again."
            entries.isEmpty() -> "The theme list is empty."
            else -> null
        }
    }
    LaunchedEffect(Unit) {
        loading = true
        refresh()
        loading = false
        val stale = withContext(Dispatchers.IO) {
            val dir = ThemeDownloader.themesListDir(ThemeAssets.userThemesDir(context))
            // The index file's own mtime is the stamp: every successful
            // sync rewrites it (the clone's FETCH_HEAD used to play
            // this role).
            val stamp = File(dir, "themes.json").takeIf { it.isFile } ?: dir
            System.currentTimeMillis() - stamp.lastModified() > INDEX_MAX_AGE_MS
        }
        if (entries.isEmpty() || stale) fetchIndex()
    }
    BackHandler { onDismiss() }
    GamingThemeBrowser(
        title = stringResource(R.string.browse_themes),
        loadingLabel = stringResource(R.string.loading),
        entries = entries,
        entryKey = { it.reponame.ifBlank { it.name } },
        loading = loading,
        fetchStatus = fetchStatus,
        fetching = fetchRunning,
        onDismiss = onDismiss,
        onRetry = if (fetchFailed) ({ coroutineScope.launch { fetchIndex() } }) else null,
        modifier = Modifier.groundBackground(),
        offlineNotice = {
            if (offline) {
                dev.droidtop.ui.shared.NoticeCard(
                    dev.droidtop.ui.shared.Offline.notice(),
                    dev.droidtop.library.settings.NoticePlacement.Group,
                    Modifier.padding(bottom = 12.dp),
                )
            }
        },
        footer = { modifier ->
            HintRow(
                bindings = (if (LocalShellMenus.current != null) ShellMenuHints else emptyList()) + listOf(
                    HintBinding(GamepadAction.A, "Download or update"),
                    HintBinding(GamepadAction.B, "Back"),
                ),
                modifier = modifier,
            )
        },
    ) { entry, modifier ->
        val dirName = entry.reponame.ifBlank { entry.name }
        ThemeBrowserRow(
            entry = entry,
            installed = dirName in installedDirNames,
            status = statusByDirName[dirName],
            screenshotUrl = entry.screenshots.firstOrNull()?.let { ThemeDownloader.previewUrl(it) },
            modifier = modifier,
            onDownload = {
                coroutineScope.launch {
                    downloads.run(dirName) {
                        statusByDirName = statusByDirName + (dirName to "Downloading…")
                        val result = ThemeDownloader.withStallWatchdog(onProgress = { task, completed, total ->
                            val text = if (total > 0) "$task… $completed/$total" else "$task…"
                            statusByDirName = statusByDirName + (dirName to text)
                        }) { progress, isCancelled ->
                            ThemeDownloader.downloadOrUpdateTheme(ThemeAssets.userThemesDir(context), entry, progress = progress, isCancelled = isCancelled)
                        }
                        statusByDirName = statusByDirName + (dirName to when (result.status) {
                            ThemeDownloader.ThemeSyncStatus.CLONED -> "Downloaded"
                            ThemeDownloader.ThemeSyncStatus.UPDATED -> "Updated"
                            ThemeDownloader.ThemeSyncStatus.UP_TO_DATE -> "Already up to date"
                            ThemeDownloader.ThemeSyncStatus.DIVERGED -> "Not updated: your copy has local changes"
                            ThemeDownloader.ThemeSyncStatus.FAILED -> "Couldn't download. Check the connection and select it again."
                            ThemeDownloader.ThemeSyncStatus.CANCELLED -> "Timed out. Check the connection and select it again."
                        })
                        // A theme UPDATED in place keeps its name -- the
                        // name-keyed parse cache would silently keep
                        // serving the old version without this (see
                        // ThemeAssets' own change-listener doc comment).
                        if (result.status == ThemeDownloader.ThemeSyncStatus.CLONED ||
                            result.status == ThemeDownloader.ThemeSyncStatus.UPDATED
                        ) {
                            dev.droidtop.library.theme.ThemePrefs.notifyThemesChanged()
                        }
                        refresh()
                    }
                }
            },
        )
    }
}

@Composable
private fun ThemeBrowserRow(
    entry: ThemeDownloader.ThemeDownloadEntry,
    installed: Boolean,
    status: String?,
    screenshotUrl: String?,
    modifier: Modifier,
    onDownload: () -> Unit,
) {
    val byline = listOfNotNull(
        entry.author.takeIf { it.isNotBlank() }?.let { "by $it" },
        entry.source?.let { "from $it" },
    ).joinToString(", ")
    GamingThemeRow(
        name = entry.name,
        status = status ?: if (installed) "Installed — select to check for updates" else "Not installed — select to download",
        modifier = modifier,
        byline = byline,
        warning = if (entry.deprecated) stringResource(R.string.theme_deprecated) else null,
        image = if (screenshotUrl == null) null else { imageModifier ->
            AsyncImage(
                model = screenshotUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = imageModifier,
            )
        },
        onChoose = onDownload,
    )
}

/** How old the theme list may get before opening this screen fetches it again. */
private const val INDEX_MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000
