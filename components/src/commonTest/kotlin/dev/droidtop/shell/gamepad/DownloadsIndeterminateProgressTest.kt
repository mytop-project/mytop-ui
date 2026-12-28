package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.JobLook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DownloadsIndeterminateProgressTest {
    @Test fun onlyExplicitUnknownSentinelUsesIndeterminateState() {
        assertEquals(-1f, downloadsJobProgress(-1f, JobLook.CHECKING))
        assertNull(downloadsKnownProgress(-1f))
        for (look in JobLook.entries.filter { it != JobLook.CHECKING }) {
            assertNull(downloadsJobProgress(-1f, look))
        }
        assertNull(downloadsJobProgress(-1f, null))
        for (invalid in listOf(null, -2f, -0.1f, 1.1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull(downloadsJobProgress(invalid, JobLook.CHECKING))
        }
        assertEquals(0f, downloadsJobProgress(0f, JobLook.ACTIVE))
        assertEquals(.5f, downloadsJobProgress(.5f, JobLook.ACTIVE))
        assertEquals(1f, downloadsJobProgress(1f, JobLook.DONE))
    }
}
