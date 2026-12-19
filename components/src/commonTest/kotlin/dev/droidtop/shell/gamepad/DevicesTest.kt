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
            assertEquals(listOf<DevicesAction>(DevicesAction.Accept, DevicesAction.Reject, DevicesAction.Cancel), compare.events())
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
}
