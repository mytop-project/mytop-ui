package dev.droidtop.shell.gamepad

/**
 * The glyphs and pictures a row draws with when its screen provides none ([LocalCatalogVisuals]): `expect` here and
 * answered by the program, the way [dev.droidtop.ui.shared.defaultUiGlyphs] is. OniiDroid answers with its Material
 * icons and image loader; the native programs with [SymbolOnlyVisuals] until they provide their own.
 */
expect fun defaultCatalogVisuals(): CatalogVisuals
