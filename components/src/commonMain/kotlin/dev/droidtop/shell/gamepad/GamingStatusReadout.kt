package dev.droidtop.shell.gamepad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp

enum class GamingNetwork { WIFI, ETHERNET, CELLULAR, NONE }

data class GamingStatus(
    val network: GamingNetwork,
    val validated: Boolean,
    val wifiLevel: Int?,
    val batteryPercent: Int?,
    val charging: Boolean,
    val networkValidationKnown: Boolean = true,
    /** How warm the machine runs; null where the host cannot read it. The readout marks it from [GamingThermalLevel.WARM]. */
    val thermal: GamingThermal? = null,
)

/** How warm the machine is, as a level a person acts on; the host maps its own readings (trip points, Android's status). */
enum class GamingThermalLevel { NORMAL, WARM, HOT, CRITICAL }

/** The machine's warmth: its [level] and, where known, the hottest sensor in degrees Celsius. */
data class GamingThermal(val level: GamingThermalLevel, val celsius: Int? = null)

/** Draws the same device status from whichever host supplies it. */
@Composable
fun GamingStatusReadout(
    clock: String,
    status: GamingStatus?,
    showBatteryPercent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ink: Color = MenuTokens.OnSurfaceMuted,
    showNetworkStatus: Boolean = true,
) {
    val window = LocalShellWindow.current
    val snapshot = status
    val battery = snapshot?.batteryPercent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .then(if (window.touchFirst) Modifier.heightIn(min = window.pressTarget) else Modifier)
            .padRow(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = statusDescription(clock, snapshot, showNetworkStatus)
                onClick {
                    onClick()
                    true
                }
            },
    ) {
        if (clock.isNotEmpty()) {
            Text(clock, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
        if (snapshot != null) {
            if (showNetworkStatus) GamingNetworkGlyph(snapshot, normal = ink)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                snapshot.thermal?.takeIf { it.level >= GamingThermalLevel.WARM }?.let { GamingThermalGlyph(it, normal = ink) }
                BatteryGlyph(battery, snapshot.charging, normal = ink)
                if (showBatteryPercent && battery != null) {
                    // One line whatever width it is given: "100%" wrapped a character per line in a crowded Desktop bar
                    // (mytop-project/tracker#691).
                    Text("$battery%", color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** What a screen reader says for the whole cluster; also the one place these facts become words. */
private fun statusDescription(clock: String, status: GamingStatus?, showNetworkStatus: Boolean): String {
    val parts = ArrayList<String>(4)
    if (clock.isNotEmpty()) parts += clock
    if (status != null) {
        if (showNetworkStatus) parts += when (status.network) {
            GamingNetwork.WIFI -> if (status.validated || !status.networkValidationKnown) "Wi-Fi connected" else "Wi-Fi without internet"
            GamingNetwork.ETHERNET -> "Wired network connected"
            GamingNetwork.CELLULAR -> "Mobile data connected"
            GamingNetwork.NONE -> if (status.networkValidationKnown) "No network" else "No default network route"
        }
        status.thermal?.let { thermal ->
            val degrees = thermal.celsius?.let { ", $it degrees" }.orEmpty()
            when (thermal.level) {
                GamingThermalLevel.NORMAL -> Unit
                GamingThermalLevel.WARM -> parts += "Running warm$degrees"
                GamingThermalLevel.HOT -> parts += "Running hot$degrees"
                GamingThermalLevel.CRITICAL -> parts += "Overheating$degrees"
            }
        }
        status.batteryPercent?.let { parts += "Battery $it percent" + if (status.charging) ", charging" else "" }
    }
    return parts.joinToString(", ")
}

/**
 * The connection as a drawn glyph: Wi-Fi arcs by signal, bars for wired and mobile, crossed when there is none, in the
 * danger ink without internet. [normal] is its quiet ink and [height] its size (14dp in the header); a theme's status
 * element without icons of its own draws this too, in its colour and at its height (mytop-project/tracker#659).
 */
@Composable
fun GamingNetworkGlyph(status: GamingStatus, normal: Color = MenuTokens.OnSurfaceMuted, height: Dp = 14.dp) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stroke = remember(density) { Stroke(width = with(density) { 1.6.dp.toPx() }, cap = StrokeCap.Round) }
    val attention = MenuTokens.NoticeDanger
    val kind = status.network
    val level = status.wifiLevel
    val lit = when {
        kind == GamingNetwork.NONE -> 0
        level == null -> 3
        else -> ((level * 3 + 3) / 4).coerceIn(1, 3)
    }
    val tint = if (kind == GamingNetwork.NONE || (status.networkValidationKnown && !status.validated)) attention else normal
    Canvas(Modifier.size(width = height * 18f / 14f, height = height)) {
        val dim = normal.copy(alpha = 0.3f)
        if (kind == GamingNetwork.WIFI || kind == GamingNetwork.NONE) {
            // Three arcs over a dot, centred on the bottom middle.
            val cx = size.width / 2f
            val cy = size.height - 1.5.dp.toPx()
            for (i in 1..3) {
                val r = i * (size.height - 2.dp.toPx()) / 3f
                drawArc(
                    color = if (i <= lit) tint else dim,
                    startAngle = -135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(2 * r, 2 * r),
                    style = stroke,
                )
            }
            drawCircle(if (lit > 0) tint else dim, radius = 1.4.dp.toPx(), center = Offset(cx, cy))
            if (kind == GamingNetwork.NONE) {
                drawLine(
                    attention,
                    Offset(2.dp.toPx(), 1.dp.toPx()),
                    Offset(size.width - 2.dp.toPx(), size.height - 1.dp.toPx()),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round,
                )
            }
        } else {
            // Wired and mobile: four rising bars, all lit while connected.
            val barW = 2.5.dp.toPx()
            val gap = (size.width - 4 * barW) / 3f
            for (i in 0 until 4) {
                val h = size.height * (i + 1) / 4f
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(1.dp.toPx()),
                )
            }
        }
    }
}

/** The battery as a drawn glyph, filled to [percent]; green while charging, the danger ink when low. See [GamingNetworkGlyph]. */
@Composable
fun BatteryGlyph(percent: Int?, charging: Boolean, normal: Color = MenuTokens.OnSurfaceMuted, height: Dp = 12.dp) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stroke = remember(density) { Stroke(width = with(density) { 1.4.dp.toPx() }) }
    val tint = when {
        charging -> MenuTokens.Affirmative
        percent != null && percent <= LOW_BATTERY_PERCENT -> MenuTokens.NoticeDanger
        else -> normal
    }
    Canvas(Modifier.size(width = height * 2f, height = height)) {
        val nubW = 2.dp.toPx()
        val bodyW = size.width - nubW
        val half = stroke.width / 2f
        drawRoundRect(
            color = tint,
            topLeft = Offset(half, half),
            size = Size(bodyW - stroke.width, size.height - stroke.width),
            cornerRadius = CornerRadius(2.5.dp.toPx()),
            style = stroke,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(bodyW, size.height * 0.3f),
            size = Size(nubW, size.height * 0.4f),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
        if (percent != null) {
            val inset = stroke.width + 1.dp.toPx()
            val room = bodyW - 2 * inset
            drawRoundRect(
                color = tint,
                topLeft = Offset(inset, inset),
                size = Size((room * percent.coerceIn(0, 100) / 100f).coerceAtLeast(1.dp.toPx()), size.height - 2 * inset),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}

private const val LOW_BATTERY_PERCENT = 15

/**
 * A thermometer for the machine's warmth: filled a third when warm, two thirds when hot, full when critical, in the
 * danger ink from hot. [normal] is its quiet ink and [height] its size, as [GamingNetworkGlyph].
 */
@Composable
fun GamingThermalGlyph(thermal: GamingThermal, normal: Color = MenuTokens.OnSurfaceMuted, height: Dp = 14.dp) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stroke = remember(density) { Stroke(width = with(density) { 1.4.dp.toPx() }) }
    val tint = if (thermal.level >= GamingThermalLevel.HOT) MenuTokens.NoticeDanger else normal
    val fill = when (thermal.level) {
        GamingThermalLevel.NORMAL -> 0f
        GamingThermalLevel.WARM -> 1f / 3f
        GamingThermalLevel.HOT -> 2f / 3f
        GamingThermalLevel.CRITICAL -> 1f
    }
    Canvas(Modifier.size(width = height * 8f / 14f, height = height)) {
        val bulb = size.width / 2f
        val cx = size.width / 2f
        val stem = size.width * 0.45f
        val stemTop = stroke.width
        val stemBottom = size.height - bulb * 1.6f
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - stem / 2f, stemTop),
            size = Size(stem, stemBottom - stemTop),
            cornerRadius = CornerRadius(stem / 2f),
            style = stroke,
        )
        val level = stemBottom - (stemBottom - stemTop) * fill
        if (fill > 0f) drawRect(tint, topLeft = Offset(cx - stem / 4f, level), size = Size(stem / 2f, stemBottom - level))
        drawCircle(tint, radius = bulb * 0.8f, center = Offset(cx, size.height - bulb))
    }
}
