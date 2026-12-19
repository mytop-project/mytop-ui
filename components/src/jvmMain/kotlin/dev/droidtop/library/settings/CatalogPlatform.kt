package dev.droidtop.library.settings

actual class CatalogContext(
    /** The host's own folder for its settings and data. */
    val dataDirectory: String,
    /** What the host does for a catalog beyond common code ([CatalogServices]). */
    val services: CatalogServices = CatalogServices.None,
)

actual class CatalogUri(val path: String) {
    override fun toString(): String = path

    override fun equals(other: Any?): Boolean = other is CatalogUri && other.path == path

    override fun hashCode(): Int = path.hashCode()
}
