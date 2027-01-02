## Devices

Available on Android, linuxX64 and mingwX64. Desktop hosts use Compose Native.
Devices is excluded from the standalone JVM target.

In `components`, package `dev.droidtop.shell.gamepad`, call
`@Composable fun DevicesScreen(state: DevicesState, host: DevicesHost, modifier: Modifier = Modifier)`.
Supply a stable host and observable immutable snapshots. The host implements
`dispatch(source: DevicesState, action: DevicesAction)` and `disposeSession(sessionId: String)`,
both returning Unit. Reject stale actions and serialize submissions. DevicePeer(id: String,
name: String, kind: DeviceKind) uses an opaque ID and either Computer or Handheld.
Both host kinds accept both peer kinds.

| DevicesState | DevicesAction and host response |
| --- | --- |
| Loading, Disconnected, ReadFailed(message) | Back exits. Refresh retries a disconnected or failed read. |
| Paired(peers: List<DevicePeer>) | Empty means a successful empty read. Open(id) loads Details. Refresh rereads. Pair starts the network check. Back exits. |
| Details(peer, fingerprint: String, forget: ForgetState = Idle) | AskForget shows Confirm. Back dismisses confirmation or returns to the list. Only Forget(id) authorizes one removal from the shared Windowcast store. Publish Busy immediately, refresh on success, retain Details with Failed(message) on error. |
| Network(explanation) | Show the app's explanation before the first listener. Acknowledge records consent and runs the check. Back exits. Block on failure with Ended(Failed, message). |
| Pairing(sessionId: String, step: PairStep) | Keep the ID stable across steps. Cancel ends the attempt, including system back. |
| Ended(reason: PairEnd, message: String = "") | Expired, Cancelled, Rejected, Mismatch or Failed. Retry starts a fresh check and attempt. Back returns to Devices. |
| Success(peer) | Only after backend success. Refresh the paired list and handle Done (Refresh) by showing it. |

The host owns discovery, transport, trust and deadlines. Use one active offer
(withPairingSession on Pythia). On cancellation, expiry, failure, rejection,
disconnect or exit, stop work immediately, clear codes and QR data and replace
Pairing. The screen calls disposeSession with the old ID on leaving Pairing,
changing session or host, or leaving composition. Make cleanup idempotent and
scoped to that ID. Keep secrets out of messages, logs and saved state.

* PairStep.Choose(nearby: List<DevicePeer>, address: String = "", code: String = "", canScan: Boolean = false)
  emits Invite, optional Scan, Select(id), AddressChanged(value), CodeChanged(value)
  and Join when both fields have content. Echo edits synchronously, preserve leading
  zeroes and validate on Join. Scan and discovery never accept trust.
* Invite(address: String, code: String, qr: ImageBitmap? = null) displays the host-rendered
  invitation only while valid. Omit the bitmap for manual use.
* Compare(peer: DevicePeer, code: String) displays the same comparison value on both
  screens. Accept records local consent only. Reject ends the session. Wait for both
  approvals in Progress(message: String). All IDs, messages and edit values are strings.

Desktop example with a computer inviting another computer, after acknowledgement
and a successful check (values come from the active host session):

```kotlin
DevicesScreen(DevicesState.Pairing(id, PairStep.Invite(address, temporaryCode, bitmap)), desktopHost)
// On a pending peer, replace the previous snapshot
val other = DevicePeer(peerId, peerName, DeviceKind.Computer)
DevicesScreen(DevicesState.Pairing(id, PairStep.Compare(other, comparisonCode)), desktopHost)
```

Handheld example joining without a camera, then showing the computer's identity
after successful pairing and Open:

```kotlin
val choose = PairStep.Choose(nearby, typedAddress, typedCode)
DevicesScreen(DevicesState.Pairing(id, choose), handheldHost)
// After Join, use Compare as above. Later, on Open
DevicesScreen(DevicesState.Details(computer, fingerprint), handheldHost)
```

Each example shows successive render calls at the same screen location. Render only
the current snapshot.

## Settings catalog

A choice or toggle may set `enabled = false` to remain visible but unavailable.
Its subtitle should explain what must change before it can be used. The navigator
shows it muted and does not run its callback, including through controller input.


Available on Android, the JVM, linuxX64 and mingwX64. Package `dev.droidtop.library.settings`, in `components`
(`commonMain`). This is the model every Settings screen is built from: a catalog says which settings exist, how
they group, what they are set to and what changing them does, and a renderer draws it. OniiDroid and Pythia
build their catalogs against the same model, so a setting added to a catalog appears wherever that catalog is
drawn. The renderer that draws a catalog is common too ("The renderer" below; tracker #1002, Design A, step A3).

**Screens and groups.** `CatalogScreen(id, title, groups: suspend (CatalogContext) -> List<CatalogGroup>)` is one
screen. `groups` runs again on every entry and after every change, so live data stays current; do your own IO
dispatching inside it. A `CatalogGroup(id, title, items)` is an ordered run of rows. Groups with the same
`category` are one entry of the category column. `advanced` holds expert rows: `shownItems(expanded,
advancedLabel, onExpand)` draws them behind one Advanced row, and search still finds them. `pageScreen(...)`
builds a screen from a `CatalogPage` (header, up to three buttons, `more`, then sections).
`CatalogLayout` is `LIST`, `CATEGORIES` or `STRIP`.

**Rows** (`sealed interface CatalogItem`, with `id`, `title`, `subtitle`, `value`, `icon`, `chip`, `statusMark`
and job-progress fields):

| Row | What it is | Callback (all take a `CatalogContext`) |
| --- | --- | --- |
| `ChoiceItem` | pick one of `options`; `current` is the live value | `onSelect(ctx, value)` |
| `ToggleItem` | on or off | `suspend onToggle(ctx, on)` |
| `SliderItem` | integer in `min..max` | `onChange(ctx, value)` |
| `TextInputItem` | free text; `secret`, `multiline`, `search` | `suspend onChange(ctx, text)` |
| `ActionItem` | do something once; `confirmTitle` asks first; no `run` makes it a fact row (`inert`) | `run(ctx)` |
| `AsyncActionItem` | an action with progress text; returns the outcome line | `suspend run(ctx, onStatus)` |
| `TextBlockItem` | a paragraph shown whole; never takes A | none |
| `NestedScreenItem` | opens another screen: `inline` or a `registryId`, exactly one | none |
| `FolderPickItem`, `DocumentPickItem` | the host's folder or file picker; `DocumentPickItem` carries `mimeType`, `createName`, `startIn` | `suspend onPicked(ctx, CatalogUri)` |
| `SubScreenItem` | another settings surface by `fragmentClassName` (Android's own; other hosts draw it and do nothing) | none |
| `NoticeItem`, `PageHeaderItem`, `ButtonBarItem` | a notice card, a page header, a page's button bar | per `Notice` / `PageButton` |

An item's `id` is its stable identity (renderers may substitute their own fulfilment for an item by `id`); it is
also the key a catalog stores the setting under. `SettingsScreenRegistry.register(screen)` / `get(id, deepLink)` /
`resolveStack(ids)` let a module reference a screen it cannot depend on, and rebuild a screen stack from saved ids.

**What a host provides: `CatalogContext`.** An `expect` type, so the same catalog code compiles everywhere. A picked
file or folder is a `CatalogUri(value: String)`: the text of the document URI on Android (the host parses it back
into a `Uri`), a path elsewhere.

| Target | `CatalogContext` |
| --- | --- |
| Android | `android.content.Context` (typealias) |
| JVM, linuxX64, mingwX64 | abstract class with `dataDirectory` and `services`; build a `DesktopCatalogContext(dataDirectory, services = CatalogServices.None)` |

`CatalogServices` is what a desktop host does that common code cannot: `openFolder(path): Boolean` and
`runCommand(command: List<String>): Boolean`, both false by default. Common code never looks inside a
`CatalogContext`; it hands it back to the host's own callbacks. Pass the same instance for the life of the window.

**Platform work stays with the host.** The model carries data only: the Android intent for a `DocumentPickItem`
and for a `SubScreenItem`, and the SharedPreferences file a catalog stores into, are built by the Android host.
Nothing here needs the JVM off Android.

**Notices.** `Notice(tone, title, body, recommendation, details, action, source)` is one condition the person should
know about, in one shape. `NoticeTone` is `Info`, `Caution` or `Danger`; `aPress()` says what A does on it, `spoken()` and
`accessibilityActions()` the words for a screen reader. `StatusMark` is the one glyph a row may carry.

**Where the files are.** The model is in `components/src/commonMain/.../library/settings`; the expect type, the notice
types and `StatusMark` are in `.../portable/settings` (same package), so a program that compiles `library/` as plain
Android source gets the model without them and keeps its own.

**Moving a program onto it.** A program that has its own copy of this package removes the copy in the same change
that raises its pin of mytop-ui; two copies of the package do not link. OniiDroid did so in step A2: it adds the Android
helpers (`CatalogPrefs`, `DocumentPickItem.pickerIntent()`, `SubScreenItem.launchIntent(context)`, `CatalogUri.toUri()`)
and `typealias CatalogContext = android.content.Context` in its own module.

**Search.** `SettingsSearchIndex.build(context, root, log)` reads the screens reachable from one root (two levels
into the pages its rows open) once; `search(index, query)` ranks that list in memory, titles first, as Android
Settings does. Slow pages and failed reads go to `log`, by default `catalogLog(tag, line)`: a program that compiles
`library/` as plain Android source defines `catalogLog` and `catalogIoDispatcher` (where blocking reads run) itself
next to `CatalogContext`.

**The renderer's host.** `CatalogRendererHost` (`components/commonMain`, package `dev.droidtop.shell.gamepad`) is what the
Settings renderer asks of the program that draws it: its context, the system Back, coming back to the window, navigation
sounds, the dialog pad gate, the file and folder pickers (`CatalogPickers`), opening a sub-screen, an error's words, a
feature's first-open explanation, the Info-under-rows choice, whether the device is offline, and two labels. OniiDroid's
answers are `AndroidCatalogRendererHost`, which `CatalogNavigator` builds for its activity unless the caller passes one.

**The renderer.** `CatalogNavigator(root, onExit, ..., host)` (`components/commonMain`, package `dev.droidtop.shell.gamepad`)
draws a catalog: the category column or list, rows of every kind, Info and notice sheets, in-place text editing, the
choice popup (`CatalogPopup`, `CatalogChoicePopup`) and full-screen picker (`CatalogChoicePicker`), settings search
(`showSearch`), and short screens merged into their parent (`SettingsCategories`). `Page`, `NoticeCard`, `Offline` and
`PressWords` are common with it. `host` defaults to `rememberCatalogRendererHost()`, `expect` under `portable/shell`:
OniiDroid answers with its activity's host; a JVM or native program provides its `CatalogRendererHost` once in
`LocalCatalogRendererHost` at its window's root (or passes `host` on every call), and draws its pictures through the
host's `visuals`. In the shared Gaming Mode shell (`GamingModeShell`), `GamingHost.settingsCatalog` is the Settings
section as a catalog: the shell draws it with `CatalogNavigator(showSearch = true)`, and B on its first screen goes to
the first place of the left menu; it wins over the flat `GamingHost.settings`.
A host may also provide a live `downloadsCatalog` in the additive `GamingHost` constructor, with its actual
`CatalogLayout.DOWNLOADS_DASHBOARD` rows and history. It takes priority over the older `downloads: GamingSettings`
list and uses the same navigator and nested Back behavior without Settings search. The original constructor and
flat Downloads route continue to work. Ownership, progress and job operations remain the host's responsibility.
`BasicCatalogRendererHost(context, visuals = SymbolOnlyVisuals, pickFolder, pickFile)` is a ready host for a program
whose Back is the pad's B: its pickers call `pickFolder(title)` / `pickFile(title)` (a path, or null for none) and then
the row's `onPicked`; sounds and the dialog pad gate are the platform answers; no first-open explanations, no offline
state. Open, so a program changes one answer.

**Pictures.** `CatalogRendererHost.visuals` is a `CatalogVisuals`: `glyph(CatalogIcon)`, `namedGlyph(name)` and
`Picture(source, modifier)`. Material icons are not published for the Linux and Windows native targets, so a common
renderer asks for a glyph by meaning and gets a vector or null (a row without a glyph is drawn without one, or with its
letter). `CatalogGlyph(visuals, icon, iconFile, tint, modifier, glyphName, letter)` is the common row picture.
OniiDroid answers with `AndroidCatalogVisuals` (Material icons, Coil).

**Vendored glyphs.** `MaterialSymbols` (`components/commonMain`, package `dev.droidtop.ui.icons`) holds 72 Material Symbols
(Outlined, 24 px, Apache-2.0) as vector data, for programs with no Material icon library (Linux and Windows native):
`named("sports_esports")`, `glyph(CatalogIcon)`, `facet(name)`, and the roles `chevron`, `more`, `info`, `warning`,
`report`. `MaterialSymbolsVisuals` is a `CatalogVisuals` that draws them; a program supplies `Picture` (`SymbolOnlyVisuals`
draws no pictures). The file is
generated by `scripts/vendor_material_symbols.py` (run by hand, result committed); add a glyph there, not by hand.

**The shell's menu pieces.** `MenuPanel`, `MenuRow`, `ShellDialog`, `ConfirmDialog`, `PadFocusHolder`, `InPlaceTextField`,
`TouchHintBar`, `JobIconGlyph`, `StatusGlyph`, `NoticePalette` and `HintBindings` are in `components/commonMain` (packages
`dev.droidtop.shell.gamepad`, `.input`, `dev.droidtop.ui.shared`). What they ask the platform is `expect` under
`portable/shell` and answered by the program, the way `CatalogContext` is: `playUiSound(sound)`, `ModalScrim()`,
`GatePadInThisDialog()`, `rememberFocusRecoverySignal()`, `rememberGamepadTouch()`, `rememberAccessibilityAnnouncer()`,
`activeHintLabel(action)`, `raisesKeyboardWithFocus`, `usesSystemKeyboard()`, `HostBackHandler(onBack)`,
`OwnFieldKeyboard(modifier, active)`, `menuRowWords(title)` (a `MenuRowWords`: a switch's two states and the adjust
arrows' words; `MenuRowWords.english(title)`), `defaultUiGlyphs()` and `defaultCatalogVisuals()`. A program that compiles
`shell/` as plain Android source (OniiDroid) defines each as a plain function of the same name and package; on the
JVM and the native targets the defaults draw no sounds, no scrim and English words, and `NativeShellHooks`
(desktop native) takes a program's sounds and hint-pill presses. `UiGlyphs` also has `status(StatusMark)` and
`job(JobIcon)`; `LocalCatalogVisuals` is the `CatalogVisuals` a `MenuRow` draws its leading picture with.
A `MenuRow` with a slider or touch arrows (`sliderFraction`, or `adjustable` with `onAdjust` in a touch-first window)
measures its own width: where its title would get less than 140dp (times the text size) beside them, the slider and
value go on a line of their own under the title, so the title stays whole and both arrows stay a full touch target. The
call is the same; a phone-width window or very large text is what changes the layout. In a phone-width window a
switch no longer reserves the shared value column's width (`LocalValueColumnWidth`), which left its title too little room.
Above 130 percent text a row's title may take three lines instead of two, so it is not cut short.

## Home and PC library focus

The shelf's remembered game identifies which capsule to restore, not necessarily the current input target.
`visibleGameShelfIndex` returns a shelf index only while the game shelf owns focus; an activity strip,
view strip, library destination or paired computer suppresses the game selection frame without losing the
remembered game. Android and portable Gaming hosts use the same visual selection rule. Capsules expose the
same selected state in semantics without adding a second activation path. A landscape hero names the game in its context when artwork is shown;
a portrait-only or artless fallback names it on the plate and keeps the context facts-only. The one visible title is the
accessible heading, including when wide artwork fails.

## Gaming themes

Available on Android, the JVM, linuxX64 and mingwX64. Package `dev.droidtop.library.theme`, in `components`
(`commonMain`). ES-DE themes as every Gaming Mode host reads them: OniiDroid and Pythia parse with the same reader and
take their palette by the same rules.

**Which theme.** `GamingBundledThemes.LANDSCAPE` (`decaffe-es-de`, DEcaffe) and `.PORTRAIT` (`slate-es-de`, Slate)
are the themes a host ships; `ordered(portrait)` is their fallback order. `GamingRecommendedTheme.ID`
(`art-book-next-es-de`) and `.NAME` (Art Book Next) are the theme a host downloads on first start and offers ("Your
theme is ready: Art Book Next", Use it / Later); it is not bundled, and the bundled themes stay the fallback.
`gamingThemeDisplayName(id, declaredName)` is the name a person sees: the theme's own `<themeName>` when it has one.

**Reading.** `EsDeThemeReader(openXml, labelLocale)` reads a theme through `EsDeThemeFile` / `EsDeXmlCursor`, which
the host implements over its own files and XML parser. `parseCapabilities(file)` lists the colour schemes, variants,
aspect ratios and their labels; `parseWithCapabilities(themeFile, ..., colorSchemeOverride, variantOverride,
aspectRatioOverride)` parses one view of the theme. An unknown override falls back to the theme's first-declared value.

**Palette.** `mapEsDeGamingPalette(theme, light, isFile)` is the `ThemePalette` a parse declares, in the appearance
asked for (`light` null: as the theme wrote it). `esDeColorSchemeForAppearance(schemes, light, paletteFor)` is the
colour scheme to parse with when the person chose none: the first of `schemes` whose declared palette has a light
ground when `light` (dark when not), or null (use the theme's first scheme, and map its palette for the appearance).
`paletteFor(scheme)` parses with that scheme and maps it with no appearance, or answers null when the parse fails; it
is called in order until one matches, so cache the answer per theme and appearance. A scheme the person chose wins
and is not asked here.

**The offer.** `GamingThemeReadyOffer(name, onUse, onLater, move, host)` (package `dev.droidtop.shell.gamepad.theme`)
is "Your theme is ready: <name>" with Use it and Later, opening on Use it, B for Later; `GamingThemeReadyOfferText`
holds its words. The host supplies the modal window and panel, as for `GamingConfirmation`. A host shows it when a
theme finished downloading while nobody was choosing one, and asks once: Later keeps the theme in use.

**Theme sounds.** `navigationSoundPaths(theme)` lists a theme's seven ES-DE navigation sounds; `UiSound`,
`uiSoundSource` and `CueThrottle` decide which sample a cue plays. `readWavePcm(bytes, maxDataBytes)` (package
`dev.droidtop.shell.gamepad.theme`) checks a theme's .wav field by field (RIFF WAVE, integer PCM of 8, 16 or 32 bits
or 32-bit float, 1 to 8 channels, samples inside the file and at most `NAVIGATION_SOUND_MAX_DATA_BYTES`) and answers a
`WavePcm` (encoding, channels, rate, where the samples are) or null. A host plays a downloaded theme's sounds only
through it, so a file someone else wrote never reaches a native decoder.

## Game page

Available on Android, the JVM, linuxX64 and mingwX64. Package `dev.droidtop.shell.gamepad.host` (contract) and
`dev.droidtop.shell.gamepad.pc` (`GamingGameScreen`), in `components` (`commonMain`). One game's page as every Gaming
Mode host draws it: `GamingGameScreen(entry, onPlay, onBack, hints, onManage)` over `GamingGamePageFrame`, filled
through `LocalGamingHost`. A host answers what it has; every call below has a default, so a host that answers none
of them gets the plain page (its `facts`, play time and times played).

**Reading.** `GamingGameDetails.page(id)` answers a `GamingGamePageInfo` (null: the page lists `facts(id)` instead):
description, platforms and the lines about how Play starts it (Overview); `metadata` label/value pairs and `notes`
(Details; null notes: the host keeps none); `versions` (`GamingGameVersion`: preferred, on this machine, playable),
`updates` (`GamingGameUpdate`: version, source, folder, link and its label) and `copies` (`GamingGameCopy`: folder,
version, kind, language, the game version a mod/patch/translation is for) (Versions); `storeLinks`
(`GamingStoreLink`: store key and name, id, folder, removable, whether updates are looked for there),
`canLinkStores` and `storePage` (Show thread); `history` (`GamingActivityEvent`, Activity); `statuses` under the
title; `heroArt`, `coverArt`, `logoArt` as `GamingArtwork.Art` sources (empty: the library record's). The page reads
it again after every change made from it. `saves(id)` (null: no saves offered), `media(id)` (screenshots, Extras)
and `actions(id)` (the host's own Options rows) are read with it.

**Rows and what they call.**

| Row | Call |
|---|---|
| Versions: a version; "Choose version automatically" | `preferVersion(id, version)`, null for automatic |
| Versions: a folder, A or Select: Open folder, Look for changes, Type, Language, Game version it is for | `open(path)`, `rescan(path)`, `setCopy(id, path, kind, language)` (null leaves one as it is) with `copyKinds()` / `copyLanguages()`, `linkCopy(id, path, version)` (blank unlinks) |
| Versions: a reported update | `open(link)` |
| Details: Title, typed in its row | `GamingLibrary.rename(id, name)` (blank: the source's name) |
| Details: Notes, typed in its row | `setNotes(id, text)` |
| Show thread: Store page; Options: Open store page | `open(storePage)` |
| Show thread: a removable link (asks first); Link a store page, typed | `unlinkStore(id, copy, store)`, `linkStore(id, copy, text)` |
| Activity: Back up saves now; a kept copy (asks first) | `backUpSaves(id)`, `restoreSave(id, save)` |
| Extras: Screenshots | opens `GamingMediaViewer` over the page |
| Extras: Collections | `GamingCollections.setMember`, one switch per collection |
| Run with, beside Play | `GamingLauncher.runners` / `chooseRunner` |
| Options: Remove from library (asks first) | `GamingLibrary.forget(id)`, then the page closes |
| Options: the host's `GamingGameAction`s | `run` (after `confirm`, when set) or the `GamingGameActionMenu` its `menu` opens |

Each answer shows as one line on the page for a few seconds: the row's own words for ok, the host's words otherwise.
Menus the page opens itself are drawn over it with `GamingActionSheet`; `GamingGamePageFrame(overlayOpen = true)`
lets such a menu or viewer keep the cursor and takes it back when it closes.

**Compatibility.** `gamingCompatibilityMenu` is a shared catalog built from host `GamingCompatibilityChoice` facts.
Rows distinguish installed/ready, setup, unavailable device and unsuitable game, and show the actual selected choice.
Platform-level recommendation evidence and the launcher’s default are not individual-game test results. An optional
`lookupTitle` runs only when the person selects Check game compatibility, and reports its actual outcome. The Android
ROM and PC/engine Options routes use the host’s `GameCompatibility` projection; choosing or setting up a runner stays
with How it runs. Hosts without a backend do not gain compatibility data simply by using the component.

**Art-led page focus.** When Actions gains the page cursor, the frame returns to the hero and reveals the selected button itself, not the entire facts panel. Supporting metadata remains scrollable below; live fact changes do not reset the Actions scroll. The legacy Retro layout is unchanged.

**Play and Quit.** Play calls `onPlay`, or, when the host passes `launchGame` (a `suspend () -> Answer`), runs that on
the page: a launch that answers an error or unavailable says why over the page ("Couldn't start …", OK) until it is
closed. `playNow = true` plays once as the page opens (or says why it can't); `optionsNow = true` opens Options once
(`GamingGamePageFrame(openOptions = true)`). Options starts with Play (Install, Update) while it can be pressed, and
with Quit game while the game runs. Quit game, on the button or in Options, asks first (`GamingQuitPrompt`) and then
calls `GamingLauncher.quit(id)`. `active = false` (a shell menu drawn over the page) keeps the page from taking or
holding the cursor; `GamingModeShell` passes it while its menus are open.

**Trace.** `GamingHost.trace: ((GamingTraceEvent) -> Unit)?` (default null) is told what the page does, for a host's
own window checks (Pythia's CI keyboard smoke); nothing on screen depends on it. `PageTab(id, tab)` on opening and
after each tab change (`PageTab` name); `PrimaryFocused(id, running)` each time the cursor comes to rest on a
pressable Play or Quit game with nothing over the page; `OptionsOpened(id)` once Options is drawn; `OptionsPrimary(id)`
when Play is chosen there; `LaunchFailed(id, message)` once a failed launch's words are up; `QuitAsked(id)` once "Quit
it?" is up; `QuitCancelled(id)` when it is answered Cancel or closed with B. `GamingGamePageFrame` reports the first two
through `onTabShown(PageTab)` and `onPrimaryFocus(Boolean)` (both default to nothing).

## Retro Games

Available on Android, the JVM, linuxX64 and mingwX64. Package `dev.droidtop.shell.gamepad.host` (contract, in
`GamingSystems.kt`) and `dev.droidtop.shell.gamepad.pc` (`GamingRetroGamesScreen`, `GamingRetroSystemOptions`), in
`components` (`commonMain`). mytop-project/tracker#1002 Design B. A host that sets `GamingHost.systems` gets Retro
Games drawn by `GamingModeShell` for `GamingSection.GAMES` (list `GAMES` in `GamingHost.sections`), and PC Games leaves
those games out; null leaves the section to the page slot (OniiDroid keeps its own ES-DE themed Android screens until themes draw in common code).

**What a host answers.**

| Call | What it is |
|---|---|
| `GamingSystems.isRetro(entry)` | whether a library game is a console, handheld, arcade or computer-emulator game (OniiDroid's PC split rule); the games are `GamingLibrary.games`, the system is `LibraryEntry.systemId` |
| `GamingSystems.systemName(id)` | the system's name (default: the id) |
| `GamingSystems.emulators` (null: no choice offered) | `GamingEmulators.forSystem(id)` answers `GamingSystemEmulators` (chosen id or null, whether the person chose it, ready, `GamingEmulator` choices: id, name, installed, default, install hint); `choose(id, emulatorId)`, null for the default |
| `GamingSystems.bios` (null: not checked) | `GamingBios.forSystem(id)` answers `GamingSystemBios` (ready, `GamingBiosFile`s: file, `GamingBiosState` OK / MISSING / WRONG_CHECKSUM / UNCHECKED, where found) or null when nothing is needed; `searchFolders()` |
| `GamingSystems.scraper` (null: none) | `GamingRetroScraper.scrapeSystem(id)` / `scrapeGames(ids)`: artwork and details as a host job; the answer says it started or why not |
| `GamingSystems.romFolders` (null: not said) | `GamingRomFolders.folders()` (`GamingRomFolder`: path, present) and `setUp()`, which opens the host's own place for them (Ok closes the options) |
| `GamingSystems.launchProblem(entry)` (default null) | why Play would fail now, as `GamingRetroLaunchProblem` (message, `fix` label or null); `fixLaunchProblem(entry)` does that fix (OniiDroid: the emulator's store page) |

**Screen.** Tabs (`gamingRetroTabs`, OniiDroid's carousel order): All games, then one per system with games
(`gamingRetroSystems`: by name, games by title; games with no system under "Other"), then Favourites, Last played (most
recent first, `LAST_PLAYED_RETRO_LIMIT` = 50) and each of `GamingHost.collections`' collections that has a retro game
(its retro games only); collection tabs have `collection = true`. L1/R1 change tabs; a grid of the tab's games in its
sort (`gamingSorted`, `GamingGridSort`; Last played defaults to newest first, the rest to A to Z; kept per tab in
`GamingRetroGamesState.sorts`). A opens the game's page (the shared `GamingGameScreen`, whose Run with row is
`GamingLauncher.runners`/`chooseRunner`, a game's own emulator); with no games and `romFolders` set, A runs `setUp()`.
X asks `launchProblem` first: null plays, otherwise `GamingRetroLaunchProblemSheet` shows the message, the host's fix,
"Choose an emulator" (the system's emulator sheet) and Close. Y opens `GamingRetroListOptions`: Sort by; on a system's
tab Emulator (the choices, then Default) and BIOS (each file and its state); "Get artwork and details" (`scraper`) and
"Game folders" (`romFolders`). `GamingRetroSystemOptions(systems, id, name, onDismiss)` is the system's options alone.
Each answer shows as one line under the options. Not shared yet: ES-DE themed drawing of the systems and gamelists
(OniiDroid's `gaming-ui` renderer is Android-only), filters and jump-to-letter.

## Home feed

In `components`, package `dev.droidtop.shell.gamepad.host`. `GamingHost.homeFeed: GamingHomeFeed?` fills Home's
activity strip; null draws no strip.

| Member | Meaning |
| --- | --- |
| `news`, `downloads`: `StateFlow<List<GamingHomeStripCard>>` | The What's new and Downloads tabs. The Downloads tab shows only while it has cards. |
| `friends`: `StateFlow<…>?` (default null) | The Friends tab; null hides it. |
| `target(tab, cardId): GamingHomeCardTarget?` (default null) | Where opening a card goes when the shell can draw it: `Game(id)` opens that library entry's page, `Section(section)` opens that section. A `Game` whose id is not in the library falls back to `open`. |
| `open(tab, cardId)` (default no-op) | A card was opened that `target` did not answer. |

`tab` is `"news"`, `"downloads"` or `"friends"`. Card ids are the host's own; the shared builders
(`gamingHomeAdditionCard`, `gamingHomeMoreCard`) give stable ids for additions and the "+N more" card.

## Portable catalog footer

The portable Gaming shell passes a `CatalogFooterController` to `CatalogNavigator` to draw the selected row's
actual hints. A footer tap dispatches exactly the same current catalog pad action; unbound rows and modal/inline
editor states cannot invoke the underlying catalog. Standalone and Android callers without this optional
controller retain their existing input and hint handling.

## Quick Menu sections

In `components`, package `dev.droidtop.shell.gamepad.host`. `GamingHost.quickPanels: GamingQuickPanels?` (default
null) fills the Quick Menu's sections that read and change the machine; null keeps Apps and System only.

| Member | Meaning |
| --- | --- |
| `sections: List<QuickSection>` | The sections the host fills besides Apps and System (Notifications, Connections, Performance, Audio, Display, Profile, ...). |
| `panel(section): GamingSettings?` | That section's rows, as the pages of rows Settings and Downloads use (`GamingToggle`, `GamingChoice`, `GamingSlider`, `GamingSettingAction`, `GamingSettingPageLink`, `GamingSettingNote`), drawn by `GamingSettingsScreen` in the section's pane and read again every 3 s; null while the host has nothing. |
| `catalogPanel(section): CatalogScreen?` (default null) | A stable catalog root for that section, drawn by the shared `CatalogNavigator` instead of `panel`. Supply the normal `LocalCatalogRendererHost` at the shell root. Back goes up a nested screen first and closes the menu at its root. The host continues to supply authoritative rows, live state and actions. |

`gamingQuickSections(panels)` is the rail: Apps and System, then the host's sections, in `QuickMenuSection` order.

## Status cluster

`GamingStatus` (package `dev.droidtop.shell.gamepad`) carries `thermal: GamingThermal?` (default null):
`GamingThermal(level: GamingThermalLevel, celsius: Int?)`, levels `NORMAL`, `WARM`, `HOT`, `CRITICAL`, mapped by the
host from its own readings. `GamingStatusReadout` draws `GamingThermalGlyph` (a thermometer, filled by level, in the
danger ink from `HOT`) only from `WARM`, and says it in the cluster's spoken description.

## Update dashboard

The common settings package provides `UpdateDashboardEntry<T>`,
`UpdatePhase` and `UpdateDashboard<T>` for one status-grouped Updates
page. Supply one stable ID per actual offer or job. Available, in-progress,
needs-attention and current rows are exclusive. Mark only directly executable
ready offers `batchReady`; never mark the host application's own update or
manual source review. `groups(category, title, item)` produces ordinary
CatalogGroups, with localized titles provided by the host, so Gaming, desktop,
mobile and companion render the same page. Job state, update checks, launch
permissions, revalidating batches and installing updates remain host-owned.

Hosts that build task-oriented catalog screens set
`CatalogScreen.showRowSummaries = true` to show the state and source beneath
every row even when the person normally keeps Settings explanations in Info.
Gaming uses the natural row height (at least the standard touch/selection
target) rather than reserving unused summary space. This adds a constructor
parameter in the 0.7 API; rebuild consuming hosts.


## Downloads dashboard

Hosts map the existing job system to `DownloadDashboardEntry<T>` with stable IDs
and `DownloadPhase`. `DownloadsDashboard` exposes grouped live rows (active
transfers first, preserving the host's supplied order inside each category),
finished rows and aggregate active transfer bytes only if every active transfer
has known, valid byte figures. This is presentation order, never a scheduler or
queue. The host continues to own history, job details and all job controls.
`groups` uses the existing catalog renderer and an optional history navigation
item; the finished projection is never emitted as another live section.

The optional `PageHeader(..., downloads = DownloadsHeader(bytes, label))`
constructor draws the richer, non-focusable Downloads heading and a shared job
progress track only when the aggregate is known. Existing PageHeader
constructors and ordinary header presentation are unchanged.

Quick Menu plugin feature cards use PluginFeatureCard.row: the host supplies current status and explicit last-tile availability. The status text is always visible, and selecting a card opens the host-supplied panel without changing permissions.
