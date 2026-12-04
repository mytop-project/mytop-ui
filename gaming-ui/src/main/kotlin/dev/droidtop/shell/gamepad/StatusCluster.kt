package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
internal fun FloatingStatusCluster(onClick: () -> Unit, onActivity: () -> Unit, modifier: Modifier = Modifier) {
    FloatingGamingStatus(
        activity = { ActivitySpot(onOpen = onActivity) },
        readout = { StatusCluster(showBatteryPercent = true, onClick = onClick) },
        modifier = modifier,
    )
}

@Composable
internal fun StatusPill(
    onClick: () -> Unit,
    onActivity: () -> Unit,
    modifier: Modifier = Modifier,
    plate: Color = MenuTokens.FloatingPlate,
) {
    GamingStatusPill(
        activity = { ActivitySpot(onOpen = onActivity) },
        readout = { StatusCluster(showBatteryPercent = true, onClick = onClick) },
        modifier = modifier,
        plate = plate,
    )
}
