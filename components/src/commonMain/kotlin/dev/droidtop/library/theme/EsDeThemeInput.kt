package dev.droidtop.library.theme

/** A host's filesystem access for a theme document and its relative includes. */
interface EsDeThemeFile {
    val isFile: Boolean
    val parent: EsDeThemeFile
    val path: String
    fun resolve(relativePath: String): EsDeThemeFile
    fun readText(): String
}

enum class EsDeXmlEvent { START_TAG, END_TAG, TEXT, END_DOCUMENT, OTHER }

/** The XML events used by the ES-DE reader. Implementations provide decoding and entity handling. */
interface EsDeXmlCursor {
    val eventType: EsDeXmlEvent
    val name: String
    val depth: Int
    val text: String
    fun attribute(name: String): String?
    fun next(): EsDeXmlEvent
}
