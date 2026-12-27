package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.words
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.GamingSettingsCatalog
import dev.droidtop.library.settings.SettingsScreenRegistry
import dev.droidtop.library.settings.ScreensaverPrefs
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.theme.ThemeBrowserScreen
import kotlinx.coroutines.flow.first

/**
 * Gaming's Settings section: the Gaming settings catalog rendered by
 * [CatalogNavigator], with the shell's renderer-native fulfillments
 * (Browse themes opens
 * [ThemeBrowserScreen] inline, also reachable by deep link via
 * [browseThemesToken]).
 */
@Composable
internal fun SettingsCatalogView(
    onBack: () -> Unit,
    browseThemesToken: Int = 0,
    placeScreenIds: Set<String> = emptySet(),
    onHelpRowClaim: (HelpRowClaim) -> Unit = {},
) {
    val root = remember(placeScreenIds) { gamingSettingsRoot(placeScreenIds) }
    SharedSettingsCatalog(root, onBack, browseThemesToken, placeScreenIds, onHelpRowClaim)
}

/** Both the in-shell Gaming page and the standalone Mobile/Desktop root use identical native fulfillments. */
@Composable
fun SharedSettingsCatalog(
    root: CatalogScreen,
    onBack: () -> Unit,
    browseThemesToken: Int = 0,
    placeScreenIds: Set<String> = emptySet(),
    onHelpRowClaim: (HelpRowClaim) -> Unit = {},
    refreshKey: Any? = null,
) {
    var browseThemes by rememberSaveable { mutableStateOf(false) }
    var screensaverSettings by rememberSaveable { mutableStateOf(false) }
    val settingsState = rememberSaveableStateHolder()
    // Browse themes draws its own hint row (its A is "Download or update"),
    // so while it is up the shell's row stands down: both were drawn,
    // stacked (rig, dq-shell2-02). One row per screen (SPEC 7j).
    LaunchedEffect(browseThemes) {
        onHelpRowClaim(if (browseThemes) HelpRowClaim.SCREEN else HelpRowClaim.NONE)
    }

    LaunchedEffect(browseThemesToken) {
        if (browseThemesToken > 0) browseThemes = true
    }

    if (browseThemes) {
        ThemeBrowserScreen(onDismiss = { browseThemes = false })
        return
    }

    settingsState.SaveableStateProvider("primary-settings") {
        CatalogNavigator(
            root = root,
            onExit = onBack,
            nativeActions = mapOf(
                GamingSettingsCatalog.ID_BROWSE_THEMES to { browseThemes = true },
                GamingSettingsCatalog.ID_SCREENSAVER_PAGE to { screensaverSettings = true },
            ),
            showSearch = true,
            refreshKey = refreshKey,
            placeScreenIds = placeScreenIds + setOf(dev.droidtop.library.settings.Place.ID_DOWNLOADS, dev.droidtop.library.settings.Place.ID_UPDATES),
        )
    }
    if (screensaverSettings) {
        AndroidScreensaverSettings(onDismiss = { screensaverSettings = false })
    }
}

@Composable
private fun AndroidScreensaverSettings(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val mode by remember(context) { ScreensaverPrefs.changes(context) }
        .collectAsState(initial = ScreensaverPrefs.mode(context))
    val look by remember(context) { ScreensaverPrefs.lookChanges(context) }
        .collectAsState(initial = ScreensaverPrefs.look(context))
    val window = LocalShellWindow.current
    val first = remember { FocusRequester() }
    ShellDialog(onDismissRequest = onDismiss) {
        MenuPanel(
            modifier = Modifier.width(window.panelWidth(480.dp)),
            focusLabel = "Screensaver settings",
            title = words(dev.droidtop.runtime.R.string.gaming_screensaver),
            onPad = { press ->
                when (press.action) {
                    GamepadAction.B, GamepadAction.BACK -> {
                        onDismiss()
                        true
                    }
                    else -> false
                }
            },
        ) {
            val dialogWindow = LocalWindowInfo.current
            LaunchedEffect(dialogWindow, first) {
                snapshotFlow { dialogWindow.isWindowFocused }.first { it }
                withFrameNanos {}
                requestFocusWhenAttached(first, "Screensaver settings controls")
            }
            GamingScreensaverSettings(
                mode = mode,
                look = look,
                saving = false,
                onMode = { ScreensaverPrefs.setMode(context, it) },
                onLook = { updated ->
                    if (updated.content != look.content) ScreensaverPrefs.setContent(context, updated.content)
                    if (updated.dim != look.dim) ScreensaverPrefs.setDim(context, updated.dim)
                    if (updated.showName != look.showName) ScreensaverPrefs.setShowName(context, updated.showName)
                },
                showHeading = false,
                firstControl = Modifier.focusRequester(first),
            ) {
                Text(words(dev.droidtop.runtime.R.string.gaming_screensaver_when_subtitle))
            }
        }
    }
}

/** The Gaming shell's Settings: the one tree every mode opens ([SettingsRoot]), without the left menu's places. */
internal fun gamingSettingsRoot(placeScreenIds: Set<String> = emptySet()): CatalogScreen = SettingsRoot.screen(placeScreenIds)

/**
 * A place from the left menu (Stores, Downloads and jobs, Updates,
 * Plugins; docs/SPEC.md 7j "Places"): one registered settings screen
 * drawn in place of the section's content, by the same navigator Settings
 * uses, so it has the same B, Info sheet and touch behaviour. The screens
 * live in :app and :library-core and are found by registry id, because
 * this module cannot depend on them.
 */
@Composable
internal fun PlaceCatalogView(
    screenId: String,
    onBack: () -> Unit,
    nativeActions: Map<String, () -> Unit> = emptyMap(),
) {
    val screen = remember(screenId) { SettingsScreenRegistry.get(screenId) }
    if (screen == null) {
        BackHandler(onBack = onBack)
        Text(stringResource(R.string.page_not_in_build), color = MenuTokens.OnSurfaceMuted)
        return
    }
    CatalogNavigator(root = screen, onExit = onBack, nativeActions = nativeActions)
}
