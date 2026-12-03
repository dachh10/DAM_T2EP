package com.example.dam_t2ep.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.dam_t2ep.App
import com.example.dam_t2ep.ui.components.CryoNavTab
import com.example.dam_t2ep.ui.screens.DashboardScreen
import com.example.dam_t2ep.ui.screens.about.AboutScreen
import com.example.dam_t2ep.ui.screens.auth.GoodbyeScreen
import com.example.dam_t2ep.ui.screens.auth.LoginScreen
import com.example.dam_t2ep.ui.screens.auth.RegisterScreen
import com.example.dam_t2ep.ui.screens.auth.SplashScreen
import com.example.dam_t2ep.ui.screens.delivery.DeliveryRecordedScreen
import com.example.dam_t2ep.ui.screens.delivery.DeliveryWizardScreen
import com.example.dam_t2ep.ui.screens.rejected.RejectedPackageScreen
import com.example.dam_t2ep.ui.screens.reports.ReportsScreen
import com.example.dam_t2ep.ui.screens.scan.ScanScreen

/**
 * The app's navigation graph.
 *
 * Every destination here is backed by a real screen. Artboards the prototype draws for a
 * screen that was never built are not registered as routes, so the graph claims nothing
 * the app cannot actually show.
 */
@Composable
fun AppNavigation(onCloseApp: () -> Unit) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val container = (context.applicationContext as App).container

    // Signing out only clears the in-memory operator and hands over to the farewell
    // screen; the stored deliveries stay untouched. Both exits — the dashboard and the
    // About screen — route through this single action so they cannot drift apart.
    val signOut: () -> Unit = {
        container.currentOperatorId = null
        navController.navigate(Screen.Goodbye.route) {
            popUpTo(Screen.Home.route) { inclusive = true }
        }
    }

    // Switching between the three top-level destinations of the bottom navigation
    // bar. `popUpTo(Home)` with `saveState` keeps one entry per tab instead of
    // stacking them, so returning to a tab restores its scroll and filter state,
    // and the system back button walks back to Inicio rather than through every
    // tab the operator visited. `launchSingleTop` keeps a re-tap of the current tab
    // from pushing a duplicate entry.
    val selectTab: (CryoNavTab) -> Unit = { tab ->
        val route = when (tab) {
            CryoNavTab.HOME -> Screen.Home.route
            CryoNavTab.REPORTS -> Screen.Reports.route
            CryoNavTab.ABOUT -> Screen.About.route
        }
        navController.navigate(route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {

        // ----------------------------------------------------------
        // Authentication
        // ----------------------------------------------------------

        composable(Screen.Splash.route) {
            SplashScreen(
                onFinished = {
                    // `currentOperatorId` lives in memory only, so a cold start
                    // always lands on Login. The branch stays here so persisting
                    // the session later requires no change at this call site.
                    //
                    // Must go through `createRoute()`: `Login.route` is the raw
                    // pattern "login?username={username}", so navigating to it
                    // would bind the literal string "{username}" to the argument.
                    val destination = if (container.currentOperatorId != null) {
                        Screen.Home.route
                    } else {
                        Screen.Login.createRoute()
                    }
                    navController.navigate(destination) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Login.route,
            arguments = listOf(
                navArgument(NavArgs.USERNAME) {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            LoginScreen(
                initialUsername = entry.arguments?.getString(NavArgs.USERNAME).orEmpty(),
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered = { username ->
                    navController.navigate(Screen.Login.createRoute(username)) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Goodbye.route) {
            GoodbyeScreen(
                operatorName = null,
                onFinished = onCloseApp
            )
        }

        // ----------------------------------------------------------
        // Route start and inventory
        // ----------------------------------------------------------

        composable(Screen.Home.route) {
            DashboardScreen(
                onPackageClick = { packageId ->
                    navController.navigate(Screen.Wizard.createRoute(packageId))
                },
                onOpenRecord = { deliveryId ->
                    navController.navigate(Screen.DeliveryRecorded.createRoute(deliveryId))
                },
                onScanClick = { navController.navigate(Screen.Scan.route) },
                onReportsClick = { selectTab(CryoNavTab.REPORTS) },
                onAboutClick = { selectTab(CryoNavTab.ABOUT) }
            )
        }

        // Scan is a single route with several states. The artboards `Escanear Paquete`,
        // `Ingreso Manual`, `Permiso de Cámara` and `Permiso Denegado` are the viewfinder,
        // its manual-entry sheet and its two permission dialogs, not separate screens.
        composable(Screen.Scan.route) {
            ScanScreen(
                onClose = { navController.popBackStack() },
                onPackageFound = { packageId ->
                    navController.navigate(Screen.Wizard.createRoute(packageId))
                },
                // Rule 2: an expired insumo is not walked into the wizard, because the
                // protocol refuses it at its first step. It leaves the scanner for its own
                // destination, carrying the tracking code the rejection screen resolves.
                onPackageRejected = { tracking ->
                    navController.navigate(Screen.RejectedPackage.createRoute(tracking))
                }
            )
        }

        // ----------------------------------------------------------
        // Package
        // ----------------------------------------------------------

        // Rule 2's destination. It carries the tracking code rather than a package id,
        // because the code is what the scanner legitimately knows; the screen resolves it and
        // states the rejection, and every value it prints comes from that stored package.
        composable(
            route = Screen.RejectedPackage.route,
            arguments = listOf(navArgument(NavArgs.TRACKING_ID) { type = NavType.StringType })
        ) { entry ->
            RejectedPackageScreen(
                trackingId = entry.arguments?.getString(NavArgs.TRACKING_ID).orEmpty(),
                onBack = { navController.popBackStack() },
                // A rejected insumo has no protocol left to walk, so both ways out land on
                // the route start instead of bouncing back into the camera.
                onExitToDashboard = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        // ----------------------------------------------------------
        // Delivery wizard
        // ----------------------------------------------------------

        // One destination, not eight: the current step lives in the wizard's
        // ViewModel, so the package is queried once and back walks the protocol
        // backwards instead of reloading the package at every step.
        composable(
            route = Screen.Wizard.route,
            arguments = listOf(navArgument(NavArgs.PACKAGE_ID) { type = NavType.StringType })
        ) { entry ->
            val packageId = entry.arguments?.getString(NavArgs.PACKAGE_ID).orEmpty()
            DeliveryWizardScreen(
                packageId = packageId,
                onBack = { navController.popBackStack() },
                // The wizard writes the delivery itself now, so a stored record goes straight
                // to the confirmation route instead of detouring through the standalone form.
                // It hands over the id it just wrote, which is what the confirmation reads.
                onDeliveryRecorded = { deliveryId ->
                    navController.navigate(Screen.DeliveryRecorded.createRoute(deliveryId))
                },
                // Always lands on the route start, even when the wizard was opened from
                // the scanner: a plain popBackStack would return to the camera instead.
                onExitToDashboard = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        // The delivery is already written by the time this screen appears, so there is no
        // half-finished work to return to: both exits land on the route start.
        composable(
            route = Screen.DeliveryRecorded.route,
            arguments = listOf(navArgument(NavArgs.DELIVERY_ID) { type = NavType.LongType })
        ) { entry ->
            val deliveryId = entry.arguments?.getLong(NavArgs.DELIVERY_ID) ?: 0L
            DeliveryRecordedScreen(
                deliveryId = deliveryId,
                onExitToDashboard = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        // ----------------------------------------------------------
        // Reports
        // ----------------------------------------------------------

        composable(Screen.Reports.route) {
            ReportsScreen(
                onSelectTab = selectTab,
                onOpenActa = { deliveryId ->
                    navController.navigate(Screen.DeliveryRecorded.createRoute(deliveryId))
                }
            )
        }

        composable(Screen.About.route) {
            AboutScreen(
                onSelectTab = selectTab,
                onLogout = signOut
            )
        }
    }
}
