package dev.droidtop.shell.gamepad

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun DevicesScreen(state: DevicesState, host: DevicesHost, modifier: Modifier = Modifier) {
    val session = (state as? DevicesState.Pairing)?.sessionId
    if (session != null) {
        DisposableEffect(host, session) {
            onDispose { host.disposeSession(session) }
        }
    }
    val title = when (state) {
        is DevicesState.Network, is DevicesState.Pairing, is DevicesState.Ended,
        is DevicesState.Success -> "Pair a device"
        else -> "Devices"
    }
    val step = (state as? DevicesState.Pairing)?.step
    key(state::class, session, step?.let { it::class }, (state as? DevicesState.Details)?.forget?.let { it::class }) {
        Column(
            modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val type = MaterialTheme.typography
            Text(title, style = type.headlineMedium, color = MenuTokens.OnSurface)
            for (row in state.rows()) {
                when (row) {
                    is DeviceRow.Note -> Text(row.text, style = type.bodyLarge, color = MenuTokens.OnSurface)
                    is DeviceRow.Qr -> Image(row.image, "Pairing invitation", Modifier.size(224.dp))
                    is DeviceRow.Action -> Text(
                        row.label,
                        Modifier.fillMaxWidth().background(MenuTokens.Card, MenuTokens.RowShape)
                            .clickable(role = Role.Button) { host.dispatch(state, row.event) }
                            .padding(16.dp),
                        style = type.titleMedium, color = MenuTokens.Value,
                    )
                    is DeviceRow.Field -> {
                        Text(row.label, color = MenuTokens.OnSurfaceMuted)
                        BasicTextField(
                            value = row.value,
                            onValueChange = { host.dispatch(state, row.change(it)) },
                            modifier = Modifier.fillMaxWidth().background(MenuTokens.Card, MenuTokens.RowShape)
                                .semantics { contentDescription = row.label }.padding(16.dp),
                            singleLine = true,
                            textStyle = type.bodyLarge.copy(color = MenuTokens.OnSurface),
                            cursorBrush = SolidColor(MenuTokens.Accent),
                        )
                    }
                }
            }
        }
    }
}
