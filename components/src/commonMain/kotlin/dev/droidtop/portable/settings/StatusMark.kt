package dev.droidtop.library.settings

// This file sits in portable/settings, not library/settings, on purpose: OniiDroid compiles library/ as plain Android
// source and keeps its own notice types and a typealias for CatalogContext (tracker #1002, step A2). The package is
// still dev.droidtop.library.settings.

// Portable since mytop-project/tracker#1002 (Design A, step A1). Tracker references are droidtop's.

/**
 * One status glyph from the host's set, beside a row's name (mytop-project/tracker#644, docs/DESIGN-LANGUAGE.md "One
 * component set": a status is a glyph, quiet when good). A row that is fine carries none.
 */
enum class StatusMark {
    /** Something is under way for it: a ring that turns. */
    WORKING,

    /** It waits for the person: an approval, a setup, new access, an update. */
    ATTENTION,

    /** It cannot run: stopped, denied, turned off by a crash. */
    ERROR,

    /** An account or a site the person is signed in to (show, then say: mytop-project/tracker#738). */
    SIGNED_IN,

    /** An account or a site the person is not signed in to. */
    SIGNED_OUT,

    /** Saves or a library brought up to date with their copy elsewhere. */
    SYNCED,

    /** It cannot reach the network it needs right now. */
    OFFLINE,
}
