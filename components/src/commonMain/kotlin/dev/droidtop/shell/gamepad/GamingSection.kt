package dev.droidtop.shell.gamepad

/**
 * The shell's tabs. Two game tabs since 2026-10-01 (docs/SPEC.md 7i, the
 * owner: "having two games tabs instead of one might be better"): [GAMES]
 * is Retro Games, the ES-DE-themed console library; [PC_GAMES] is
 * droidtop's own Steam-like library of every PC and engine game, which no
 * theme draws. The enum name GAMES is kept so a saved place and the
 * Settings deep link that name it keep working.
 */
enum class GamingSection(val isPlace: Boolean = false) {
    /**
     * Home, a section of its own (owner, 2026-10-23: "Home should NOT be the same section. Home should be dynamic",
     * mytop-project/tracker#611). It was PC Games in another view, sharing one state, so visiting Home threw away where
     * PC Games was (its grid view, its cursor) and the other way round. It draws the same shelves surface with a
     * state of its own.
     */
    HOME,
    GAMES, PC_GAMES, APPS, SETTINGS,

    /**
     * The places things live (docs/SPEC.md 7j, "Places", mytop-project/tracker#258):
     * reached from the left menu only, never as top-bar tabs, each one a
     * registered settings catalog screen drawn in place by each host.
     */
    STORES(isPlace = true),
    SOCIAL(isPlace = true),
    DOWNLOADS(isPlace = true),
    UPDATES(isPlace = true),

    /**
     * Get new games: the one search over the download sources, on its own (owner, 2026-10-23: "add a 'get new games'
     * under 'updates' that's its own UI", mytop-project/tracker#612). A page of Updates, opened by its Get new games row,
     * not a row of the left menu (owner, 2026-10-23: "THe "get new games" menu needs to be UNDER Updates. The left menu
     * is growing really large", mytop-project/tracker#621). Back returns to Updates, itself a page of Downloads and Updates
     * (mytop-project/tracker#639), which the left menu marks.
     */
    NEW_GAMES,
    PLUGINS(isPlace = true),
    ;

    /** A place or Settings: device management, which Kiosk and Kid hide. */
    val managesDevice: Boolean get() = this == SETTINGS || isPlace

    /**
     * The left menu row that stands for this section: itself, or Downloads and Updates for Updates and Get new games,
     * its pages (mytop-project/tracker#639).
     */
    val menuSection: GamingSection get() = if (this == NEW_GAMES || this == UPDATES) DOWNLOADS else this

    /**
     * A place that is no row of Gaming's left menu (mytop-project/tracker#644 slice 3). Plugins and Social are sections of
     * the Quick Menu: Plugins' management is the last row of its section (owner, 2026-10-17, mytop-project/tracker#586:
     * "The plugin menu on the left pretty much shouldn't exist, the quick menu should be for lots of that stuff";
     * 2026-10-24: "move ALL the plugin menu stuff to the QAM plugins menu"), and Social is drawn in its section
     * (owner, 2026-10-24: "Game sources go into the qam, as does social"). Game sources is no destination: getting
     * games and each source's standing lead Downloads and Updates, and setting one up is Settings > Accounts and
     * sources. A link to any of them (a notification, that Settings row) still opens it.
     */
    val offLeftMenu: Boolean get() = this == PLUGINS || this == SOCIAL || this == STORES
}
