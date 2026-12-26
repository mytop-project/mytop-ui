package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UpdateDashboardTest {
    @Test fun everyOfferAppearsOnceInTheRightSectionAndOnlyReadyOffersBatch() {
        fun entry(id: String, phase: UpdatePhase, batch: Boolean = false) = UpdateDashboardEntry(id, phase, id, batch)
        val ready = entry("store-game", UpdatePhase.AVAILABLE, true)
        val dashboard = UpdateDashboard(listOf(
            entry("launcher", UpdatePhase.AVAILABLE),
            ready, ready,
            entry("held", UpdatePhase.IN_PROGRESS),
            entry("source", UpdatePhase.NEEDS_ATTENTION),
            entry("failed", UpdatePhase.NEEDS_ATTENTION),
            entry("check", UpdatePhase.CURRENT),
        ))
        assertEquals(listOf("launcher", "store-game"), dashboard.inPhase(UpdatePhase.AVAILABLE).map { it.id })
        assertEquals(listOf("store-game"), dashboard.batch.map { it.id })
        assertEquals(6, dashboard.rows.size)
    }

    @Test fun catalogGroupsShareOnePageAndStableIds() {
        val dashboard = UpdateDashboard(UpdatePhase.entries.map { UpdateDashboardEntry(it.name, it, it.name) })
        val groups = dashboard.groups("Updates", { phase, count -> "$phase $count" }, { ActionItem(it, it) })
        assertEquals(listOf("updates_available", "updates_in_progress", "updates_needs_attention", "updates_current"), groups.map { it.id })
        assertEquals(4, groups.flatMap { it.items }.map { it.id }.distinct().size)
        assertEquals(listOf("Updates"), groups.map { it.category }.distinct())
    }

    @Test fun unavailableOrRunningEntriesCannotBeMarkedBatchReady() {
        UpdatePhase.entries.filter { it != UpdatePhase.AVAILABLE }.forEach { phase ->
            assertFailsWith<IllegalArgumentException> { UpdateDashboardEntry("offer", phase, Unit, true) }
        }
    }
}
