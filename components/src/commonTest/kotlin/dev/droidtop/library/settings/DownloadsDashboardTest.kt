package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DownloadsDashboardTest {
    private fun job(
        id: String,
        phase: DownloadPhase,
        transfer: Boolean = false,
        bytes: DownloadTransferBytes? = null,
    ) = DownloadDashboardEntry(id, phase, id, transfer, bytes)

    @Test fun activeTransfersLeadWithoutReorderingEitherSubgroup() {
        val dashboard = DownloadsDashboard(listOf(
            job("scan-a", DownloadPhase.ACTIVE),
            job("transfer-a", DownloadPhase.ACTIVE, true, DownloadTransferBytes(30, 100)),
            job("paused", DownloadPhase.PAUSED, true, DownloadTransferBytes(40, 100)),
            job("scan-b", DownloadPhase.ACTIVE),
            job("transfer-b", DownloadPhase.ACTIVE, true, DownloadTransferBytes(10, 20)),
            job("waiting", DownloadPhase.WAITING, true),
            job("attention", DownloadPhase.NEEDS_ATTENTION),
            job("done", DownloadPhase.FINISHED),
        ))
        assertEquals(listOf("transfer-a", "transfer-b", "scan-a", "scan-b"), dashboard.inPhase(DownloadPhase.ACTIVE).map { it.id })
        assertEquals(listOf("paused"), dashboard.inPhase(DownloadPhase.PAUSED).map { it.id })
        assertEquals(listOf("waiting"), dashboard.inPhase(DownloadPhase.WAITING).map { it.id })
        assertEquals(listOf("attention"), dashboard.inPhase(DownloadPhase.NEEDS_ATTENTION).map { it.id })
        assertEquals(listOf("done"), dashboard.finished.map { it.id })
        assertEquals(2, dashboard.activeTransferCount)
        assertEquals(DownloadTransferBytes(40, 120), dashboard.activeTransferBytes)
    }

    @Test fun incompleteTransferFiguresHideAggregateNotJobs() {
        val dashboard = DownloadsDashboard(listOf(
            job("known", DownloadPhase.ACTIVE, true, DownloadTransferBytes(12, 24)),
            job("unknown", DownloadPhase.ACTIVE, true),
            job("scan", DownloadPhase.ACTIVE),
        ))
        assertEquals(2, dashboard.activeTransferCount)
        assertEquals(3, dashboard.inPhase(DownloadPhase.ACTIVE).size)
        assertNull(dashboard.activeTransferBytes)
        assertNull(DownloadsDashboard(listOf(job("scan", DownloadPhase.ACTIVE))).activeTransferBytes)
        assertNull(DownloadsDashboard<String>(emptyList()).activeTransferBytes)
    }

    @Test fun invalidReportsStayUnknownAndCannotBecomeZeroOrClampedProgress() {
        assertNull(DownloadTransferBytes.knownOrNull(-1, 100))
        assertNull(DownloadTransferBytes.knownOrNull(0, 0))
        assertNull(DownloadTransferBytes.knownOrNull(101, 100))
        assertNull(DownloadTransferBytes.knownOrNull(20, null))
        assertNull(DownloadTransferBytes.knownOrNull(null, 100))
        assertEquals(DownloadTransferBytes(0, 100), DownloadTransferBytes.knownOrNull(0, 100))
        assertEquals(0.5f, DownloadTransferBytes(50, 100).fraction)
        assertFailsWith<IllegalArgumentException> { DownloadTransferBytes(6, 5) }
        assertFailsWith<IllegalArgumentException> { job("scan", DownloadPhase.ACTIVE, false, DownloadTransferBytes(5, 10)) }
    }

    @Test fun duplicatedIdsNeverDoubleCountOrCertifyAggregate() {
        val dashboard = DownloadsDashboard(listOf(
            job("same", DownloadPhase.ACTIVE, true, DownloadTransferBytes(4, 10)),
            job("same", DownloadPhase.PAUSED, true, DownloadTransferBytes(5, 10)),
        ))
        assertEquals(listOf("same"), dashboard.rows.map { it.id })
        assertEquals(1, dashboard.activeTransferCount)
        assertNull(dashboard.activeTransferBytes)
    }

    @Test fun overflowDoesNotProduceNegativeOrFakeTotals() {
        val dashboard = DownloadsDashboard(listOf(
            job("huge", DownloadPhase.ACTIVE, true, DownloadTransferBytes(1, Long.MAX_VALUE)),
            job("extra", DownloadPhase.ACTIVE, true, DownloadTransferBytes(0, 1)),
        ))
        assertEquals(2, dashboard.activeTransferCount)
        assertNull(dashboard.activeTransferBytes)
    }

    @Test fun historyAndAttentionKeepHostOrderAndNeverShareIds() {
        val dashboard = DownloadsDashboard(listOf(
            job("finished-new", DownloadPhase.FINISHED),
            job("needs-pick", DownloadPhase.NEEDS_ATTENTION),
            job("finished-old", DownloadPhase.FINISHED),
            job("failed", DownloadPhase.NEEDS_ATTENTION),
        ))
        assertEquals(listOf("finished-new", "finished-old"), dashboard.finished.map { it.id })
        assertEquals(listOf("needs-pick", "failed"), dashboard.inPhase(DownloadPhase.NEEDS_ATTENTION).map { it.id })
    }

    @Test fun catalogSectionsUseExistingRowIdentityAndSeparateHistoryLink() {
        val dashboard = DownloadsDashboard(DownloadPhase.entries.map { job(it.name, it) })
        val history = ActionItem("history", "History")
        val groups = dashboard.groups("Downloads", { phase, count -> "$phase ($count)" }, { ActionItem(it, it) }, history)
        assertEquals(listOf("plugin_jobs_current", "plugin_jobs_waiting", "plugin_jobs_paused", "plugin_jobs_attention", "plugin_jobs_history_link"), groups.map { it.id })
        assertEquals(listOf("ACTIVE", "WAITING", "PAUSED", "NEEDS_ATTENTION", "history"), groups.flatMap { it.items }.map { it.id })
        assertEquals(listOf("Downloads"), groups.map { it.category }.distinct())
        assertEquals(listOf(history), DownloadsDashboard<String>(emptyList()).groups(null, { _, _ -> "" }, { ActionItem(it, it) }, history).single().items)
    }

    @Test fun downloadsHeaderDoesNotChangeOrdinaryPageHeaderOrInventProgress() {
        assertNull(PageHeader("Ordinary").downloads)
        val known = DownloadTransferBytes(10, 20)
        val header = PageHeader("Downloads", byline = "1 active", downloads = DownloadsHeader(known, "10 B of 20 B"))
        assertEquals(known, header.downloads?.transferBytes)
        assertEquals("10 B of 20 B", header.downloads?.transferLabel)
        assertNull(PageHeader("Downloads", downloads = DownloadsHeader(null)).downloads?.transferBytes)
        assertFailsWith<IllegalArgumentException> { DownloadsHeader(null, "10 B of 20 B") }
    }
}
