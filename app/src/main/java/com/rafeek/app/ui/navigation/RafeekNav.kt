package com.rafeek.app.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.screens.BlockerScreen
import com.rafeek.app.ui.screens.CompanionScreen
import com.rafeek.app.ui.screens.HomeScreen
import com.rafeek.app.ui.screens.InventoryScreen
import com.rafeek.app.ui.screens.JourneyScreen
import com.rafeek.app.ui.screens.PatternsAndInnerChildScreen
import com.rafeek.app.ui.screens.ProgressScreen
import com.rafeek.app.ui.screens.SettingsScreen
import com.rafeek.app.ui.screens.WaveScreen

sealed class Route(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : Route("home", "اليوم", Icons.Rounded.Home)
    data object Wave : Route("wave", "موجة", Icons.Rounded.Waves)
    data object Blocker : Route("blocker", "الحماية", Icons.Rounded.Shield)
    data object Patterns : Route("patterns", "الأنماط", Icons.Rounded.Psychology)
    data object Progress : Route("progress", "التقدم", Icons.Rounded.AutoGraph)
    data object Inventory : Route("inventory", "الجرد")
    data object Journey : Route("journey", "الرحلة")
    data object Companion : Route("companion", "الرفيق")
    data object Settings : Route("settings", "الإعدادات")
}

private val bottomTabs = listOf(Route.Home, Route.Wave, Route.Blocker, Route.Patterns, Route.Progress)

@Composable
fun RafeekRootScaffold(
    state: RafeekUiState,
    vm: RafeekViewModel,
    toastMessage: String?,
    openWaveImmediately: Boolean = false
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(toastMessage) {
        if (!toastMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toastMessage)
            vm.clearToast()
        }
    }

    LaunchedEffect(openWaveImmediately) {
        if (openWaveImmediately) {
            navController.navigate(Route.Wave.route) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                bottomTabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(Route.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(tab.icon!!, contentDescription = tab.label) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        // Instant zero-animation tab switch for maximum responsiveness and zero jank
        NavHost(
            navController = navController,
            startDestination = Route.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(Route.Home.route) {
                HomeScreen(
                    state = state,
                    vm = vm,
                    onOpenWave = { navController.navigate(Route.Wave.route) },
                    onOpenInventory = { navController.navigate(Route.Inventory.route) },
                    onOpenJourney = { navController.navigate(Route.Journey.route) },
                    onOpenCompanion = { navController.navigate(Route.Companion.route) },
                    onOpenSettings = { navController.navigate(Route.Settings.route) }
                )
            }
            composable(Route.Wave.route) { WaveScreen(state, vm) }
            composable(Route.Blocker.route) { BlockerScreen(state, vm) }
            composable(Route.Patterns.route) { PatternsAndInnerChildScreen(state, vm) }
            composable(Route.Progress.route) { ProgressScreen(state, vm) }
            composable(Route.Inventory.route) { InventoryScreen(state, vm) }
            composable(Route.Journey.route) { JourneyScreen(state, vm) }
            composable(Route.Companion.route) { CompanionScreen(state, vm) }
            composable(Route.Settings.route) { SettingsScreen(state, vm) }
        }
    }
}
