package sk.vma.pitnyrezim.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import sk.vma.pitnyrezim.PitnyRezimApp
import sk.vma.pitnyrezim.R
import sk.vma.pitnyrezim.ui.history.HistoryScreen
import sk.vma.pitnyrezim.ui.history.HistoryViewModel
import sk.vma.pitnyrezim.ui.settings.SettingsScreen
import sk.vma.pitnyrezim.ui.settings.SettingsViewModel
import sk.vma.pitnyrezim.ui.today.TodayScreen
import sk.vma.pitnyrezim.ui.today.TodayViewModel

private enum class Destination(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    Today("today", R.string.nav_today, R.drawable.ic_water_drop),
    History("history", R.string.nav_history, R.drawable.ic_history),
    Settings("settings", R.string.nav_settings, R.drawable.ic_settings),
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                        label = { Text(stringResource(destination.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Today.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Destination.Today.route) {
                val container = (LocalContext.current.applicationContext as PitnyRezimApp).container
                val viewModel: TodayViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            TodayViewModel(container.drinkRepository, container.settingsRepository, container.haptics, container.clock)
                        }
                    },
                )
                TodayScreen(viewModel)
            }
            composable(Destination.History.route) {
                val container = (LocalContext.current.applicationContext as PitnyRezimApp).container
                val viewModel: HistoryViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HistoryViewModel(container.drinkRepository, container.settingsRepository, container.clock) }
                    },
                )
                HistoryScreen(viewModel)
            }
            composable(Destination.Settings.route) {
                val container = (LocalContext.current.applicationContext as PitnyRezimApp).container
                val viewModel: SettingsViewModel = viewModel(
                    factory = viewModelFactory { initializer {  SettingsViewModel(
                            container.settingsRepository, container.drinkRepository, container.reminderScheduler,
                            container.notifier, container.clock,
                        )
                    } },
                )
                SettingsScreen(viewModel)
            }
        }
    }
}
