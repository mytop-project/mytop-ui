package dev.droidtop.ui.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import dev.droidtop.runtime.systemstatus.NetworkKind
import dev.droidtop.runtime.systemstatus.SystemStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn

/** Whether the device has no network at all, live, read off the main thread (the one status source, [SystemStatus]). */
@Composable
fun rememberOffline(): State<Boolean> {
    val context = LocalContext.current
    return produceState(false, context) {
        SystemStatus.flow(context)
            .flowOn(Dispatchers.IO)
            .collect { value = it.network == NetworkKind.NONE }
    }
}
