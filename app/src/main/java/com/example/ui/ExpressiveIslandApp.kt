package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.screens.AppearanceFitScreen
import com.example.ui.screens.GesturesRulesScreen
import com.example.ui.screens.HomeStudioScreen
import com.example.ui.screens.IntegrationsAlertsScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.theme.ExpressiveIslandTheme

sealed class StudioRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : StudioRoute("studio_home", "Studio", Icons.Filled.Home, Icons.Outlined.Home)
    data object CardsAlerts : StudioRoute("cards_alerts", "Cards & Alerts", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive)
    data object Gestures : StudioRoute("gestures_rules", "Gestures", Icons.Filled.Gesture, Icons.Outlined.Gesture)
    data object FitStyle : StudioRoute("appearance_fit", "Fit & Style", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
}

@Composable
fun ExpressiveIslandApp(viewModel: StudioViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
    val runtime by viewModel.runtime.collectAsStateWithLifecycle()
    val readiness by viewModel.readiness.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val selectedProfileKey by viewModel.selectedProfileKey.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showDisclosure by viewModel.showAccessibilityDisclosure.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    ExpressiveIslandTheme(
        palette = settings.palette,
        themeMode = settings.themeMode
    ) {
        if (!isSettingsLoaded) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {}
        } else if (!settings.onboardingCompleted) {
            OnboardingFlowScreen(
                settings = settings,
                runtime = runtime,
                readiness = readiness,
                onSelectDesignStyle = { viewModel.setDesignStyle(it) },
                onTriggerDemo = { viewModel.coordinator.triggerInteractiveDemo(it) },
                onGesture = { viewModel.gestureExecutor.handleGesture(it) },
                onRequestAccessibility = { viewModel.requestAccessibilityPermissionFlow() },
                onOpenOverlayPermission = { viewModel.hardware.openOverlayPermissionSettings() },
                onOpenNotificationListener = { viewModel.hardware.openNotificationListenerSettings() },
                onFinish = { viewModel.completeOnboarding() },
                onQuickControl = { viewModel.coordinator.openQuickControlCard(it) }
            )
        } else {
            val navController = rememberNavController()
            val routes = remember {
                listOf(
                    StudioRoute.Home,
                    StudioRoute.CardsAlerts,
                    StudioRoute.Gestures,
                    StudioRoute.FitStyle
                )
            }
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 640.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                routes.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                routes.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = StudioRoute.Home.route,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(StudioRoute.Home.route) {
                                HomeStudioScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    runtime = runtime,
                                    readiness = readiness
                                )
                            }
                            composable(StudioRoute.CardsAlerts.route) {
                                LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }
                                IntegrationsAlertsScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    installedApps = installedApps
                                )
                            }
                            composable(StudioRoute.Gestures.route) {
                                LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }
                                GesturesRulesScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    installedApps = installedApps
                                )
                            }
                            composable(StudioRoute.FitStyle.route) {
                                LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }
                                AppearanceFitScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    selectedProfileKey = selectedProfileKey,
                                    installedApps = installedApps
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showDisclosure) {
            AccessibilityDisclosureDialog(
                onAgreeAndOpenSettings = { viewModel.acceptAccessibilityDisclosureAndOpenSettings() },
                onUseOverlayFallback = { viewModel.declineAccessibilityAndUseFallback() },
                onDismiss = { viewModel.dismissAccessibilityDisclosure() }
            )
        }
    }
}
