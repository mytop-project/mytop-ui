// A stand-in for android.util.Log on Linux and Windows native: one line per message on standard output.
package android.util

object Log {
    fun v(tag: String, message: String): Int = write("V", tag, message, null)
    fun d(tag: String, message: String): Int = write("D", tag, message, null)
    fun i(tag: String, message: String): Int = write("I", tag, message, null)
    fun w(tag: String, message: String): Int = write("W", tag, message, null)
    fun w(tag: String, message: String, cause: Throwable?): Int = write("W", tag, message, cause)
    fun w(tag: String, cause: Throwable): Int = write("W", tag, "", cause)
    fun e(tag: String, message: String): Int = write("E", tag, message, null)
    fun e(tag: String, message: String, cause: Throwable?): Int = write("E", tag, message, cause)
    fun d(tag: String, message: String, cause: Throwable?): Int = write("D", tag, message, cause)
    fun i(tag: String, message: String, cause: Throwable?): Int = write("I", tag, message, cause)

    private fun write(level: String, tag: String, message: String, cause: Throwable?): Int {
        val line = "$level/$tag: $message" + (cause?.let { "\n${it.stackTraceToString()}" } ?: "")
        println(line)
        return line.length
    }
}
