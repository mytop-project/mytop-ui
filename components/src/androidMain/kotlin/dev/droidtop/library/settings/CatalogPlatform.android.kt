package dev.droidtop.library.settings

actual typealias CatalogContext = android.content.Context

// runCatching: a JVM unit test has no android.util.Log.
actual fun catalogLog(tag: String, line: String) {
    runCatching { android.util.Log.i(tag, line) }
}

actual val catalogIoDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO
