package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import dev.droidtop.library.settings.CatalogContext
import dev.droidtop.library.settings.DocumentPickItem
import dev.droidtop.library.settings.FolderPickItem
import dev.droidtop.library.settings.SubScreenItem
import dev.droidtop.shell.gamepad.theme.UiSound

/**
 * The folder and document pickers of a catalog's [FolderPickItem] and [DocumentPickItem] rows: the renderer calls these
 * and the host opens whatever its platform has (Android's system pickers, a desktop's file dialog) and runs the item's
 * own `onPicked` off the main thread. Built by [CatalogRendererHost.rememberPickers].
 */
class CatalogPickers(
    val pickFolder: (FolderPickItem) -> Unit,
    val pickDocument: (DocumentPickItem) -> Unit,
)

/**
 * What the Settings renderer asks of the program that draws it (tracker #1002, Design A, step A3). The renderer owns the
 * screen, the rows, the focus and the pad; everything that is the platform's or the program's own is asked here, the way
 * the library and launcher are asked of `GamingHost`. Each member names one thing the renderer used to reach for
 * directly on Android.
 */
interface CatalogRendererHost {
    /** The glyphs and pictures this program draws rows with. */
    val visuals: CatalogVisuals

    /** The context handed to the catalog's builders and callbacks; the same one for as long as the screen shows. */
    @Composable
    fun rememberContext(): CatalogContext

    /** The system's Back (Android's back dispatcher). A host whose Back arrives as the pad's B draws nothing here. */
    @Composable
    fun HandleBack(onBack: () -> Unit)

    /** [onResumed] runs each time the person comes back to the program's window (not the first time it shows). */
    @Composable
    fun OnHostResumed(onResumed: () -> Unit)

    /** One navigation cue. A host with no sounds does nothing. */
    fun playSound(sound: UiSound)

    /** Called inside a dialog or popup the renderer opens: the pad belongs to that dialog while it shows. */
    @Composable
    fun GatePadInThisDialog()

    /** The folder and document pickers for this screen; [onStatus] gets a row's line while it works, [onDone] runs after. */
    @Composable
    fun rememberPickers(onStatus: (id: String, line: String?) -> Unit, onDone: () -> Unit): CatalogPickers

    /** Opens the program's own screen for [item] (Android: the activity its intent names). */
    fun openSubScreen(context: CatalogContext, item: SubScreenItem)

    /** The words for an error a row's action ended with, for its status line. */
    fun failureText(area: String, error: Throwable): String

    /** A screen of the catalog has opened: the host may explain a feature that lives on it, once. */
    suspend fun onScreenOpened(context: CatalogContext, screenId: String)

    /** Whether the person wants each row's sentence under the row (Settings, Info text: Under each row). */
    fun infoUnderRows(context: CatalogContext): Boolean

    /** Whether the device has no network at all; read off the main thread. */
    suspend fun isOffline(context: CatalogContext): Boolean

    /** The label of the row that opens a group's Advanced rows. Read only for a group that has some. */
    fun advancedLabel(): String

    /** The label of the search field's clear button. */
    @Composable
    fun clearSearchLabel(): String

    /** Visible action that commits the in-row edit. */
    @Composable
    fun commitTextLabel(): String
}

/**
 * The [CatalogRendererHost] a JVM or native program provides once at its window's root, so every Settings screen and
 * sheet drawn under it uses it ([rememberCatalogRendererHost]). OniiDroid does not read it.
 */
val LocalCatalogRendererHost = androidx.compose.runtime.staticCompositionLocalOf<CatalogRendererHost?> { null }
