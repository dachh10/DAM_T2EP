package com.example.dam_t2ep.ui.navigation

import android.net.Uri

/**
 * Names of the navigation arguments shared between destinations and their
 * `navArgument(...)` declarations. Keeping them here prevents the two sides
 * from silently drifting apart.
 */
object NavArgs {
    const val PACKAGE_ID = "packageId"
    const val TRACKING_ID = "trackingId"
    const val DELIVERY_ID = "deliveryId"
    const val USERNAME = "username"
}

/**
 * Single source of truth for every navigable destination in the app.
 *
 * This mirrors the CryoCustody Stitch prototype. Artboards the prototype draws
 * as separate frames for *states* of one screen — loading, offline, validation
 * error, temperature out of range, permission denied, no results — are NOT
 * destinations here. They are UI states of the destination below, driven by its
 * ViewModel. Only genuinely navigable places become routes, which is what keeps
 * this map honest instead of a flat dump of 64 artboards.
 *
 * Argument-carrying destinations expose a `createRoute(...)` builder so callers
 * never hand-concatenate route strings.
 */
sealed class Screen(val route: String) {

    // ------------------------------------------------------------------
    // Authentication
    // ------------------------------------------------------------------

    /** Brand splash while the operator session is restored. */
    data object Splash : Screen("splash")

    /**
     * Credential entry. States: idle, validating, invalid form, rejected.
     *
     * Carries an optional `username` so registration can hand the freshly created
     * account back to the sign-in form already filled in.
     */
    data object Login : Screen("login?${NavArgs.USERNAME}={${NavArgs.USERNAME}}") {
        fun createRoute(username: String? = null): String = username
            ?.takeIf { it.isNotBlank() }
            ?.let { "login?${NavArgs.USERNAME}=${Uri.encode(it)}" }
            ?: "login"
    }

    /** Operator registration. States: idle, validation error. */
    data object Register : Screen("register")

    /** Farewell shown after signing out. */
    data object Goodbye : Screen("goodbye")

    // ------------------------------------------------------------------
    // Route start and inventory
    // ------------------------------------------------------------------

    /** Route start dashboard. States: ready, load error. */
    data object Home : Screen("home")

    /** Code / QR scanner. */
    data object Scan : Screen("scan")

    // ------------------------------------------------------------------
    // Package
    // ------------------------------------------------------------------

    /** Insumo rejected at the point of delivery. */
    data object RejectedPackage : Screen("rejected/{${NavArgs.TRACKING_ID}}") {
        fun createRoute(trackingId: String) = "rejected/$trackingId"
    }

    // ------------------------------------------------------------------
    // Delivery wizard
    // ------------------------------------------------------------------

    /**
     * The eight-step custody protocol for one package.
     *
     * One destination, not eight. The current step is wizard state owned by the
     * ViewModel, so the package is queried exactly once and the steps survive
     * configuration changes without re-reading the database. Eight nested routes
     * would reload the package at every step and lose the operator's progress.
     */
    data object Wizard : Screen("wizard/{${NavArgs.PACKAGE_ID}}") {
        fun createRoute(packageId: String) = "wizard/$packageId"
    }

    /**
     * Confirmation once the wizard has been persisted.
     *
     * Carries the id of the row that was just written rather than the wizard's in-memory
     * copy of the delivery: the screen reads the record back, so what it shows is the
     * delivery that reached the database and not the one the operator meant to send.
     */
    data object DeliveryRecorded : Screen("delivery_recorded/{${NavArgs.DELIVERY_ID}}") {
        fun createRoute(deliveryId: Long) = "delivery_recorded/$deliveryId"
    }

    // ------------------------------------------------------------------
    // Reports
    // ------------------------------------------------------------------

    /** Generated reports list. */
    data object Reports : Screen("reports")

    /** About / credits, including the sign-out confirmation dialog. */
    data object About : Screen("about")
}
