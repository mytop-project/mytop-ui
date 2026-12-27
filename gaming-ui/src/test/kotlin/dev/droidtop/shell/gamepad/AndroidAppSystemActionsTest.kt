package dev.droidtop.shell.gamepad

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real Android intents and menu row callbacks with synthetic package-manager records. No actual uninstall. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-hdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidAppSystemActionsTest {
    @get:Rule val rule = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()
    private val manager get() = shadowOf(app.packageManager)

    private fun entry(id: String, kind: LibraryEntryKind = LibraryEntryKind.NATIVE_ANDROID_APP) =
        LibraryEntry(id = id, title = "Same title", kind = kind)

    private fun packageInfo(id: String, system: Boolean = false) = ApplicationInfo().apply {
        packageName = id
        enabled = true
        flags = ApplicationInfo.FLAG_INSTALLED or (if (system) ApplicationInfo.FLAG_SYSTEM else 0)
    }

    private fun install(id: String, system: Boolean = false) {
        manager.installPackage(PackageInfo().apply {
            packageName = id
            applicationInfo = packageInfo(id, system)
        })
    }

    private fun resolve(id: String, action: NativeAppSystemAction, system: Boolean = true) {
        val handler = "com.example.systemhandler"
        manager.addResolveInfoForIntent(androidAppSystemIntent(action, id), ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = handler
                name = "$handler.SettingsActivity"
                applicationInfo = packageInfo(handler, system)
                enabled = true
                exported = true
            }
            isDefault = true
        })
    }

    @Test fun exactPackageNotTitleAndSystemIntent() {
        val a = "com.example.first"
        val b = "com.example.second"
        install(a); install(b)
        resolve(a, NativeAppSystemAction.APP_INFO)
        resolve(b, NativeAppSystemAction.APP_INFO)
        assertTrue(launchAndroidAppSystemAction(app, entry(b), NativeAppSystemAction.APP_INFO))
        val intent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:$b", intent.dataString)
        assertEquals("com.example.systemhandler", intent.component?.packageName)
        assertTrue((intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertFalse(launchAndroidAppSystemAction(app, entry(a, LibraryEntryKind.WINE_PROFILE), NativeAppSystemAction.APP_INFO))
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test fun removedPackageAndThirdPartyHandlerCannotBeUsed() {
        val id = "com.example.removed"
        install(id)
        resolve(id, NativeAppSystemAction.APP_INFO)
        assertEquals(listOf(NativeAppSystemAction.APP_INFO), availableAndroidAppSystemActions(app, entry(id)))
        manager.removePackage(id)
        assertFalse(launchAndroidAppSystemAction(app, entry(id), NativeAppSystemAction.APP_INFO))
        assertNull(shadowOf(app).nextStartedActivity)
        val other = "com.example.third"
        install(other)
        resolve(other, NativeAppSystemAction.APP_INFO, system = false)
        assertTrue(availableAndroidAppSystemActions(app, entry(other)).isEmpty())
    }

    @Test fun ordinaryUninstallIsOnlySystemConfirmationAndSystemAppCannotUninstall() {
        val id = "com.example.userapp"
        install(id)
        resolve(id, NativeAppSystemAction.UNINSTALL)
        shadowOf(app).grantPermissions(Manifest.permission.REQUEST_DELETE_PACKAGES)
        assertTrue(launchAndroidAppSystemAction(app, entry(id), NativeAppSystemAction.UNINSTALL))
        val intent = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_DELETE, intent.action)
        assertEquals("package:$id", intent.dataString)
        assertNotNull(app.packageManager.getApplicationInfo(id, 0)) // Requested; not deleted.
        val system = "com.example.systemapp"
        install(system, system = true)
        resolve(system, NativeAppSystemAction.UNINSTALL)
        assertFalse(launchAndroidAppSystemAction(app, entry(system), NativeAppSystemAction.UNINSTALL))
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test fun touchAndControllerUseSameAppInfoRowAndBackDoesNotLaunch() {
        val id = "com.example.gamingapp"
        install(id)
        resolve(id, NativeAppSystemAction.APP_INFO)
        val item = entry(id)
        var closed = 0
        val open = androidx.compose.runtime.mutableStateOf(true)
        rule.setContent {
            if (open.value) {
                val row = checkNotNull(androidAppSystemActionRow(app, item, NativeAppSystemAction.APP_INFO,
                    availableAndroidAppSystemActions(app, item)) { closed++; open.value = false })
                AnchoredMenu(null, item.title, listOf(row), onDismiss = { closed++; open.value = false }, useGamingActionRows = true)
            }
        }
        rule.onNodeWithText("App info").performTouchInput { click() }
        rule.runOnIdle {
            assertEquals(1, closed)
            assertEquals("package:$id", shadowOf(app).nextStartedActivity.dataString)
            open.value = true
        }
        rule.onNodeWithText("App info").performKeyInput { pressKey(Key.ButtonA) }
        rule.runOnIdle {
            assertEquals(2, closed)
            assertEquals("package:$id", shadowOf(app).nextStartedActivity.dataString)
            open.value = true
        }
        rule.onNodeWithText("App info").performKeyInput { pressKey(Key.ButtonB) }
        rule.runOnIdle {
            assertEquals(3, closed)
            assertNull(shadowOf(app).nextStartedActivity)
        }
    }
}
