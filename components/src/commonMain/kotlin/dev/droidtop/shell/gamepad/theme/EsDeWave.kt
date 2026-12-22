package dev.droidtop.shell.gamepad.theme

/** The sample formats a theme's .wav may hold for a host to play it without converting it. */
enum class WaveEncoding(val bytesPerSample: Int) { U8(1), S16LE(2), S32LE(4), F32LE(4) }

/**
 * A theme sound's samples as a host's mixer takes them: [dataBytes] bytes of [encoding] at [dataOffset] in the file,
 * interleaved over [channels] at [sampleRate] Hz.
 */
data class WavePcm(
    val encoding: WaveEncoding,
    val channels: Int,
    val sampleRate: Int,
    val dataOffset: Int,
    val dataBytes: Int,
) {
    val durationMs: Long get() = dataBytes.toLong() * 1000L / (sampleRate.toLong() * channels * encoding.bytesPerSample)
}

/** The largest sample a navigation sound may carry (Android's SoundPool limit, which every host keeps). */
const val NAVIGATION_SOUND_MAX_DATA_BYTES = 1024 * 1024

private const val FORMAT_PCM = 1
private const val FORMAT_FLOAT = 3
private const val FORMAT_EXTENSIBLE = 0xFFFE

/**
 * Reads a navigation sound from a theme someone else wrote (ES-DE themes are downloaded from their authors), so it
 * checks every field instead of trusting the file: a RIFF WAVE with its `fmt ` chunk before its `data` chunk, integer
 * PCM of 8, 16 or 32 bits or 32-bit float (a WAVE_FORMAT_EXTENSIBLE header is read for its sub-format), one to eight
 * channels, a sample rate up to 384 kHz, a block size that matches, and samples that lie inside [bytes] and are no more
 * than [maxDataBytes]. Answers null for anything else (24-bit, compressed, cut short, oversized), and the host then
 * falls back to its own sound. The samples are left in place; trailing bytes of a partial frame are dropped.
 */
fun readWavePcm(bytes: ByteArray, maxDataBytes: Int = NAVIGATION_SOUND_MAX_DATA_BYTES): WavePcm? {
    fun u16(at: Int): Int = (bytes[at].toInt() and 0xFF) or ((bytes[at + 1].toInt() and 0xFF) shl 8)
    fun u32(at: Int): Long = u16(at).toLong() or (u16(at + 2).toLong() shl 16)
    fun tag(at: Int): String = CharArray(4) { (bytes[at + it].toInt() and 0xFF).toChar() }.concatToString()

    if (bytes.size < 12 || tag(0) != "RIFF" || tag(8) != "WAVE") return null
    var at = 12L
    var format: Triple<WaveEncoding, Int, Int>? = null
    while (at + 8 <= bytes.size) {
        val id = tag(at.toInt())
        val size = u32(at.toInt() + 4)
        val body = at + 8
        if (body + size > bytes.size) {
            // Only the samples may run past the end (a header written before the recording stopped); trim them.
            if (id != "data") return null
        }
        when (id) {
            "fmt " -> {
                if (size < 16) return null
                val b = body.toInt()
                var formatTag = u16(b)
                val channels = u16(b + 2)
                val sampleRate = u32(b + 4)
                val blockAlign = u16(b + 12)
                val bits = u16(b + 14)
                if (formatTag == FORMAT_EXTENSIBLE) {
                    if (size < 40) return null
                    formatTag = u16(b + 24)
                }
                val encoding = when {
                    formatTag == FORMAT_PCM && bits == 8 -> WaveEncoding.U8
                    formatTag == FORMAT_PCM && bits == 16 -> WaveEncoding.S16LE
                    formatTag == FORMAT_PCM && bits == 32 -> WaveEncoding.S32LE
                    formatTag == FORMAT_FLOAT && bits == 32 -> WaveEncoding.F32LE
                    else -> return null
                }
                if (channels !in 1..8 || sampleRate !in 1L..384_000L) return null
                if (blockAlign != channels * encoding.bytesPerSample) return null
                format = Triple(encoding, channels, sampleRate.toInt())
            }
            "data" -> {
                val (encoding, channels, sampleRate) = format ?: return null
                val available = minOf(size, bytes.size - body)
                val frame = channels * encoding.bytesPerSample
                val whole = available - available % frame
                if (whole <= 0 || whole > maxDataBytes) return null
                return WavePcm(encoding, channels, sampleRate, body.toInt(), whole.toInt())
            }
        }
        at = body + size + (size and 1L)
    }
    return null
}
