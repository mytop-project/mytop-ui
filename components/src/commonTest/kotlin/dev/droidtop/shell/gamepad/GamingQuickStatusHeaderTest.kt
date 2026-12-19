package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals

class GamingQuickStatusHeaderTest {
    @Test
    fun longDeviceStatusKeepsVpnSeparateAndControllerNameIntact() {
        val status = GamingStatus(
            network = GamingNetwork.NONE,
            validated = false,
            wifiLevel = null,
            batteryPercent = 100,
            charging = true,
            networkValidationKnown = false,
        )
        val controller = "Wireless Controller with a Long Product Name +2"

        val text = gamingQuickStatusText(status, controller, showNetwork = true, vpnActive = true)

        assertEquals(listOf("100% charging", "No default network route", "VPN"), text.statusItems)
        assertEquals(controller, text.controller)
        assertEquals(
            listOf("100% charging", "VPN"),
            gamingQuickStatusText(status, controller, showNetwork = false, vpnActive = true).statusItems,
        )
    }
}
