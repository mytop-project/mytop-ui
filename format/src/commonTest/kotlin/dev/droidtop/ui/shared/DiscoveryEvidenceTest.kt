package dev.droidtop.ui.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class DiscoveryEvidenceTest {
    @Test fun onlySuccessfulCurrentAnswerCanBeLive() {
        assertEquals(DiscoveryEvidence.SAVED, discoveryEvidence(false, false, false))
        assertEquals(DiscoveryEvidence.SAVED, discoveryEvidence(false, true, true))
        assertEquals(DiscoveryEvidence.LIVE_PENDING, discoveryEvidence(true, true, false))
        assertEquals(DiscoveryEvidence.LIVE_FAILED, discoveryEvidence(true, false, true))
        assertEquals(DiscoveryEvidence.LIVE_FAILED, discoveryEvidence(true, true, true))
        assertEquals(DiscoveryEvidence.LIVE, discoveryEvidence(true, false, false))
    }

    @Test fun liveRequestsRequireConnectedEnabledSourceAndExplicitNewAction() {
        for (live in listOf(false, true)) for (offline in listOf(false, true)) for (count in 0..3) {
            assertEquals(!live && !offline && count > 0, mayRequestDiscoveryLive(live, offline, count))
        }
    }
}
