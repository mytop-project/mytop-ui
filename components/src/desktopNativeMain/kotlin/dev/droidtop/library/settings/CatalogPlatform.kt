package dev.droidtop.library.settings

actual abstract class CatalogContext {
    /** The host's own folder for its settings and data. */
    abstract val dataDirectory: String

    /** What the host does for a catalog beyond common code ([CatalogServices]). */
    open val services: CatalogServices get() = CatalogServices.None
}

/** The context a desktop or JVM host hands its catalogs; build one and keep it for the life of the window. */
class DesktopCatalogContext(
    override val dataDirectory: String,
    override val services: CatalogServices = CatalogServices.None,
) : CatalogContext()

actual fun catalogLog(tag: String, line: String) {
    println("$tag: $line")
}

actual val catalogIoDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default
