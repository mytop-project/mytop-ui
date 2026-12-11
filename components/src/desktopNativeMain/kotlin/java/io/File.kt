// A stand-in for java.io.File on Linux and Windows native, so code written for Android compiles there unchanged.
// It covers what the Gaming Mode sources use; add to it when they need more.
package java.io

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import okio.buffer
import okio.use

typealias IOException = okio.IOException

class File(path: String) : Comparable<File> {
    constructor(parent: String, child: String) : this(join(parent, child))
    constructor(parent: File?, child: String) : this(if (parent == null) child else join(parent.path, child))

    val path: String = normalize(path)

    val name: String get() = path.substringAfterLast('/')
    val extension: String get() = name.substringAfterLast('.', "")
    val nameWithoutExtension: String get() = name.substringBeforeLast('.')

    val parent: String?
        get() {
            val cut = path.lastIndexOf('/')
            return when {
                cut < 0 || path == "/" -> null
                cut == 0 -> "/"
                else -> path.substring(0, cut)
            }
        }
    val parentFile: File? get() = parent?.let(::File)

    val isAbsolute: Boolean get() = path.startsWith("/") || (path.length > 2 && path[1] == ':')

    val absolutePath: String
        get() = if (isAbsolute) path else join(fs.canonicalize(".".toPath()).toString(), path)
    val absoluteFile: File get() = File(absolutePath)

    /** Links resolved when the file exists; the absolute path otherwise. */
    val canonicalPath: String
        get() = try {
            fs.canonicalize(okioPath).toString()
        } catch (_: IOException) {
            absolutePath
        }
    val canonicalFile: File get() = File(canonicalPath)

    private val okioPath: Path get() = path.ifEmpty { "." }.toPath()

    /** What the path leads to, following links as java.io.File does; null when there is nothing there. */
    private fun metadata() = if (path.isEmpty()) null else try {
        fs.metadataOrNull(fs.canonicalize(okioPath))
    } catch (_: IOException) {
        null
    }

    fun exists(): Boolean = metadata() != null
    val isFile: Boolean get() = metadata()?.isRegularFile == true
    val isDirectory: Boolean get() = metadata()?.isDirectory == true
    fun length(): Long = metadata()?.size ?: 0L
    fun lastModified(): Long = metadata()?.lastModifiedAtMillis ?: 0L
    fun canRead(): Boolean = exists()

    fun list(): Array<String>? = if (!isDirectory) null else try {
        fs.list(okioPath).map { it.name }.toTypedArray()
    } catch (_: IOException) {
        null
    }

    fun listFiles(): Array<File>? = list()?.let { names -> Array(names.size) { File(this, names[it]) } }
    fun listFiles(filter: (File) -> Boolean): Array<File>? = listFiles()?.filter(filter)?.toTypedArray()

    /** True only when this call made the directory. */
    fun mkdirs(): Boolean = !exists() && succeeded { fs.createDirectories(okioPath) }
    fun mkdir(): Boolean = !exists() && succeeded { fs.createDirectory(okioPath) }

    /** Removes a file or an empty directory. */
    fun delete(): Boolean = succeeded { fs.delete(okioPath, mustExist = true) }

    /** Removes a whole tree; a link inside it is removed, never followed. */
    fun deleteRecursively(): Boolean = succeeded { fs.deleteRecursively(okioPath, mustExist = false) }

    fun renameTo(target: File): Boolean = succeeded { fs.atomicMove(okioPath, target.okioPath) }

    fun createNewFile(): Boolean = !exists() && succeeded { fs.write(okioPath) {} }

    fun readBytes(): ByteArray = fs.read(okioPath) { readByteArray() }
    fun readText(): String = fs.read(okioPath) { readUtf8() }
    fun writeBytes(bytes: ByteArray) {
        fs.write(okioPath) { write(bytes) }
    }
    fun writeText(text: String) {
        fs.write(okioPath) { writeUtf8(text) }
    }
    fun appendText(text: String) {
        fs.appendingSink(okioPath).buffer().use { it.writeUtf8(text) }
    }

    fun readLines(): List<String> = buildList { forEachLine { add(it) } }
    fun forEachLine(action: (String) -> Unit) {
        fs.read(okioPath) {
            while (true) action(readUtf8Line() ?: break)
        }
    }

    fun copyTo(target: File, overwrite: Boolean = false): File {
        if (!overwrite && target.exists()) throw IOException("The file already exists: ${target.path}")
        target.parentFile?.mkdirs()
        fs.copy(okioPath, target.okioPath)
        return target
    }

    /** Whether this path lies at or under [other], compared by whole names. */
    fun startsWith(other: File): Boolean =
        path == other.path || path.startsWith(other.path.trimEnd('/') + "/")
    fun startsWith(other: String): Boolean = startsWith(File(other))

    /** This path written from [base]; only for a path under it. */
    fun relativeTo(base: File): File {
        require(startsWith(base)) { "$path is not under ${base.path}" }
        return File(path.removePrefix(base.path).trimStart('/'))
    }

    fun resolve(child: String): File = File(this, child)

    override fun compareTo(other: File): Int = path.compareTo(other.path)
    override fun equals(other: Any?): Boolean = other is File && other.path == path
    override fun hashCode(): Int = path.hashCode()
    override fun toString(): String = path

    companion object {
        const val separator: String = "/"
        const val separatorChar: Char = '/'

        private val fs get() = FileSystem.SYSTEM

        private fun normalize(raw: String): String {
            val single = raw.replace('\\', '/').replace(Regex("(?<!^)/{2,}"), "/")
            return if (single.length > 1) single.trimEnd('/').ifEmpty { "/" } else single
        }

        private fun join(parent: String, child: String): String =
            if (parent.isEmpty()) "/$child" else "${parent.trimEnd('/')}/${child.trimStart('/')}"

        private inline fun succeeded(block: () -> Unit): Boolean = try {
            block()
            true
        } catch (_: IOException) {
            false
        }
    }
}
