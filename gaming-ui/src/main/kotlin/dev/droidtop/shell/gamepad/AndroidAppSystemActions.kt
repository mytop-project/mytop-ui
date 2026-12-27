package dev.droidtop.shell.gamepad

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.UserManager
import android.provider.Settings
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.settings.Notices
import dev.droidtop.runtime.systemstatus.SettingsLaunch

/** A package identity from NativeAppProvider, never a title, PC store ID or ROM filename. */
internal fun LibraryEntry.nativeAndroidPackage(): String? =
    nativeAndroidPackageTarget(kind == LibraryEntryKind.NATIVE_ANDROID_APP, missing, id)

internal fun androidAppSystemIntent(action: NativeAppSystemAction, packageName: String): Intent =
    Intent(
        when (action) {
            NativeAppSystemAction.APP_INFO -> Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            NativeAppSystemAction.UNINSTALL -> Intent.ACTION_DELETE
        },
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/**
 * Resolve only system handlers; do not send a package-management request to a
 * third-party activity declaring the same intent. OEM system settings and the
 * package installer's own confirmation remain in control.
 */
@Suppress("DEPRECATION")
private fun systemIntent(context: Context, action: NativeAppSystemAction, packageName: String): Intent? {
    val intent = androidAppSystemIntent(action, packageName)
    val target = context.packageManager.resolveActivity(
        intent,
        PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_SYSTEM_ONLY,
    )?.activityInfo ?: return null
    val targetPackage = target.packageName ?: return null
    val targetClass = target.name ?: return null
    if (((target.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) == 0) return null
    return intent.setComponent(ComponentName(targetPackage, targetClass))
}

@Suppress("DEPRECATION")
private fun installedApp(context: Context, packageName: String): ApplicationInfo? =
    runCatching { context.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()?.takeIf {
        it.packageName == packageName && (it.flags and ApplicationInfo.FLAG_INSTALLED) != 0
    }

private fun mayRequestUninstall(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.REQUEST_DELETE_PACKAGES) == PackageManager.PERMISSION_GRANTED &&
        context.getSystemService(UserManager::class.java)?.let { manager ->
            !manager.hasUserRestriction(UserManager.DISALLOW_UNINSTALL_APPS) &&
                !manager.hasUserRestriction(UserManager.DISALLOW_APPS_CONTROL)
        } == true

/** Snapshot only while this app's menu is opened; recheck again before dispatch. */
internal fun availableAndroidAppSystemActions(context: Context, entry: LibraryEntry): List<NativeAppSystemAction> {
    val packageName = entry.nativeAndroidPackage() ?: return emptyList()
    // Do not consult stale scan facts for the installation or system-app bit.
    val app = installedApp(context, packageName) ?: return emptyList()
    return nativeAppSystemActions(
        installed = true,
        infoAvailable = runCatching { systemIntent(context, NativeAppSystemAction.APP_INFO, packageName) != null }.getOrDefault(false),
        uninstallAvailable = runCatching {
            mayRequestUninstall(context) && systemIntent(context, NativeAppSystemAction.UNINSTALL, packageName) != null
        }.getOrDefault(false),
        systemApp = (app.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0,
        ownApp = packageName == context.packageName,
    )
}

/**
 * Revalidate the exact selected package and system action immediately before
 * dispatch. Android confirms (or refuses) uninstallation; a successful
 * startActivity means only that its system screen was requested.
 */
internal fun launchAndroidAppSystemAction(
    context: Context,
    entry: LibraryEntry,
    action: NativeAppSystemAction,
): Boolean {
    val packageName = entry.nativeAndroidPackage() ?: return false
    return runCatching {
        if (action !in availableAndroidAppSystemActions(context, entry)) return false
        val intent = systemIntent(context, action, packageName) ?: return false
        SettingsLaunch.start(context, intent)
        true
    }.getOrDefault(false)
}

internal fun androidAppSystemActionRow(
    context: Context,
    entry: LibraryEntry,
    action: NativeAppSystemAction,
    available: List<NativeAppSystemAction>,
    onScreenOpened: () -> Unit,
): ActionRow? {
    if (action !in available) return null
    val (title, detail) = when (action) {
        NativeAppSystemAction.APP_INFO -> "App info" to "Android permissions, storage and app settings"
        NativeAppSystemAction.UNINSTALL -> "Uninstall" to "Android asks you to confirm"
    }
    return ActionRow(title, detail, danger = action == NativeAppSystemAction.UNINSTALL) {
        if (launchAndroidAppSystemAction(context, entry, action)) onScreenOpened()
        else Notices.flash("This Android action is no longer available.", context = context)
    }
}
