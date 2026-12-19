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

actual abstract class CatalogUri {
    /** The path the picker chose. */
    abstract val path: String
}

class PathCatalogUri(override val path: String) : CatalogUri() {
    override fun toString(): String = path

    override fun equals(other: Any?): Boolean = other is PathCatalogUri && other.path == path

    override fun hashCode(): Int = path.hashCode()
}
