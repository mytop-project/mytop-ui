package dev.droidtop.shell.gamepad

/** A host may expose these only for an identity it has verified with its operating system. */
enum class NativeAppSystemAction { APP_INFO, UNINSTALL }

private val ANDROID_PACKAGE_ID = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)*")

/**
 * The native Android scanner's ID is its package name, never its display title.
 * A syntactically valid ID is only a candidate; the Android host must verify
 * actual installation and intent handlers at the time of use.
 */
fun nativeAndroidPackageTarget(isNativeAndroidApp: Boolean, missing: Boolean, id: String): String? =
    id.takeIf { isNativeAndroidApp && !missing && ANDROID_PACKAGE_ID.matches(it) }

/** No host capability means no native system actions, rather than a guessed Android action on Linux. */
fun nativeAppSystemActions(
    installed: Boolean,
    infoAvailable: Boolean,
    uninstallAvailable: Boolean,
    systemApp: Boolean,
    ownApp: Boolean,
): List<NativeAppSystemAction> = buildList {
    if (installed) {
        if (infoAvailable) add(NativeAppSystemAction.APP_INFO)
        if (uninstallAvailable && !systemApp && !ownApp) add(NativeAppSystemAction.UNINSTALL)
    }
}
