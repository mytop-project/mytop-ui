# Changelog

All notable changes to mytop-ui. Versions follow [Semantic Versioning](https://semver.org/)
(in 0.x, only a new minor version may break the interface; CI enforces it).

## [0.7.4]

### Added
- The Qt side as an Alpine edge package for Lilac (`qt/packaging/alpine-edge/`, workflow `qt-alpine-edge.yml`):
  `rainbow-ui` and `rainbow-ui-dev`, built and tested in alpine:edge and installed beside stock Plasma Mobile
  (mytop-project/tracker#1034). No API change.

## [0.7.3]

### Fixed
- The Qt side's `CheckBox` label is the system palette's text colour, dimmed when disabled, in every style. 0.7.2 took
  the control's palette, which the Basic style fills from its own theme: the Environment Manager's pixel tests found dark
  text on a dark panel and a disabled label at 1.3:1. No API change.

## [0.7.2]

The Qt side as an RPM, for the Environment Manager's move onto it (mytop-project/tracker#1034 step 3). No API change.

### Added
- `qt/packaging/rainbow-ui.spec`: the `rainbow-ui` and `rainbow-ui-devel` packages. The Qt workflow builds the RPM,
  installs it and runs the QML tests against the installed module.

### Fixed
- The Qt side's `CheckBox` draws its label in the control's palette text colour instead of Kirigami's, so it matches
  the window it sits in also where no KDE colour scheme drives Kirigami (the Basic style, or an app that themes from the
  system palette).

## [0.7.1]

The Qt side: mytop-ui for the Lavender and Lilac apps, built on stock Kirigami (mytop-project/tracker#1034). The
Kotlin and Rust API is unchanged; the Qt side's API is new (`qt/api/rainbow-ui.api`).

### Added
- `qt/`: the QML module `com.oniimediaworks.rainbow.ui` and its library `librainbowui`, with `Tokens`, `NoticeColors`,
  `Notice`, `StatusLabel`, `CheckBox` and `ComboBox`. Colours come from the person's KDE colour scheme.
- The notice colours in C++, held to the Kotlin `notices/` by shared test palettes: CI derives each with both and
  compares.
- One source for the shared measures, `tokens/source/tokens.json`, generating the Qt side's `Tokens` and checked
  against `DesignTokens.kt`.
- A manual workflow for the Qt side (`qt.yml`): Fedora build, C++ and QML tests offscreen, gallery screenshots in
  Breeze Light and Breeze Dark at desktop and phone width.

## [0.7.0]

### Added
- Get games uses a wider, themed discovery view with artwork-first results, per-source freshness and explicit store handoffs.
- Shared status-grouped update dashboard model for host-supplied offers and jobs.
- A shared Downloads dashboard with truthful transfer totals and a more prominent header.

### Fixed
- On a phone-width screen or at large text, a setting with a slider or touch arrows puts them on a line under its name, so the name stays readable and both arrows stay easy to tap.
- On a phone-width screen at the largest text sizes, a setting with an on/off switch gives its name more room, and above 130 percent text a setting's name may take a third line, so the name is no longer cut short.
- The catalog cursor keeps its item identity when a live list changes.
- Withdrawn or replaced catalog actions can no longer be confirmed from an old dialog.
- The library sort sheet exposes the chosen order separately from controller focus.
- Opening Options for another game no longer opens the previous game’s runner picker after a library refresh.
- RPG Maker choices show their distinct engine versions in the picker and selected engine row.
- Opening a game page or returning to its actions keeps the artwork visible instead of scrolling to fit all supporting facts.

## [0.6.3]

Home fits at large interface sizes, from the OniiDroid plan of 2026-12-11. The public API is unchanged.

### Fixed
- Home's Retro Games, PC Games and Random game tiles stay whole at large interface sizes: they wrap onto a second line
  instead of the last one being squeezed.

## [0.6.2]

Gaming readability with a controller and a way into Help, from the OniiDroid plan of 2026-12-11. The public API only
grew: `ProgressLook.PadHeight`.

### Added
- An empty Gaming library has a Where to start button that opens the host's Help page, where the host has one.

### Changed
- Gaming Mode's small labels, count badges, progress bars and dialog rows are larger and easier to read from a
  distance: no text under 13 sp, job bars 6 dp under a finger and 8 dp with a controller, dialog rows at least 48 dp.

## [0.6.1]

Droidtop's Gaming fixes from 2026-12-11, ported into the shared Gaming Mode. The public API only grew: the game
library record is now serializable.

### Added
- Gaming Home lists your paired computers in a Computers row, each opening that computer's page.

### Changed
- The Quick Menu has fewer tabs. Downloads lives in the left menu, Profile is a tile under Power and mode, and
  Notifications only appears when there is something in it. The shared section list still offers both to other hosts.
- The game library record can be stored as JSON by any host.
- Get new games is listed under Downloads and Updates in Mobile and Desktop too, and opens there without switching to
  Gaming.
- Kid, Kiosk and Guest no longer show the performance mode control in the Quick Menu; the performance overlay stays.
- Game sources shows each store's initial until you sign in, instead of the same globe for every store.
- The app calls itself OniiDroid everywhere you read it, and Android mode is called Mobile everywhere.

### Fixed
- Search no longer shows two different games with the same title as one, shows one game found on two sources under
  different spellings as one row, and says whether it searched your sources online.
- A source that needs a sign-in says so with a Sign in button in Get games and on its own page.
- Get games with nothing typed lists sources waiting for your approval, and no longer says "Nothing featured right now"
  before anything was asked.
- Opening a game's update before the library finished loading waits for it, and a missing source page says why.
- Home says when there are no games and offers Add a folder and Get games; Random game says so instead of only beeping.
- Update all on the Updates page updates only the open view's items, and says which.
- Settings > Controls > Keyboard shows the keyboard you just switched to.
- A saved button check no longer comes back and overrides the Retroid's layout switch after it is switched back.

## [0.6.0]

### Added
- Gaming Mode shared between OniiDroid and Pythia: its UI and navigation, with `GamingHost`, the standard set of calls a
  program answers to run it (the games, launching and collections to begin with; `gaming-ui/HOST.md` lists what the
  screens still call directly).
- `GamingModeShell`: the shell, the left menu and Home's shelves, running on Linux from the shared library.
- A game's page, PC Games (Overview's shelves, then All games, Installed and Favourites), the Quick Menu (R2) and
  Settings in the shared Gaming Mode. CI screenshots each over sample games.
- A failed Play on Home shows the reason, and a host can draw the shell inside its own frame.

### Changed
- All of Droidtop's shared UI code (notice, page, status and text entry views) lives in the shared library.
- The game library record (`LibraryEntry` and the types it names) is in common code, so Linux builds can use it.

### Fixed
- Opening Home search on the native Linux window no longer ends the process with a layout hierarchy error.
- Shared Gaming Mode controls, theme parsing, theme angles and sound policy compile on Linux Native.
- The shared UI tests build on Linux and pass; the tokens and format API records are current.
- The shared Gaming Mode has Droidtop's latest shell fixes, and Settings starts with a row selected.

## [0.5.2]

### Fixed
- Shared loading indicators expose indeterminate progress to assistive technology in their consuming apps.
- Align the Rust contract version with the shared library release version.

## [0.5.1]

### Fixed
- Keep every bit of Compose's key identity when tracking held buttons. Android packs the native key code into the high
  32 bits; truncating it made every key share one press record, so overlapping buttons could steal releases or repeats.
  The raw integer-key API stays compatible. Regression tests cover overlapping packed keys and both halves of the id.

## [0.5.0]

### Added
- `components/`: the **Android library target** (AGP 9.5.2's Kotlin Multiplatform library plugin, compileSdk 37.1, minSdk 26,
  Gradle 9.6.1), beside `jvm`, `linuxX64`, `linuxArm64` and `mingwX64`. CI installs `platforms;android-37.1` and builds the AAR.
- `components/` tests (`commonTest`, run on the JVM and linuxX64): the tokens (MenuTokens reads the tokens module's palette, the
  spacing scale, the danger colour), the motion curves and durations, the scroll-follow arithmetic, the tab rail's spoken
  names and extents, the focus attach retry, and the pad-modality state.
- **Migrated from droidtop `ui-shared`** (droidtop `origin/main` aa40732a4), the pieces 0.4.0 left in droidtop, each with its
  blocker removed and the same names: `FocusGlide.kt` (`FocusGlideHost`, `focusRing`, the sliding ring; `FocusGlide` is keyed on
  the window's `WindowInfo` where droidtop's was keyed on an Android `View`, so its constructor parameter is `window`, not
  `view`), `ShellChip.kt`, `ViewStrip.kt`, `ShoulderStrip.kt`, `ShellControls.kt` whole (`ShellProgressBar`, `ShellLoading`,
  `shellJobColors` back in), `ui/shared/JobProgress.kt` and runtime-common's `JobLook.kt` (package
  `dev.droidtop.library.settings`), `Keycap` and `ShoulderGlyph` (from `TouchActions.kt`), `fadeWhileMoreSideways` (from
  `MenuPanel.kt`), `StatusClusterRoom`, `focusMarquee` (from `MenuRow.kt`), `labelCase` (from `GamingTheme.kt`), the pure part of
  `ShellWindow.kt` (the window data, gutters, canvas density maths, touch target maths, `LocalShellWindow`), and the pad input:
  `PadPress`, `PadCadence`, `PadEdges`, `Modifier.onPad`, `menuStep` and `GamepadAction`.
- `PadKeyMap` (the key table over Compose's `Key`; droidtop's `GamepadKeyMap` is the same table over Android key codes) and
  `PadKeyHooks`: Compose's common key event has no repeat count, down time or fallback flag, so a DOWN of a key already down is a
  repeat, and Android sets `PadKeyHooks.isFallback` and `repeatCount` from its own event; `PadKeyMap.faceSwapped` is the live face
  layout. `PaletteColors` gained `sentenceCase`.
- The gallery draws chips, the view strip, progress bars and the sliding ring host.

### Changed
- `Modifier.focusRing` is the sliding ring (`FocusGlideHost` hosts it) and falls back to the still ring outside a host, as
  droidtop's does; the still-only `FocusRing.kt` of 0.4.0 is gone.

### Switching droidtop (after its AGP 9 move)
- Depend on the components module; delete the moved files; in droidtop's `TouchActions.kt` and `PadGate.kt` delete `padRow` and
  `PadModality`, `Keycap`/`ShoulderGlyph`, and in `GamepadAction.kt` the enum (keep `GamepadKeyMap`, which maps Android codes);
  keep `ProvideShellCanvas` and `currentShellWindow` (Android density and configuration); set `ComponentTheme.palette` where
  `GamingTheme` publishes its palette, `PadKeyMap.faceSwapped` from `ControllerLayouts`, and the `PadKeyHooks` from `nativeKeyEvent`.

## [0.4.0]

### Added
- `components/`: the Compose Multiplatform components (mytop-project/tracker#867 step 3, #920), a Gradle build of its own
  (it consumes `tokens` and `notices` of the same commit as a composite build, and compose-native's patched fork
  `1.13.0-beta01-mytop.1` for Linux and Windows native). Targets: `jvm` (the code path Android uses), `linuxX64`,
  `linuxArm64`, `mingwX64`. A gallery binary (`components-gallery`) draws every component; CI screenshots it on Linux.
  The Android library target and the Apple targets are not built yet: Compose 1.13 needs AGP 9.1 and compileSdk 37 for
  the first, and compose-native's fork publishes no macOS artifacts for the second.
- **Migrated from droidtop `ui-shared`** (droidtop `origin/main` aa40732a4; the files keep their packages
  `dev.droidtop.shell.gamepad` and `dev.droidtop.ui.shared` and their public APIs, so droidtop switches by dependency
  and deletes its copies): `DesignTokens.kt` (Space, Measure, Corners, Elevation, SideMenu, SettingsLayout, ProgressLook,
  DialogLook, TypeRole, DroidtopTypography, NarrowPane, ChromeColors, MenuTokens), `MotionTokens.kt` (FocusLook),
  `ui/shared/Motion.kt`, `ui/shared/KeyFocus.kt` (holdKeyFocus), `TabRail.kt` (TabRail, RailTab, RailColors),
  `InPlaceHint.kt` (InPlaceHint, hintRing), `SelectionFrame.kt` (selectionFrame, rowFocus: the focus ring of a row or
  a control), `FocusRequest.kt`, `ShellControls.kt` (ShellSwitch, ShellSlider), `Shine.kt`, `ScrollFollow.kt`,
  `ChromeBar.kt` (opticallyCentred, frameEdge), `QuickGlyphs.kt` (QuickGlyph, QuickGlyphIcon).
- Taken out of droidtop files that stay there, as new files with the code unchanged: `PadModality` (from
  `input/PadGate.kt`) and `Modifier.padRow` (from `TouchActions.kt`).
- `ComponentTheme` and `PaletteColors`: where `MenuTokens` reads its colours, from the tokens module's `ThemePalette`
  (droidtop's `MenuTokens` read `GamingTheme.palette`). The one seam: a program sets `ComponentTheme.palette` from the
  palette its theme engine resolved. `MenuTokens.NoticeDanger` is `noticeColors(...).dangerInk`.

### Not moved yet, and what blocks each (droidtop's switch deletes only what moved)
- `ShellChip`, `ViewStrip`: need `onPad` / `PadPress` (Android `KeyEvent`), `focusRing` (`FocusGlide`, which keys on an
  Android `View`), `focusMarquee` (`MenuRow`) and `labelCase` (`GamingTheme`, `ReadingPrefs`).
- `ShoulderStrip`: extends `ShellWindow` (window metrics, `ControllerLayouts`).
- `ShellControls`' `ShellProgressBar`, `ShellLoading` and `shellJobColors`: need `JobProgress` and `JobLook` (step 2, notices
  and jobs); the rest of the file moved. `DesignTokens` is otherwise whole.
- droidtop's switch, after its main builds again: depend on the components module, delete the moved files, and in
  `TouchActions.kt` and `PadGate.kt` delete `padRow` and `PadModality`. Set `ComponentTheme.palette` wherever
  `GamingTheme` publishes its palette.

## [0.3.0]

### Changed (breaking, which a new 0.x minor may be)
- The Kotlin modules (`contract`, `notices`, `tokens`, `format`) are Kotlin Multiplatform, with their code in
  `commonMain`, for the JVM and Kotlin/Native (`linuxX64`, `linuxArm64`, `mingwX64`, `macosArm64`, `macosX64`), so a
  compose-native app and Android use the same code (mytop-project/tracker#958). Built with Kotlin 2.4.20. Package names are unchanged.
- **Source layout (programs that compile a module's sources, as droidtop does for notices):** the sources moved from
  `<module>/src/main/kotlin` to `<module>/src/commonMain/kotlin`. Point the `srcDir` there.
- `ValueFormat.time(epochMs, is24Hour, zone)`: `zone` is now a `kotlinx.datetime.TimeZone`
  (default `TimeZone.currentSystemDefault()`), no longer a `java.util.TimeZone`. A caller that passes no zone changes
  nothing. `format` now depends on `kotlinx-datetime` 0.8.0 (an `api` dependency, as the type is in the signature).
  `kotlinx.datetime.TimeZone.of(id)` takes the id `java.util.TimeZone.getTimeZone(id)` did.
- `Answer.guard` names a throwable that has no message by its class name as before; one with no class name (an
  anonymous class) is named "Error" where the JVM gave an empty string.

### Unchanged on purpose
- Every result of `ValueFormat` and the notice colours reads exactly as before: the digits are written in common code
  (sizes in whole numbers, halves up as `%.1f` did; counts grouped by thousands), and `java.lang.Math.round` is replaced
  by `ColorMath.roundHalfUp` (internal), which rounds halves up as Java does, including the value just below a half
  (0.49999999999999994 is 0). JVM tests compare both against `java.lang.Math`, `String.format` and `Calendar` over
  every tie and a few hundred thousand random values.

### Added
- CI builds and tests every target on its host: JVM and linuxX64 on Linux, mingwX64 on Windows, macosArm64 on macOS;
  linuxArm64 and macosX64 are compiled and linked there (their test binaries are not run).
- The binary-compatibility dump (`<module>/api/<module>.api`) is the JVM target's. It has no klib dump yet.

## [0.2.2]

### Added
- `format/`: `ValueFormat`, droidtop runtime-common's one formatter for sizes, durations, counts and times, moved
  unchanged with its test (mytop-project/tracker#867). It is what the plugin API's facets format their values with, so
  the facet model can move to mytop-plugins next.

## [0.2.1]

### Added
- `tokens/`: `ThemePalette` (every colour role a UI draws, plus a theme's typefaces and texture, and droidtop's own
  palette as `DEFAULT`), `FocusRingInks` and `noticeColors`/`noticeInputs`. They are droidtop runtime-common's
  `GamingThemeColors`, `FocusRingInks` and `NoticeInputs.kt`, moved unchanged but for the palette's name, so the
  shared UI reads a palette without droidtop's theme engine (mytop-project/tracker#867, ui-shared step 2). New tests.

## [0.2.0]

### Added
- `notices/`: the notice colours shared by droidtop and Enginehost (`ColorMath`, `NoticeColors`, `NoticeChecks`),
  Droidtop/notices moved here with its three commits, unchanged but for its build file, which is now a module of
  this build. droidtop pins Droidtop/notices at its last commit (64ad439), so this is the same code.
  mytop-project/tracker#867 step 1.
- The public API is checked in (`contract/kotlin/api/contract.api`, `notices/api/notices.api`) and CI holds the code to
  it: `apiCheck`, `scripts/check-api-compat.sh` for Kotlin and `cargo-semver-checks` for the Rust contract fail a
  break the version does not announce (mytop-project/tracker#867).

## [0.1.0]

### Added
- `contract/`: the backend contract (`ok`, `unavailable`, `error`, `pending`) as Pythia's web UI and backend
  already speak it, written down, with one set of fixtures and an implementation in Kotlin
  (`dev.droidtop.lib.ui.contract.Answer`), Rust (`ui-contract`), Python (`ui_contract`) and JavaScript
  (`contract.mjs`). Each decodes every fixture the same way, and each has a guard that turns a failure
  (an exception, a Rust panic) into an `error` answer. mytop-project/tracker#867 D8.
