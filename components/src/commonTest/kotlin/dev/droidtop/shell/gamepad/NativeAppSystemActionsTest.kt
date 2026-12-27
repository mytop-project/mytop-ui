package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NativeAppSystemActionsTest {
    @Test fun onlyNativeExistingAndroidIdentityCanBecomeCandidate() {
        assertEquals("com.example.game", nativeAndroidPackageTarget(true, false, "com.example.game"))
        assertEquals("android", nativeAndroidPackageTarget(true, false, "android"))
        assertNull(nativeAndroidPackageTarget(false, false, "com.example.game"))
        assertNull(nativeAndroidPackageTarget(true, true, "com.example.game"))
        for (invalid in listOf("", "Some Game", "steam:123", "package:com.example", "/roms/game", "com.example/game", "com..example")) {
            assertNull(nativeAndroidPackageTarget(true, false, invalid))
        }
    }

    @Test fun noninstalledOrUnsupportedHostHasNoActions() {
        assertEquals(emptyList(), nativeAppSystemActions(false, true, true, false, false))
        assertEquals(emptyList(), nativeAppSystemActions(true, false, false, false, false))
    }

    @Test fun installedAppReceivesOnlyRealCapabilities() {
        val info = NativeAppSystemAction.APP_INFO
        val uninstall = NativeAppSystemAction.UNINSTALL
        assertEquals(listOf(info, uninstall), nativeAppSystemActions(true, true, true, false, false))
        assertEquals(listOf(info), nativeAppSystemActions(true, true, false, false, false))
        assertEquals(listOf(uninstall), nativeAppSystemActions(true, false, true, false, false))
        assertEquals(listOf(info), nativeAppSystemActions(true, true, true, true, false))
        assertEquals(listOf(info), nativeAppSystemActions(true, true, true, false, true))
    }
}
