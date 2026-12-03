package com.example.dam_t2ep.util

/**
 * Application identity shared by every screen that has to show it.
 *
 * The version used to be spelled out at each call site. That works until two of
 * those call sites drift apart, so the value lives here as the single source the
 * UI reads from. `versionName` in the Gradle module stays the canonical field for
 * the build; reading it at runtime would require enabling `buildConfig` on this
 * module, which the project keeps off, so the constant is duplicated here in
 * exactly one place instead of one place per screen.
 */
object AppInfo {

    /** Semantic version of the build. Keep in sync with `versionName` in the module. */
    const val VERSION = "1.0.0"

    /** The version as the UI renders it, e.g. "v1.0.0". */
    const val VERSION_LABEL = "v$VERSION"
}
