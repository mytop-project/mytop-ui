package dev.droidtop.library.settings

/** Stable order never depends on measured progress or wall-clock time. */
fun <T> UpdateDashboard<T>.groups(
    category: String,
    title: (UpdatePhase, Int) -> String,
    item: (T) -> CatalogItem,
): List<CatalogGroup> = UpdatePhase.entries.mapNotNull { phase ->
    val section = inPhase(phase)
    if (section.isEmpty()) null else CatalogGroup(
        id = "updates_${phase.name.lowercase()}",
        title = title(phase, section.size),
        items = section.map { item(it.value) },
        category = category,
    )
}
