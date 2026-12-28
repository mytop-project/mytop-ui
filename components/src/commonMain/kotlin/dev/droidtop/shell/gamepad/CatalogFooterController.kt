package dev.droidtop.shell.gamepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding

/** The portable shell's current catalog declares its actual footer commands. A modal or inline editor can withdraw
 * them; a previous catalog can never dispatch after another takes ownership. */
class CatalogFooterController {
    private var owner: Any? = null
    private var send: ((GamepadAction) -> Boolean)? = null
    var bindings by mutableStateOf<List<HintBinding>>(emptyList())
        private set
    var blocked by mutableStateOf(false)
        private set

    internal fun publish(owner: Any, bindings: List<HintBinding>, blocked: Boolean, send: (GamepadAction) -> Boolean) {
        this.owner = owner
        this.bindings = bindings
        this.blocked = blocked
        this.send = send
    }

    internal fun release(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        bindings = emptyList()
        blocked = false
        send = null
    }

    fun dispatch(action: GamepadAction): Boolean {
        if (blocked || bindings.none { it.action == action && it.bound() }) return false
        return send?.invoke(action) == true
    }
}
