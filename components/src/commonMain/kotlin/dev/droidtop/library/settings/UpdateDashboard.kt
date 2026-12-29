package dev.droidtop.library.settings

/** An update's presentation, not a second download engine. The host supplies real offers and job states. */
enum class UpdatePhase { AVAILABLE, IN_PROGRESS, NEEDS_ATTENTION, CURRENT }

/**
 * A single item in the dashboard. Only a ready, directly executable offer may join the batch.
 * The self-update, which can end the host process, always has its own action.
 */
data class UpdateDashboardEntry<T>(
    val id: String,
    val phase: UpdatePhase,
    val value: T,
    val batchReady: Boolean = false,
) {
    init {
        require(!batchReady || phase == UpdatePhase.AVAILABLE)
    }
}

/**
 * One list with sections, used by any host through its existing catalog renderer. No duplicate
 * "all" or source views. Source-specific row actions stay with the host's catalog adapter.
 *
 * Overlapping host reports for one id collapse to a single actual row that sits at the id's first
 * occurrence. Among conflicting reports the selected one is, in order: IN_PROGRESS (so no second
 * start is offered), NEEDS_ATTENTION, CURRENT, then AVAILABLE. Among AVAILABLE reports a first
 * non-ready offer wins over ready ones, so a conflicting id never joins the batch. Reports of equal
 * priority keep host order. This is a presentation tie-break, not a claim about chronology.
 */
class UpdateDashboard<T>(entries: List<UpdateDashboardEntry<T>>) {
    val rows: List<UpdateDashboardEntry<T>> = entries.groupBy { it.id }.values.map { it.selectReport() }
    fun inPhase(phase: UpdatePhase): List<UpdateDashboardEntry<T>> = rows.filter { it.phase == phase }
    val batch: List<UpdateDashboardEntry<T>> get() = rows.filter { it.batchReady }
}

/** Lower wins. A non-ready offer outranks a ready one so conflicting readiness never batches. */
private fun <T> UpdateDashboardEntry<T>.precedence(): Int = when (phase) {
    UpdatePhase.IN_PROGRESS -> 0
    UpdatePhase.NEEDS_ATTENTION -> 1
    UpdatePhase.CURRENT -> 2
    UpdatePhase.AVAILABLE -> if (batchReady) 4 else 3
}

/** Picks the winning report; the strict comparison keeps the earliest of equal priority. */
private fun <T> List<UpdateDashboardEntry<T>>.selectReport(): UpdateDashboardEntry<T> =
    drop(1).fold(first()) { best, next -> if (next.precedence() < best.precedence()) next else best }
