package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable

/**
 * The [CatalogRendererHost] the Settings renderer uses when its caller passes none: `expect` here and answered by the
 * program. OniiDroid answers with its activity's own host; the JVM and native programs with the host they provide in
 * [LocalCatalogRendererHost] at their window's root.
 */
@Composable
expect fun rememberCatalogRendererHost(): CatalogRendererHost
