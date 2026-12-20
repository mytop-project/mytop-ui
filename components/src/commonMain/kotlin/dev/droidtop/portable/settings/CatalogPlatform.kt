package dev.droidtop.library.settings

// This file sits in portable/settings, not library/settings, on purpose: OniiDroid compiles library/ as plain Android
// source and keeps its own notice types and a typealias for CatalogContext (tracker #1002, step A2). The package is
// still dev.droidtop.library.settings.

/**
 * What a settings callback is handed: the host's own context (tracker #1002, Design A).
 *
 * On Android it is `android.content.Context` itself, so droidtop's catalogs keep reading it as before. On the native
 * desktop and the JVM a host builds one `DesktopCatalogContext` (its data directory and its [CatalogServices]). Common
 * code never looks inside it; it only passes it back to the host's own callbacks. Abstract because Android's is.
 */
expect abstract class CatalogContext

/**
 * The few things a desktop host does for a catalog that no common code can: open a folder in the file manager, run a
 * program. Hosts that do not need one leave the default, which does nothing and says so by returning false.
 */
interface CatalogServices {
    /** Opens [path] in the file manager. False when the host cannot. */
    fun openFolder(path: String): Boolean = false

    /** Runs [command] (program first) without waiting. False when the host cannot or the program did not start. */
    fun runCommand(command: List<String>): Boolean = false

    companion object {
        /** A host with no services. */
        val None: CatalogServices = object : CatalogServices {}
    }
}

/**
 * One diagnostic line from catalog code (a settings page that took long to read, one that failed): Logcat on Android,
 * standard output elsewhere. Never user-facing text and never a secret.
 */
expect fun catalogLog(tag: String, line: String)

/**
 * Where a catalog's blocking reads run (preferences, disk, the package manager): Android's and the JVM's IO
 * dispatcher, the default pool on the native desktop, where there is no IO one in common code.
 */
expect val catalogIoDispatcher: kotlinx.coroutines.CoroutineDispatcher
