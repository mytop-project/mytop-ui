package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import dev.droidtop.library.settings.CatalogContext
import dev.droidtop.library.settings.CatalogUri
import dev.droidtop.library.settings.SubScreenItem
import dev.droidtop.shell.gamepad.theme.UiSound
import kotlinx.coroutines.launch

/**
 * A [CatalogRendererHost] for a program whose Back arrives as the pad's B and whose pickers are a call away (tracker
 * #1002, Design A, step A5): Pythia gives its backend's folder and file dialogs. Sounds and the dialog pad gate are the
 * program's platform answers ([playUiSound], [GatePadInThisDialog]); there is no first-open explanation, no Info-under
 * -rows choice and no offline state. Open it to change one answer.
 *
 * [pickFolder] and [pickFile] show the system dialog with a title and answer the chosen path, or null when the person
 * chose nothing.
 */
open class BasicCatalogRendererHost(
    private val context: CatalogContext,
    override val visuals: CatalogVisuals = SymbolOnlyVisuals,
    private val pickFolder: suspend (title: String) -> String? = { null },
    private val pickFile: suspend (title: String) -> String? = { null },
) : CatalogRendererHost {
    @Composable
    override fun rememberContext(): CatalogContext = context

    @Composable
    override fun HandleBack(onBack: () -> Unit) = Unit

    @Composable
    override fun OnHostResumed(onResumed: () -> Unit) = Unit

    override fun playSound(sound: UiSound) = playUiSound(sound)

    @Composable
    override fun GatePadInThisDialog() = dev.droidtop.shell.gamepad.input.GatePadInThisDialog()

    @Composable
    override fun rememberPickers(onStatus: (id: String, line: String?) -> Unit, onDone: () -> Unit): CatalogPickers {
        val scope = rememberCoroutineScope()
        return CatalogPickers(
            pickFolder = { item ->
                scope.launch {
                    val path = pickFolder(item.title)
                    if (path != null) {
                        onStatus(item.id, WORKING_LINE)
                        onStatus(item.id, runCatching { item.onPicked(context, CatalogUri(path)) }.getOrElse { failureText(item.title, it) })
                        onDone()
                    }
                }
            },
            pickDocument = { item ->
                scope.launch {
                    val path = pickFile(item.title)
                    if (path != null) {
                        onStatus(item.id, WORKING_LINE)
                        onStatus(item.id, runCatching { item.onPicked(context, CatalogUri(path)) }.getOrElse { failureText(item.title, it) })
                        onDone()
                    }
                }
            },
        )
    }

    /** A sub-screen is Android's own settings surface: nothing to open here. */
    override fun openSubScreen(context: CatalogContext, item: SubScreenItem) = Unit

    override fun failureText(area: String, error: Throwable): String =
        error.message?.takeIf(String::isNotBlank)?.let { "$area: $it" } ?: "$area did not finish."

    override suspend fun onScreenOpened(context: CatalogContext, screenId: String) = Unit

    override fun infoUnderRows(context: CatalogContext): Boolean = false

    override suspend fun isOffline(context: CatalogContext): Boolean = false

    override fun advancedLabel(): String = "Advanced"

    @Composable
    override fun clearSearchLabel(): String = "Clear"

    @Composable
    override fun commitTextLabel(): String = "Done"

    private companion object {
        const val WORKING_LINE = "Working…"
    }
}
