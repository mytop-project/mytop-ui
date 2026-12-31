package dev.droidtop.notices

import java.io.File
import kotlin.test.Test

/**
 * Writes the notice colours of every palette in qt/tests/notice-inputs.txt, so CI can hold mytop-ui's C++ port
 * (qt/src/noticemath.cpp) to this implementation (mytop-project/tracker#1034). Runs only when NOTICE_VECTORS_OUT is
 * set (the Qt workflow sets it); otherwise it does nothing.
 *
 * Output, one line per palette: name, then infoInk infoPlate onInfo cautionInk cautionPlate onCaution dangerInk
 * dangerPlate onDanger dangerFill onDangerFill muted as 8-digit hex, then infoNeutral and separated as 0 or 1.
 */
class NoticeVectorWriter {
    @Test
    fun `write the notice vectors when asked`() {
        val out = System.getenv("NOTICE_VECTORS_OUT") ?: return
        val input = File(System.getenv("NOTICE_VECTORS_IN") ?: "../qt/tests/notice-inputs.txt")
        val lines = input.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
            val f = line.split(Regex("\\s+"))
            fun c(i: Int) = f[i].toLong(16).toInt()
            val inputs = NoticeInputs(c(1), c(2), c(3), c(4), c(5), c(6), c(7))
            val n = NoticeColors.derive(inputs, highContrast = f[8] == "1")
            val colours = listOf(
                n.infoInk, n.infoPlate, n.onInfo, n.cautionInk, n.cautionPlate, n.onCaution,
                n.dangerInk, n.dangerPlate, n.onDanger, n.dangerFill, n.onDangerFill, n.muted,
            ).joinToString(" ") { it.toUInt().toString(16).uppercase().padStart(8, '0') }
            "${f[0]} $colours ${if (n.infoNeutral) 1 else 0} ${if (n.separated) 1 else 0}"
        }
        File(out).writeText(lines.joinToString("\n", postfix = "\n"))
    }
}
