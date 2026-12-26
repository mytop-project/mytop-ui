package dev.droidtop.library.settings

/** Presentation only: a host maps its real job and report states here. */
enum class DownloadPhase { ACTIVE, WAITING, PAUSED, NEEDS_ATTENTION, FINISHED }

/**
 * Bytes reported by a transfer with a known, positive total. No estimated
 * bytes, no percentages converted to bytes and no clamping an invalid report.
 */
data class DownloadTransferBytes(val done: Long, val total: Long) {
    init {
        require(total > 0 && done in 0..total)
    }

    val fraction: Float get() = (done.toDouble() / total.toDouble()).toFloat()

    companion object {
        /** Host reports may use negative sentinels for unknown figures. */
        fun knownOrNull(done: Long?, total: Long?): DownloadTransferBytes? =
            if (done != null && total != null && total > 0 && done in 0..total) DownloadTransferBytes(done, total) else null
    }
}

/**
 * The same host job stays the same row as it changes phase. [isTransfer] is
 * the host's actual classification, not inferred from a percentage. An
 * active transfer with unknown bytes still contributes to the transfer count.
 */
data class DownloadDashboardEntry<T>(
    val id: String,
    val phase: DownloadPhase,
    val value: T,
    val isTransfer: Boolean = false,
    val bytes: DownloadTransferBytes? = null,
) {
    init {
        require(id.isNotBlank())
        require(bytes == null || isTransfer)
    }
}

/**
 * One live dashboard, with presentation order supplied by the host. Transfer
 * jobs lead the active section, in the supplied order within each subgroup;
 * this is not queue order or a promise of scheduling. Finished rows belong to
 * the host's history/recent-success view. No actions or logistics live here.
 */
class DownloadsDashboard<T>(entries: List<DownloadDashboardEntry<T>>) {
    val rows: List<DownloadDashboardEntry<T>> = entries.distinctBy { it.id }

    private val active = rows.filter { it.phase == DownloadPhase.ACTIVE }
    private val activeTransfers = active.filter { it.isTransfer }

    fun inPhase(phase: DownloadPhase): List<DownloadDashboardEntry<T>> =
        if (phase == DownloadPhase.ACTIVE) activeTransfers + active.filterNot { it.isTransfer }
        else rows.filter { it.phase == phase }

    val finished: List<DownloadDashboardEntry<T>> get() = inPhase(DownloadPhase.FINISHED)

    val activeTransferCount: Int get() = activeTransfers.size

    /**
     * Aggregate active transfer progress, only if every real active transfer
     * reports valid bytes. Non-transfer jobs, waiting jobs and paused jobs do
     * not contribute. Conflicting/duplicate IDs or overflowing totals hide the
     * aggregate rather than display an incomplete or misleading value.
     */
    val activeTransferBytes: DownloadTransferBytes? =
        if (entries.size != rows.size) null else aggregateTransfers(activeTransfers)

    private fun aggregateTransfers(transfers: List<DownloadDashboardEntry<T>>): DownloadTransferBytes? {
        if (transfers.isEmpty()) return null
        var done = 0L
        var total = 0L
        for (transfer in transfers) {
            val bytes = transfer.bytes ?: return null
            if (Long.MAX_VALUE - done < bytes.done || Long.MAX_VALUE - total < bytes.total) return null
            done += bytes.done
            total += bytes.total
        }
        return DownloadTransferBytes(done, total)
    }
}
