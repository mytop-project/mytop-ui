# What Gaming Mode asks of its host

The UI library holds screens only. Everything else is asked through `GamingHost`
(`components/src/commonMain/kotlin/dev/droidtop/shell/gamepad/host/`), so a program that answers those calls gets
the whole of Gaming Mode.

## Defined

- `GamingLibrary`: the games, rescan, favorite, rename, forget.
- `GamingLauncher`: what Play says, launch, quit, what is running, ways to run a game.
- `GamingCollections`: the person's collections.

## Still called directly

Each name below is Droidtop code a screen under `gaming-ui/` calls today, with the number of screen files that use
it. Each area becomes a part of `GamingHost`, and its screens move once it has one. The list was read from the
sources by a script, so treat it as a worklist rather than a design.

### Games and launching (47)

- `Library` (18): getMetadataForEditing, rescanKindsProgressive, resolveSourceText, saveMetadata, scanKinds, scanKindsProgressive, toggleFavorite
- `GamesRoots` (7): configured, current, rootOf
- `PcRunnerOptions` (7): forEntry, gameFolderFor, resolveAndPlay, resolvedFor, runAction, windowsSetupConsent
- `AppCategoryRules` (6): load
- `LibraryKinds` (6)
- `Links` (6): open
- `AppUsageAccess` (4): granted, lastUsed, settingsIntent
- `LaunchDisplay` (4): chooser, onLaunchFailed, parkedDisplayId, running, start, startOn
- `AppGameMarks` (3): set
- `EngineGameProvider` (3)
- `WindowsPrograms` (3): choices, screen
- `CollectionScope` (3): counts, importedFrom, isImported, retroCollections, retroMembers, shortName
- `PcLaunchers` (3): all, importedSource, label, viaByEntry
- `DownloadPick` (3): broughtNothing, candidates, hostOrdered, isSteamCopy, offers, startedNothing, systemsFor
- `scanFollowingGamesRoots` (2)
- `EngineHost` (2): runOptionChooser, savesSettingsIntent, settingsIntent
- `LaunchScreenMemory` (2): gameChoice, setGameChoice, setSystemChoice, systemChoice
- `ProgramNotIdentified` (2)
- `OwnGameScreens` (2): current, isRunning
- `WineGameSettingsPrefs` (2): get, setProgram
- `FoldedPcLibrary` (2)
- `foldPcLibrary` (2)
- `LaunchStrategyOverridePrefs` (2): get, runOnce, set
- `FolderInstalls` (2): install
- `CopyChoices` (2): all, cardKey, changes, choose
- `SyncBaselines` (2): isRecentlyAdded, load, save, update
- `StoreInstallVolumePrefs` (2): remember, remembered
- `HostOrder` (2): get
- `AppHiding` (1): set
- `NativeAppLaunch` (1): state
- `GameScreenshots` (1): of
- `LaunchWatchdog` (1): alert, closeIt, dismiss, getCore, returnToShell
- `GameHiding` (1): set
- `PcGameRuntimeRegistry` (1): runtime
- `setProgram` (1)
- `EngineOverridePrefs` (1): get, set
- `EnginesDatabase` (1): defs
- `PartProgress` (1): finished, setFinished
- `LinuxToolsScreen` (1): argument
- `WineSettingsScreen` (1): argument
- `GameProperties` (1): screen
- `StoreLinkPrefs` (1): hidden, hide, setHiddenEverywhere
- `StorePages` (1): getItOn, other, support
- `SetVersions` (1): get, set, shown
- `GameDrivers` (1): pageLine, screen
- `WindowsSetup` (1): label, live
- `installVolumes` (1)

### Settings screens (25)

- `CatalogScreen` (21)
- `Notices` (13): attachFlashHost, detachFlashHost, flash, flashes, markRead, platformToast, recent, recentAsText
- `GamingSettingsCatalog` (10): animationsOn, backgroundMusicFolder, backgroundMusicVolume, groups, performanceModeItem, setGameLaunchTarget
- `SettingsScreenRegistry` (9): get
- `ActionItem` (8): state
- `AsyncActionItem` (5)
- `NestedScreenItem` (5)
- `CatalogPrefs` (4): prefs
- `UiModeRefresh` (4): load, mode
- `GameMarks` (3): cached, of, set, starsLine
- `ScreensaverPrefs` (3): changes, look, lookChanges, mode, setContent, setDim, setMode, setShowName
- `ChoiceItem` (3)
- `TextBlockItem` (2)
- `SliderItem` (2)
- `UiModePrefs` (2): get
- `ToggleItem` (2)
- `HomeRows` (2): load, noteSeen, noteStart, rules, set, use
- `UpdatesWaiting` (1): refresh
- `LibraryRescan` (1): cancel, run, runPcFolders
- `QuickMenuOrder` (1): load, order
- `CompanionPrefs` (1): load, settings
- `CatalogScreenLink` (1): intent
- `TextInputItem` (1)
- `LibraryPaths` (1): report
- `SettingsSearchIndex` (1): build, search

### Add-ons and plugins (32)

- `PluginJobsCenter` (7): entries, find, isDownloadKind, pause, resume, retry
- `PluginJobsScreen` (6): lookOf, oneLine, screen
- `IntegrationStore` (5): available, run
- `PluginModes` (4)
- `LocalSearchRow` (4)
- `SourceDestinations` (3): consoleNamesOf, isPcResult, resolve
- `PluginContextActions` (3): actionsFor, enabled, run, screen, targetOf
- `PluginStore` (3): disabledDetail, iconFile, installed
- `AppCatalogs` (2): update, updateFor
- `AcquireContentSources` (2): askSource
- `LocalSimilarityRecommendations` (2)
- `PluginShelves` (2): shelvesFor
- `PluginAchievements` (1): read
- `AppCatalogScreen` (1)
- `NewGames` (1): load
- `PluginGrantPrompts` (1): answer
- `PluginSecrets` (1)
- `PluginPanels` (1): quickMenuScreen
- `PluginCatalog` (1): listings, offersFor
- `UserOriginKeys` (1): load, storeFile
- `OldVersions` (1): label, of, remove
- `PluginGameSections` (1): load, rows, run, screenFor, sectionsFor
- `SourceGets` (1): handOff, start, startedLine
- `PluginGameSource` (1)
- `SearchRow` (1)
- `UnifiedSearch` (1): pacedAtMost, placeOf, search
- `SourceSelection` (1): set
- `UnifiedState` (1): empty
- `PluginRuntimeNeeds` (1): install
- `PluginWebAccount` (1): checkUrl, notKept, open
- `SourceWarmth` (1): prewarm, release
- `PluginThemes` (1): entries

### Retro systems and emulators (13)

- `ConsoleSystemsRepository` (5): allSystems
- `GameEmulatorChoice` (4): next, offered, options, save, summary
- `PlatformsDatabase` (3): displayNameOrNull, loadVersion
- `NoEmulatorInstalled` (2)
- `RetroArchCores` (2): ensure
- `EmulatorResolution` (1): matchGameChoice
- `SwitchContentHandoff` (1): applies, open
- `SystemEmulators` (1)
- `loadSystemEmulators` (1)
- `SystemFolders` (1): all
- `PlatformDatabases` (1): refresh
- `KnownPlayers` (1): forSystem
- `BiosDatabase` (1): check, forSystem

### Artwork and descriptions (15)

- `PcScraper` (6): apply, applyPlugin, candidates, needingPick, pluginCandidates, scrape, scrapedMedia, sourceChoices
- `LibraryScrapeJob` (3): libraryGames, start
- `ScrapeOffer` (2): pending, respond, restore
- `EmulatorCompat` (1): lookup
- `HowLongToBeat` (1): lookup, summary
- `ScraperKeySetupLink` (1): open
- `LibraryIdentities` (1): claim
- `ClaimNamespaces` (1)
- `importGamelistXml` (1)
- `OrphanedMedia` (1): clean, find
- `TheGamesDbClient` (1): searchCandidates
- `TheGamesDbPrefs` (1): apiKey
- `ScraperReadiness` (1)
- `MatchQueue` (1): cards, isLocalOnly, items, pips, setLocalOnly
- `PcScraperSourcePrefs` (1): key

### Stores and downloads (7)

- `StoreLibraries` (5): all, byId, forKey
- `StoreInstallJob` (4): live, rootFor, start
- `StoreSaves` (3): keptCopies, lastSync, resolver, restore, sync
- `StoreWeb` (2): open, search
- `StoreCollections` (1): isImported
- `SaveConflictPrompts` (1): pending
- `DownloadPolicy` (1): games, setGame, settings

### Other computers and saves (9)

- `ComputerLibrary` (3): changes, computersWith, keyOf, keysOf, newerThan, playElsewhere
- `Computers` (3): list, supportsRemotePlay
- `ComputerLaunch` (2): keyOf, order, stream, streamTitle
- `SaveCopies` (1): backups, copy, plan, restore, sameEngine, sideOf
- `SaveDetector` (1): matchAgain, report, turnOff
- `StorageVolumeNames` (1): of
- `ComputerSaves` (1)
- `DeviceIdentity` (1): id
- `ComputerGames` (1): get, send

### The machine (status, sound, running apps) (14)

- `SettingsLaunch` (5): start
- `TaskManager` (5): clearAll, clearAllKeptLine, clearAllTargets, close, displayIds, refresh, snapshot, watch
- `AudioHandOff` (3): handedOff, mark, openStreams, register, setQuiet
- `SystemStatus` (2): flow, snapshot
- `NotificationsStore` (1): controller, isGranted, items, openGrantScreen, restrictedStepNeeded
- `PerformanceMonitor` (1): history, tempText, thermalLabel, watch
- `PerformanceOverlay` (1): canDraw, corner, hasShell, level, setCorner, setLevel, setSize, size
- `RestrictedSettings` (1): openAppInfo
- `MediaNow` (1): controller, nowPlaying, watch
- `AccessibilityControls` (1)
- `ProtectedApps` (1)
- `Capture` (1): takeSoon
- `LinuxGames` (1): recordsRevision
- `SystemControls` (1): settingsLinks

### Themes and sounds (7)

- `EsDeNavigationSounds` (17): load, play
- `ThemeAssets` (5): activeTransitions, cachedActiveTheme, discoverThemes, loadActiveTheme, loadTheme, systemLogoPath, userThemesDir
- `SystemThemeColors` (3): forSystem
- `ThemePrefs` (3): version
- `ThemeOffer` (2): pending, respond, restore
- `ThemePrefs` (2): controllerFamily, notifyThemesChanged
- `ThemeDownloader` (1): downloadOrUpdateTheme, parseThemesList, previewUrl, syncThemesList, themesListDir, withStallWatchdog

### Everything else (9)

- `ControllerLayouts` (7): activePadName, attach, attachedControllers, captureRequested, dismissRecapture, endCaptureRequest, handleCaptureKey, layout
- `SocialHub` (2): changes, contacts, online, unread
- `ProfileStore` (2): current, refresh, screen
- `RetroAchievements` (1): isConfigured, lookup
- `RaChoices` (1): confirm, notThis
- `TaskActions` (1): bringTo
- `GuidePlaces` (1): load, save
- `SocialOrder` (1): value
- `KeyboardTargets` (1): raisesOnOwnFocus, servesField

## For Droidtop

Droidtop compiles parts of `components/src/commonMain` straight into its own modules. When it moves to a commit
with `host/`, the module that compiles `shell/` also needs the `contract` module and the shared game record
(`library/LibraryEntry.kt`), and its own copy of that record goes.
