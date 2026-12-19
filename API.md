## Devices

Available on Android, linuxX64 and mingwX64. Desktop hosts use Compose Native.
Devices is excluded from the standalone JVM target.

In `components`, package `dev.droidtop.shell.gamepad`, call
`@Composable fun DevicesScreen(state: DevicesState, host: DevicesHost, modifier: Modifier = Modifier)`.
Supply a stable host and observable immutable snapshots. The host implements
`dispatch(source: DevicesState, action: DevicesAction)` and `disposeSession(sessionId: String)`,
both returning Unit. Reject stale actions and serialize submissions. DevicePeer(id: String,
name: String, kind: DeviceKind) uses an opaque ID and either Computer or Handheld.
Both host kinds accept both peer kinds.

| DevicesState | DevicesAction and host response |
| --- | --- |
| Loading, Disconnected, ReadFailed(message) | Back exits. Refresh retries a disconnected or failed read. |
| Paired(peers: List<DevicePeer>) | Empty means a successful empty read. Open(id) loads Details. Refresh rereads. Pair starts the network check. Back exits. |
| Details(peer, fingerprint: String, forget: ForgetState = Idle) | AskForget shows Confirm. Back dismisses confirmation or returns to the list. Only Forget(id) authorizes one removal from the shared Windowcast store. Publish Busy immediately, refresh on success, retain Details with Failed(message) on error. |
| Network(explanation) | Show the app's explanation before the first listener. Acknowledge records consent and runs the check. Back exits. Block on failure with Ended(Failed, message). |
| Pairing(sessionId: String, step: PairStep) | Keep the ID stable across steps. Cancel ends the attempt, including system back. |
| Ended(reason: PairEnd, message: String = "") | Expired, Cancelled, Rejected, Mismatch or Failed. Retry starts a fresh check and attempt. Back returns to Devices. |
| Success(peer) | Only after backend success. Refresh the paired list and handle Done (Refresh) by showing it. |

The host owns discovery, transport, trust and deadlines. Use one active offer
(withPairingSession on Pythia). On cancellation, expiry, failure, rejection,
disconnect or exit, stop work immediately, clear codes and QR data and replace
Pairing. The screen calls disposeSession with the old ID on leaving Pairing,
changing session or host, or leaving composition. Make cleanup idempotent and
scoped to that ID. Keep secrets out of messages, logs and saved state.

* PairStep.Choose(nearby: List<DevicePeer>, address: String = "", code: String = "", canScan: Boolean = false)
  emits Invite, optional Scan, Select(id), AddressChanged(value), CodeChanged(value)
  and Join when both fields have content. Echo edits synchronously, preserve leading
  zeroes and validate on Join. Scan and discovery never accept trust.
* Invite(address: String, code: String, qr: ImageBitmap? = null) displays the host-rendered
  invitation only while valid. Omit the bitmap for manual use.
* Compare(peer: DevicePeer, code: String) displays the same comparison value on both
  screens. Accept records local consent only. Reject ends the session. Wait for both
  approvals in Progress(message: String). All IDs, messages and edit values are strings.

Desktop example with a computer inviting another computer, after acknowledgement
and a successful check (values come from the active host session):

```kotlin
DevicesScreen(DevicesState.Pairing(id, PairStep.Invite(address, temporaryCode, bitmap)), desktopHost)
// On a pending peer, replace the previous snapshot
val other = DevicePeer(peerId, peerName, DeviceKind.Computer)
DevicesScreen(DevicesState.Pairing(id, PairStep.Compare(other, comparisonCode)), desktopHost)
```

Handheld example joining without a camera, then showing the computer's identity
after successful pairing and Open:

```kotlin
val choose = PairStep.Choose(nearby, typedAddress, typedCode)
DevicesScreen(DevicesState.Pairing(id, choose), handheldHost)
// After Join, use Compare as above. Later, on Open
DevicesScreen(DevicesState.Details(computer, fingerprint), handheldHost)
```

Each example shows successive render calls at the same screen location. Render only
the current snapshot.
