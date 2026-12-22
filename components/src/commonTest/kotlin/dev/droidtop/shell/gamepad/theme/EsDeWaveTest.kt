package dev.droidtop.shell.gamepad.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A theme's navigation sound is checked field by field before a host plays it. */
class EsDeWaveTest {

    private fun wave(
        formatTag: Int = 1,
        channels: Int = 2,
        sampleRate: Int = 44_100,
        bits: Int = 16,
        samples: Int = 400,
        dataSize: Int? = null,
        extra: ByteArray = ByteArray(0),
    ): ByteArray {
        val out = mutableListOf<Byte>()
        fun ascii(text: String) = text.forEach { out += it.code.toByte() }
        fun le(value: Long, count: Int) = repeat(count) { out += ((value shr (8 * it)) and 0xFF).toByte() }
        val block = channels * bits / 8
        ascii("RIFF"); le(0, 4); ascii("WAVE")
        if (extra.isNotEmpty()) { ascii("LIST"); le(extra.size.toLong(), 4); extra.forEach { out += it }; if (extra.size % 2 == 1) out += 0 }
        ascii("fmt "); le(16, 4); le(formatTag.toLong(), 2); le(channels.toLong(), 2); le(sampleRate.toLong(), 4)
        le(sampleRate.toLong() * block, 4); le(block.toLong(), 2); le(bits.toLong(), 2)
        ascii("data"); le((dataSize ?: samples).toLong(), 4); repeat(samples) { out += 0 }
        return out.toByteArray()
    }

    @Test
    fun readsPlainPcmAndSkipsOtherChunks() {
        val pcm = readWavePcm(wave(extra = byteArrayOf(1, 2, 3)))
        assertEquals(WavePcm(WaveEncoding.S16LE, 2, 44_100, 56, 400), pcm)
        assertEquals(WaveEncoding.F32LE, readWavePcm(wave(formatTag = 3, bits = 32))?.encoding)
        assertEquals(WaveEncoding.U8, readWavePcm(wave(channels = 1, bits = 8))?.encoding)
    }

    @Test
    fun trimsSamplesThatRunPastTheEndToWholeFrames() {
        assertEquals(400, readWavePcm(wave(samples = 402, dataSize = 1_000))?.dataBytes)
    }

    @Test
    fun refusesWhatAHostShouldNotPlay() {
        assertNull(readWavePcm(wave(bits = 24)))
        assertNull(readWavePcm(wave(formatTag = 2)))
        assertNull(readWavePcm(wave(channels = 0)))
        assertNull(readWavePcm(wave(channels = 9)))
        assertNull(readWavePcm(wave(samples = 2_000), maxDataBytes = 1_000))
        assertNull(readWavePcm(wave(samples = 0)))
        assertNull(readWavePcm(wave().copyOf(30)))
        assertNull(readWavePcm(ByteArray(64)))
    }
}
