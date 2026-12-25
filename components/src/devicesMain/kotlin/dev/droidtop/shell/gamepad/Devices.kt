package dev.droidtop.shell.gamepad

import androidx.compose.ui.graphics.ImageBitmap

enum class DeviceKind { Computer, Handheld }

data class DevicePeer(val id: String, val name: String, val kind: DeviceKind)

sealed interface DevicesState {
    data object Loading : DevicesState
    data object Disconnected : DevicesState
    data class ReadFailed(val message: String) : DevicesState
    data class Paired(val peers: List<DevicePeer>) : DevicesState
    data class Details(
        val peer: DevicePeer,
        val fingerprint: String,
        val forget: ForgetState = ForgetState.Idle,
    ) : DevicesState
    data class Network(val explanation: String) : DevicesState
    data class Pairing(val sessionId: String, val step: PairStep) : DevicesState
    data class Ended(val reason: PairEnd, val message: String = "") : DevicesState
    data class Success(val peer: DevicePeer) : DevicesState
}

sealed interface ForgetState {
    data object Idle : ForgetState
    data object Confirm : ForgetState
    data object Busy : ForgetState
    data class Failed(val message: String) : ForgetState
}

enum class PairEnd { Expired, Cancelled, Rejected, Mismatch, Failed }

sealed interface PairStep {
    class Choose(
        val nearby: List<DevicePeer>,
        val address: String = "",
        val code: String = "",
        val canScan: Boolean = false,
    ) : PairStep
    // Only a live invitation carries secrets. Replace it with Ended on expiry.
    class Invite(val address: String, val code: String, val qr: ImageBitmap? = null) : PairStep
    class Compare(val peer: DevicePeer, val code: String) : PairStep
    data class Progress(val message: String) : PairStep
}

sealed interface DevicesAction {
    data object Refresh : DevicesAction
    data object Back : DevicesAction
    data class Open(val id: String) : DevicesAction
    data object AskForget : DevicesAction
    data class Forget(val id: String) : DevicesAction
    data object Pair : DevicesAction
    data object Acknowledge : DevicesAction
    data object Invite : DevicesAction
    data object Scan : DevicesAction
    data class Select(val id: String) : DevicesAction
    class AddressChanged(val value: String) : DevicesAction
    class CodeChanged(val value: String) : DevicesAction
    data object Join : DevicesAction
    data object Accept : DevicesAction
    data object Reject : DevicesAction
    data object Cancel : DevicesAction
    data object Retry : DevicesAction
}

interface DevicesHost {
    fun dispatch(source: DevicesState, action: DevicesAction)
    fun disposeSession(sessionId: String)
}

internal sealed interface DeviceRow {
    data class Note(val text: String) : DeviceRow
    data class Action(val label: String, val event: DevicesAction) : DeviceRow
    class Qr(val image: ImageBitmap) : DeviceRow
    class Field(val label: String, val value: String, val change: (String) -> DevicesAction) : DeviceRow
}

private val DevicePeer.label get() = "$name · $kind"

internal fun DevicesState.rows(): List<DeviceRow> = buildList {
    fun note(text: String) { add(DeviceRow.Note(text)) }
    fun action(label: String, event: DevicesAction) { add(DeviceRow.Action(label, event)) }
    when (val state = this@rows) {
        DevicesState.Loading -> note("Loading devices…")
        DevicesState.Disconnected -> {
            note("Disconnected")
            action("Retry", DevicesAction.Refresh)
        }
        is DevicesState.ReadFailed -> {
            note(state.message)
            action("Retry", DevicesAction.Refresh)
        }
        is DevicesState.Paired -> {
            if (state.peers.isEmpty()) note("No paired devices")
            for (peer in state.peers) action(peer.label, DevicesAction.Open(peer.id))
            action("Pair a device", DevicesAction.Pair)
            action("Refresh", DevicesAction.Refresh)
        }
        is DevicesState.Details -> {
            note(state.peer.label)
            note("Security fingerprint")
            note(state.fingerprint)
            when (val forget = state.forget) {
                ForgetState.Confirm -> {
                    note("Forget ${state.peer.name}? Windowcast will forget this device too.")
                    action("Cancel", DevicesAction.Back)
                    action("Forget", DevicesAction.Forget(state.peer.id))
                    return@buildList
                }
                ForgetState.Busy -> {
                    note("Forgetting device…")
                    return@buildList
                }
                else -> {
                    if (forget is ForgetState.Failed) note(forget.message)
                    action("Forget", DevicesAction.AskForget)
                }
            }
        }
        is DevicesState.Network -> {
            note(state.explanation)
            action("I understand", DevicesAction.Acknowledge)
        }
        is DevicesState.Pairing -> {
            when (val step = state.step) {
                is PairStep.Choose -> {
                    action("Invite", DevicesAction.Invite)
                    if (step.canScan) action("Scan QR code", DevicesAction.Scan)
                    note("Nearby devices")
                    for (peer in step.nearby) action(peer.label, DevicesAction.Select(peer.id))
                    note("Join by address and temporary code")
                    add(DeviceRow.Field("Address", step.address, DevicesAction::AddressChanged))
                    add(DeviceRow.Field("Temporary code", step.code, DevicesAction::CodeChanged))
                    if (step.address.isNotBlank() && step.code.isNotBlank()) action("Join", DevicesAction.Join)
                }
                is PairStep.Invite -> {
                    step.qr?.let { add(DeviceRow.Qr(it)) }
                    note("Address: ${step.address}")
                    note("Temporary code: ${step.code}")
                }
                is PairStep.Compare -> {
                    note(step.peer.label)
                    note("Compare this code on both screens. Confirm on both devices only if the codes match.")
                    note(step.code)
                    // The first focused action on a security confirmation is the safe refusal.
                    action("Codes don’t match", DevicesAction.Reject)
                    action("Codes match", DevicesAction.Accept)
                }
                is PairStep.Progress -> note(step.message)
            }
            action("Cancel", DevicesAction.Cancel)
            return@buildList
        }
        is DevicesState.Ended -> {
            note("Pairing: ${state.reason}")
            if (state.message.isNotBlank()) note(state.message)
            action("Retry", DevicesAction.Retry)
        }
        is DevicesState.Success -> {
            note("Paired with ${state.peer.label}")
            action("Done", DevicesAction.Refresh)
            return@buildList
        }
    }
    action("Back", DevicesAction.Back)
}
