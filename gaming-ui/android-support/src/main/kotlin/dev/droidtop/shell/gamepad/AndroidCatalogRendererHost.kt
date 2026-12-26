package dev.droidtop.shell.gamepad

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.droidtop.library.settings.CatalogContext
import dev.droidtop.library.settings.SubScreenItem
import dev.droidtop.library.settings.catalogIoDispatcher
import dev.droidtop.library.settings.launchIntent
import dev.droidtop.runtime.FailureText
import dev.droidtop.runtime.systemstatus.NetworkKind
import dev.droidtop.runtime.systemstatus.SystemStatus
import dev.droidtop.shell.gamepad.input.GatePadInThisDialog as gatePadInThisDialog
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound
import dev.droidtop.ui.shared.R
import kotlinx.coroutines.withContext

/**
 * OniiDroid's answers for the Settings renderer (tracker #1002, step A3): the activity's own context and back dispatcher,
 * the lifecycle, the navigation sounds, the dialog pad gate, the system pickers, the intents and the app's resources.
 * [CatalogNavigator] builds one for the activity it is in unless the caller passes its own.
 */
class AndroidCatalogRendererHost : CatalogRendererHost {
    override val visuals: CatalogVisuals = AndroidCatalogVisuals

    @Composable
    override fun rememberContext(): CatalogContext = LocalContext.current

    @Composable
    override fun HandleBack(onBack: () -> Unit) {
        BackHandler(onBack = onBack)
    }

    @Composable
    override fun OnHostResumed(onResumed: () -> Unit) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME, onEvent = onResumed)
    }

    override fun playSound(sound: UiSound) {
        EsDeNavigationSounds.play(sound)
    }

    @Composable
    override fun GatePadInThisDialog() {
        gatePadInThisDialog()
    }

    @Composable
    override fun rememberPickers(onStatus: (id: String, line: String?) -> Unit, onDone: () -> Unit): CatalogPickers =
        rememberCatalogPickers(onStatus, onDone)

    override fun openSubScreen(context: CatalogContext, item: SubScreenItem) {
        context.startActivity(item.launchIntent(context))
    }

    override fun failureText(area: String, error: Throwable): String = FailureText.of(area, error)

    override suspend fun onScreenOpened(context: CatalogContext, screenId: String) {
        dev.droidtop.library.settings.FeatureSteps.showAt(context, screenId)
    }

    override fun infoUnderRows(context: CatalogContext): Boolean =
        dev.droidtop.library.settings.ReadingPrefs.infoUnderRows(context)

    override suspend fun isOffline(context: CatalogContext): Boolean = withContext(catalogIoDispatcher) {
        runCatching { SystemStatus.snapshot(context).network }.getOrNull() == NetworkKind.NONE
    }

    override fun advancedLabel(): String = dev.droidtop.library.settings.words(dev.droidtop.runtime.R.string.settings_advanced)

    @Composable
    override fun clearSearchLabel(): String = stringResource(R.string.catalog_search_clear)

    @Composable
    override fun commitTextLabel(): String = stringResource(R.string.catalog_text_done)
}

/** The host for the activity this is composed in, built once per activity. */
@Composable
fun rememberAndroidCatalogRendererHost(): CatalogRendererHost {
    val context: Context = LocalContext.current
    return remember(context) { AndroidCatalogRendererHost() }
}

/** The activity's host for a renderer whose caller passes none ([rememberCatalogRendererHost] is `expect` in mytop-ui). */
@Composable
fun rememberCatalogRendererHost(): CatalogRendererHost = rememberAndroidCatalogRendererHost()
