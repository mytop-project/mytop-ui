package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class UpdateDashboardTest {
    private class Payload(val label: String)

    private fun entry(id: String, phase: UpdatePhase, batch: Boolean = false) = UpdateDashboardEntry(id, phase, id, batch)

    private fun report(id: String, phase: UpdatePhase, payload: Payload, batch: Boolean = false) =
        UpdateDashboardEntry(id, phase, payload, batch)

    private fun <E> permutations(items: List<E>): List<List<E>> =
        if (items.size <= 1) listOf(items) else items.flatMap { head -> permutations(items - head).map { listOf(head) + it } }

    @Test fun everyOfferAppearsOnceInTheRightSectionAndOnlyReadyOffersBatch() {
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

    @Test fun reversedConflictingReportsSelectTheRunningRowWithItsOwnPayload() {
        val stale = Payload("stale offer")
        val running = Payload("running job")
        val offerFirst = UpdateDashboard(listOf(
            report("game", UpdatePhase.AVAILABLE, stale, true),
            report("game", UpdatePhase.IN_PROGRESS, running),
        ))
        val jobFirst = UpdateDashboard(listOf(
            report("game", UpdatePhase.IN_PROGRESS, running),
            report("game", UpdatePhase.AVAILABLE, stale, true),
        ))
        listOf(offerFirst, jobFirst).forEach { dashboard ->
            val row = dashboard.rows.single()
            assertEquals(UpdatePhase.IN_PROGRESS, row.phase)
            assertSame(running, row.value)
            assertEquals(false, row.batchReady)
            assertTrue(dashboard.inPhase(UpdatePhase.AVAILABLE).isEmpty())
            assertTrue(dashboard.batch.isEmpty())
        }
    }

    @Test fun conflictingPhasesResolveByPriorityInEitherOrder() {
        val ranking = listOf(UpdatePhase.IN_PROGRESS, UpdatePhase.NEEDS_ATTENTION, UpdatePhase.CURRENT, UpdatePhase.AVAILABLE)
        for (i in ranking.indices) {
            for (j in i + 1 until ranking.size) {
                val winner = Payload(ranking[i].name)
                val loser = Payload(ranking[j].name)
                val orders = listOf(
                    listOf(winner to ranking[i], loser to ranking[j]),
                    listOf(loser to ranking[j], winner to ranking[i]),
                )
                orders.forEach { order ->
                    val dashboard = UpdateDashboard(order.map { (payload, phase) ->
                        report("item", phase, payload, phase == UpdatePhase.AVAILABLE)
                    })
                    val row = dashboard.rows.single()
                    assertEquals(ranking[i], row.phase)
                    assertSame(winner, row.value)
                    assertEquals(ranking[i] == UpdatePhase.AVAILABLE, row.batchReady)
                }
            }
        }
        permutations(ranking).forEach { order ->
            val payloads = order.associateWith { Payload(it.name) }
            val dashboard = UpdateDashboard(order.map { report("item", it, payloads.getValue(it), it == UpdatePhase.AVAILABLE) })
            assertEquals(UpdatePhase.IN_PROGRESS, dashboard.rows.single().phase)
            assertSame(payloads.getValue(UpdatePhase.IN_PROGRESS), dashboard.rows.single().value)
            assertTrue(dashboard.batch.isEmpty())
        }
    }

    @Test fun equalPriorityReportsKeepHostOrder() {
        listOf(UpdatePhase.IN_PROGRESS, UpdatePhase.NEEDS_ATTENTION, UpdatePhase.CURRENT).forEach { phase ->
            val first = Payload("first")
            val second = Payload("second")
            val dashboard = UpdateDashboard(listOf(report("item", phase, first), report("item", phase, second)))
            assertSame(first, dashboard.rows.single().value)
            val swapped = UpdateDashboard(listOf(report("item", phase, second), report("item", phase, first)))
            assertSame(second, swapped.rows.single().value)
        }
    }

    @Test fun conflictingBatchReadinessSelectsTheFirstNonReadyOfferInAnyOrder() {
        val ready = Payload("ready")
        val heldA = Payload("held first")
        val heldB = Payload("held second")
        val orders = listOf(
            listOf(ready, heldA, heldB),
            listOf(heldA, ready, heldB),
            listOf(heldA, heldB, ready),
            listOf(ready, heldB, heldA),
            listOf(heldB, ready),
            listOf(ready, heldA),
        )
        orders.forEach { order ->
            val dashboard = UpdateDashboard(order.map { report("game", UpdatePhase.AVAILABLE, it, it === ready) })
            val row = dashboard.rows.single()
            assertSame(order.first { it !== ready }, row.value)
            assertEquals(UpdatePhase.AVAILABLE, row.phase)
            assertEquals(false, row.batchReady)
            assertTrue(dashboard.batch.isEmpty())
        }
    }

    @Test fun exactDuplicateReadyOffersStillBatchOnce() {
        val first = Payload("first ready")
        val second = Payload("second ready")
        val dashboard = UpdateDashboard(listOf(
            report("game", UpdatePhase.AVAILABLE, first, true),
            report("game", UpdatePhase.AVAILABLE, first, true),
            report("game", UpdatePhase.AVAILABLE, second, true),
        ))
        assertEquals(1, dashboard.rows.size)
        assertEquals(1, dashboard.batch.size)
        assertSame(first, dashboard.batch.single().value)
    }

    @Test fun conflictsDoNotMoveOrRegroupUnaffectedIds() {
        val staleOffer = Payload("x stale offer")
        val running = Payload("x running")
        val a = Payload("a")
        val b = Payload("b")
        val c = Payload("c")
        val d = Payload("d")
        val offerFirst = listOf(
            report("a", UpdatePhase.AVAILABLE, a, true),
            report("x", UpdatePhase.AVAILABLE, staleOffer, true),
            report("b", UpdatePhase.AVAILABLE, b, true),
            report("x", UpdatePhase.IN_PROGRESS, running),
            report("c", UpdatePhase.NEEDS_ATTENTION, c),
            report("d", UpdatePhase.CURRENT, d),
        )
        val jobFirst = listOf(
            report("a", UpdatePhase.AVAILABLE, a, true),
            report("x", UpdatePhase.IN_PROGRESS, running),
            report("b", UpdatePhase.AVAILABLE, b, true),
            report("x", UpdatePhase.AVAILABLE, staleOffer, true),
            report("c", UpdatePhase.NEEDS_ATTENTION, c),
            report("d", UpdatePhase.CURRENT, d),
        )
        listOf(offerFirst, jobFirst).forEach { reports ->
            val dashboard = UpdateDashboard(reports)
            assertEquals(listOf("a", "x", "b", "c", "d"), dashboard.rows.map { it.id })
            assertEquals(listOf("a", "b"), dashboard.inPhase(UpdatePhase.AVAILABLE).map { it.id })
            assertEquals(listOf("x"), dashboard.inPhase(UpdatePhase.IN_PROGRESS).map { it.id })
            assertEquals(listOf("c"), dashboard.inPhase(UpdatePhase.NEEDS_ATTENTION).map { it.id })
            assertEquals(listOf("d"), dashboard.inPhase(UpdatePhase.CURRENT).map { it.id })
            assertEquals(listOf("a", "b"), dashboard.batch.map { it.id })
            assertSame(running, dashboard.inPhase(UpdatePhase.IN_PROGRESS).single().value)

            val groups = dashboard.groups("Updates", { phase, count -> "$phase $count" }, { ActionItem(it.label, it.label) })
            assertEquals(listOf("updates_available", "updates_in_progress", "updates_needs_attention", "updates_current"), groups.map { it.id })
            assertEquals(listOf("a", "b"), groups[0].items.map { it.id })
            assertEquals(listOf("x running"), groups[1].items.map { it.id })
        }
    }

    @Test fun uniqueReportsPassThroughUnchangedInHostOrder() {
        val reports = listOf(
            report("one", UpdatePhase.CURRENT, Payload("one")),
            report("two", UpdatePhase.AVAILABLE, Payload("two"), true),
            report("three", UpdatePhase.AVAILABLE, Payload("three")),
            report("four", UpdatePhase.IN_PROGRESS, Payload("four")),
            report("five", UpdatePhase.NEEDS_ATTENTION, Payload("five")),
        )
        val dashboard = UpdateDashboard(reports)
        assertEquals(reports, dashboard.rows)
        assertEquals(listOf("two"), dashboard.batch.map { it.id })
        assertEquals(listOf("two", "three"), dashboard.inPhase(UpdatePhase.AVAILABLE).map { it.id })
    }
}
