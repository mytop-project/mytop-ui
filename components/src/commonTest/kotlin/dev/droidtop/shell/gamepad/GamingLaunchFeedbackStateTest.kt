package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GamingLaunchFeedbackStateTest {
    @Test
    fun lateAttemptCannotDismissNewFeedback() {
        val feedback = GamingLaunchFeedbackState<String>()
        val first = feedback.show("first")
        feedback.dismiss()
        val second = feedback.show("second")

        feedback.dismiss(first)
        assertEquals("second", feedback.current)
        feedback.dismiss(second)
        assertNull(feedback.current)
    }
}
