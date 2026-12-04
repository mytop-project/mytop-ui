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

/** Selects the highest-priority active job, keeping the previous job among equally ranked jobs. */
fun <Job> selectActivityJob(
    active: List<Job>,
    keep: String?,
    priority: (Job) -> Int,
    id: (Job) -> String?,
): Job? = active.minWithOrNull(
    compareBy(priority, { job -> keep == null || id(job) != keep }),
)
