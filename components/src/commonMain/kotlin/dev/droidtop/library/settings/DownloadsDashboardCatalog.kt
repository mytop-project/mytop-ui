package dev.droidtop.library.settings

/**
 * The existing catalog renders every job, using the host's own job row (and
 * its real action). Finished jobs stay out of the live sections. The host can
 * supply one navigation row for its history, even when nothing is running.
 */
fun <T> DownloadsDashboard<T>.groups(
    category: String?,
    title: (DownloadPhase, Int) -> String,
    item: (T) -> CatalogItem,
    history: CatalogItem? = null,
): List<CatalogGroup> = buildList {
    for (phase in DownloadPhase.entries) {
        if (phase == DownloadPhase.FINISHED) continue
        val section = inPhase(phase)
        if (section.isEmpty()) continue
        val id = when (phase) {
            DownloadPhase.ACTIVE -> "plugin_jobs_current"
            DownloadPhase.WAITING -> "plugin_jobs_waiting"
            DownloadPhase.PAUSED -> "plugin_jobs_paused"
            DownloadPhase.NEEDS_ATTENTION -> "plugin_jobs_attention"
            DownloadPhase.FINISHED -> error("Finished rows belong in history")
        }
        add(CatalogGroup(id = id, title = title(phase, section.size), items = section.map { item(it.value) }, category = category))
    }
    if (history != null) add(CatalogGroup(id = "plugin_jobs_history_link", title = null, items = listOf(history), category = category))
}
