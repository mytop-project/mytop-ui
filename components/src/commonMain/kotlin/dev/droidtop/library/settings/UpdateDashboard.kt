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
 */
class UpdateDashboard<T>(entries: List<UpdateDashboardEntry<T>>) {
    val rows: List<UpdateDashboardEntry<T>> = entries.distinctBy { it.id }
    fun inPhase(phase: UpdatePhase): List<UpdateDashboardEntry<T>> = rows.filter { it.phase == phase }
    val batch: List<UpdateDashboardEntry<T>> get() = rows.filter { it.batchReady }

}
