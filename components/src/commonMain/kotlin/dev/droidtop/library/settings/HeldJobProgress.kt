package dev.droidtop.library.settings

/** Keeps a displayed job's known progress from going backward as its snapshots arrive. */
class HeldJobProgress {
    var jobId: String? = null
        private set
    private var fraction = -1f

    fun update(id: String?, nextFraction: Float): Float {
        val next = if (id != null && id == jobId && nextFraction >= 0f) maxOf(fraction, nextFraction) else nextFraction
        jobId = id
        fraction = next
        return next
    }
}
