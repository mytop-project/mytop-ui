package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.runtime.systemstatus.NetworkKind
import dev.droidtop.runtime.systemstatus.SystemStatus
import dev.droidtop.runtime.systemstatus.SystemStatusSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Date

/*
 * The status readout every surface draws (Gaming's header, the companion, the Desktop tray and Standard's taskbar):
 * here in ui-shared so a module without shell-gamepad, Standard's taskbar, draws the same one (mytop-project/tracker#701).
 */

/**
 * The Gaming header's status readout: clock, connectivity and battery
 * (owner, 2026-09-29: nothing outside the Quick Menu showed them).
 *
 * Deliberately quiet so the top bar does not become an Android status bar:
 * no plate, no row of notification icons, one muted colour, drawn at the
 * tab labels' weight or lighter, and only the three facts a handheld player
 * looks for. The colour changes only when something needs attention (low
 * battery, charging, no connection). Everything is read off the main
 * thread (`SystemStatus.flow` on the IO dispatcher, the clock's format
 * lookup likewise) and is one shared source with the Quick Menu and the
 * companion (`SystemStatus`), never a receiver of the shell's own.
 *
 * Tapping it opens the Quick Menu, which has the controls behind these
 * readings. Not a focus target, like everything in the top bar. The
 * companion draws the same readout in place of Android's status bar
 * (mytop-project/tracker#524), its tap opening its own System tab. [ink] is its quiet colour: the shell's muted ink, or a
 * surface's own text colour where the shell's tokens are not its ground (Standard's taskbar, mytop-project/tracker#701).
 */
@Composable
fun StatusCluster(showBatteryPercent: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, ink: Color = MenuTokens.OnSurfaceMuted) {
    val context = LocalContext.current
    val status by produceState<SystemStatusSnapshot?>(null, context) {
        SystemStatus.flow(context).flowOn(Dispatchers.IO).collect { value = it }
    }
    val clock by produceState("", context) {
        while (true) {
            val now = System.currentTimeMillis()
            value = withContext(Dispatchers.IO) {
                android.text.format.DateFormat.getTimeFormat(context).format(Date(now))
            }
            // Wake on the next minute boundary, not on a fixed poll.
            delay(60_000L - (now % 60_000L) + 50L)
        }
    }
    GamingStatusReadout(clock, status?.gamingStatus(), showBatteryPercent, onClick, modifier, ink)
}

@Composable
fun NetworkGlyph(status: SystemStatusSnapshot, normal: Color = MenuTokens.OnSurfaceMuted, height: Dp = 14.dp) {
    GamingNetworkGlyph(status.gamingStatus(), normal, height)
}

private fun SystemStatusSnapshot.gamingStatus(): GamingStatus = GamingStatus(
    network = when (network) {
        NetworkKind.WIFI -> GamingNetwork.WIFI
        NetworkKind.ETHERNET -> GamingNetwork.ETHERNET
        NetworkKind.CELLULAR -> GamingNetwork.CELLULAR
        NetworkKind.NONE -> GamingNetwork.NONE
    },
    validated = validated,
    wifiLevel = wifiLevel,
    batteryPercent = batteryPercent,
    charging = charging,
)
