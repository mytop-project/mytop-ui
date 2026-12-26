package dev.droidtop.ui.shared

/** Carried indexed results remain saved until their own source answers live successfully. */
enum class DiscoveryEvidence { SAVED, LIVE, LIVE_PENDING, LIVE_FAILED }

fun discoveryEvidence(live: Boolean, pending: Boolean, failed: Boolean): DiscoveryEvidence = when {
    !live -> DiscoveryEvidence.SAVED
    failed -> DiscoveryEvidence.LIVE_FAILED
    pending -> DiscoveryEvidence.LIVE_PENDING
    else -> DiscoveryEvidence.LIVE
}

fun mayRequestDiscoveryLive(live: Boolean, offline: Boolean, enabledSources: Int): Boolean =
    !live && !offline && enabledSources > 0
