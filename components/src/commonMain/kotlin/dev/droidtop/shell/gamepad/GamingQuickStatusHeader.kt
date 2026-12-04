package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Quick Menu's device status header. Hosts supply their current device readings. */
@Composable
fun GamingQuickStatusHeader(
    clock: String,
    status: GamingStatus?,
    controller: String?,
    showNetwork: Boolean = true,
    vpnActive: Boolean = false,
) {
    val text = gamingQuickStatusText(status, controller, showNetwork, vpnActive)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Text(
            clock,
            color = MenuTokens.OnSurface,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                text.statusItems.forEach { item ->
                    Text(item, color = MenuTokens.Value, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                text.controller,
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

internal data class GamingQuickStatusText(val statusItems: List<String>, val controller: String)

/** The separate text items the System header can wrap without hiding another status. */
internal fun gamingQuickStatusText(
    status: GamingStatus?,
    controller: String?,
    showNetwork: Boolean,
    vpnActive: Boolean,
): GamingQuickStatusText {
    val battery = status?.let { snapshot ->
        snapshot.batteryPercent?.let { "$it%" + if (snapshot.charging) " charging" else "" }
    } ?: "Battery unknown"
    val network = if (showNetwork && status != null) when (status.network) {
        GamingNetwork.WIFI -> "Wi-Fi" + (status.wifiLevel?.let { " $it/4" } ?: "")
        GamingNetwork.ETHERNET -> "Ethernet"
        GamingNetwork.CELLULAR -> "Mobile data"
        GamingNetwork.NONE -> if (status.networkValidationKnown) "Offline" else "No default network route"
    } else null
    return GamingQuickStatusText(
        statusItems = listOfNotNull(battery, network, "VPN".takeIf { vpnActive }),
        controller = controller ?: "No controller connected",
    )
}
