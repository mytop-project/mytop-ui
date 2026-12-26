package dev.droidtop.shell.gamepad

import kotlin.test.*

class DevicesTest {
    private val pc = DevicePeer("pc", "Desk", DeviceKind.Computer)
    private val handheld = DevicePeer("hh", "Pocket", DeviceKind.Handheld)
    private fun DevicesState.events() = rows().filterIsInstance<DeviceRow.Action>().map { it.event }
    private fun DevicesState.notes() = rows().filterIsInstance<DeviceRow.Note>().map { it.text }
    private fun pairing(step: PairStep) = DevicesState.Pairing("session", step)

    @Test fun eitherKindCanJoinAndCompare() {
        for (peer in listOf(pc, handheld)) {
            val choose = pairing(PairStep.Choose(listOf(peer), "host", "0012"))
            assertTrue(DevicesAction.Select(peer.id) in choose.events())
            assertTrue(DevicesAction.Join in choose.events())
            assertFalse(DevicesAction.Scan in choose.events())
            assertFalse(DevicesAction.Accept in choose.events())
            val compare = pairing(PairStep.Compare(peer, "0312"))
            assertTrue("${peer.name} · ${peer.kind}" in compare.notes())
            assertTrue("0312" in compare.notes())
            // The first focused action must be refusal, not acceptance.
            assertEquals(listOf<DevicesAction>(DevicesAction.Reject, DevicesAction.Accept, DevicesAction.Cancel), compare.events())
        }
    }

    @Test fun invitationEndsWithoutSecrets() {
        val live = pairing(PairStep.Invite("host", "0012"))
        assertTrue(live.notes().any { "0012" in it })
        assertEquals(listOf<DevicesAction>(DevicesAction.Cancel), live.events())
        for (reason in PairEnd.entries) {
            val ended = DevicesState.Ended(reason)
            assertTrue(ended.notes().none { "0012" in it })
            assertTrue(ended.rows().none { it is DeviceRow.Qr })
            assertTrue(DevicesAction.Retry in ended.events())
        }
    }

    @Test fun forgetRequiresConfirmationEvenAfterFailure() {
        val details = DevicesState.Details(pc, "AA:BB")
        val confirm = details.copy(forget = ForgetState.Confirm)
        assertTrue(confirm.notes().any { "Desk" in it && "Windowcast" in it })
        assertEquals(1, confirm.events().count { it == DevicesAction.Forget(pc.id) })
        assertTrue(details.copy(forget = ForgetState.Busy).events().isEmpty())
        val failed = details.copy(forget = ForgetState.Failed("Offline"))
        assertTrue(failed.notes().containsAll(listOf("Desk · Computer", "AA:BB", "Offline")))
        assertTrue(DevicesAction.AskForget in failed.events())
        assertFalse(DevicesAction.Forget(pc.id) in failed.events())
    }

    @Test fun networkAndReadStatesDoNotOfferPairing() {
        val empty = DevicesState.Paired(emptyList())
        assertEquals(1, empty.events().count { it == DevicesAction.Pair })
        for (state in listOf(DevicesState.Loading, DevicesState.Disconnected, DevicesState.ReadFailed("Unavailable"))) {
            assertFalse(DevicesAction.Pair in state.events())
            assertNotEquals(empty.notes(), state.notes())
        }
        val network = DevicesState.Network("Local network access")
        assertEquals(listOf<DevicesAction>(DevicesAction.Acknowledge, DevicesAction.Back), network.events())
        val failed = DevicesState.Ended(PairEnd.Failed, "Check failed")
        assertFalse(DevicesAction.Invite in failed.events())
    }

    @Test fun manualJoinPreservesLeadingZeroesAndNeedsBothFields() {
        val blank = pairing(PairStep.Choose(emptyList()))
        val fields = blank.rows().filterIsInstance<DeviceRow.Field>()
        assertEquals("desk.local", assertIs<DevicesAction.AddressChanged>(fields.first().change("desk.local")).value)
        assertEquals("0012", assertIs<DevicesAction.CodeChanged>(fields.last().change("0012")).value)
        assertFalse(DevicesAction.Join in blank.events())
        assertFalse(DevicesAction.Join in pairing(PairStep.Choose(emptyList(), "desk.local")).events())
        val camera = pairing(PairStep.Choose(emptyList(), canScan = true))
        assertTrue(DevicesAction.Scan in camera.events())
        assertFalse(DevicesAction.Accept in camera.events())
    }

    @Test fun sameNamePeersKeepDistinctIdsAndKinds() {
        val peers = DevicesState.Paired(listOf(pc, handheld.copy(name = pc.name)))
        val actions = peers.rows().filterIsInstance<DeviceRow.Action>()
        assertEquals(DeviceRow.Action("Desk · Computer", DevicesAction.Open("pc")), actions[0])
        assertEquals(DeviceRow.Action("Desk · Handheld", DevicesAction.Open("hh")), actions[1])
    }
}
