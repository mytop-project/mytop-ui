package dev.droidtop.library.settings

/**
 * A file or folder a picker chose ([FolderPickItem], [DocumentPickItem]): on Android the text of a document or tree
 * URI (`content://...`, which the Android host parses back into an `android.net.Uri`), elsewhere a plain path.
 * A class of its own because Android's `Uri` cannot stand behind an `expect` class. It is here, not in
 * portable/settings, because every host that compiles library/ needs it.
 */
class CatalogUri(val value: String) {
    override fun toString(): String = value

    override fun equals(other: Any?): Boolean = other is CatalogUri && other.value == value

    override fun hashCode(): Int = value.hashCode()
}
