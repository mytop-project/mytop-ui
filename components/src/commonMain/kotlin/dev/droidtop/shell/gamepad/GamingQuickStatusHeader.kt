package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextOverflow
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
    val battery = status?.let { snapshot ->
        snapshot.batteryPercent?.let { "$it%" + if (snapshot.charging) " charging" else "" }
    } ?: "Battery unknown"
    val network = if (showNetwork && status != null) when (status.network) {
        GamingNetwork.WIFI -> "Wi-Fi" + (status.wifiLevel?.let { " $it/4" } ?: "")
        GamingNetwork.ETHERNET -> "Ethernet"
        GamingNetwork.CELLULAR -> "Mobile data"
        GamingNetwork.NONE -> if (status.networkValidationKnown) "Offline" else "No default network route"
    } else null
    val statusLine = listOfNotNull(battery, network, "VPN".takeIf { vpnActive }).joinToString("   ")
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
            Text(
                statusLine,
                color = MenuTokens.Value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                controller ?: "No controller connected",
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
