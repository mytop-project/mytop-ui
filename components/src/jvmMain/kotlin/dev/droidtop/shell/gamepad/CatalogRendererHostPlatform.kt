package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable

@Composable
actual fun rememberCatalogRendererHost(): CatalogRendererHost =
    checkNotNull(LocalCatalogRendererHost.current) { "Provide LocalCatalogRendererHost at the window's root, or pass a host" }
