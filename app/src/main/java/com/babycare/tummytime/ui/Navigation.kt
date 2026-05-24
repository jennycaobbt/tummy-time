package com.babycare.tummytime.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.babycare.tummytime.ui.screens.CaretakersScreen
import com.babycare.tummytime.ui.screens.HistoryScreen
import com.babycare.tummytime.ui.screens.HomeScreen
import com.babycare.tummytime.ui.screens.SettingsScreen
import com.babycare.tummytime.ui.screens.TimerScreen
import com.babycare.tummytime.viewmodel.MainViewModel

private data class TopDest(val route: String, val label: String, val icon: ImageVector)

private val topDests = listOf(
    TopDest("home", "Home", Icons.Filled.Home),
    TopDest("history", "History", Icons.Filled.History),
    TopDest("caretakers", "Family", Icons.Filled.People),
    TopDest("settings", "Quota", Icons.Filled.Settings)
)

@Composable
fun Navigation(vm: MainViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = current in topDests.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    topDests.forEach { dest ->
                        val selected = backStack?.destination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                nav.navigate(dest.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") { HomeScreen(vm, onStart = { nav.navigate("timer") }) }
            composable("timer") { TimerScreen(vm, onExit = { nav.popBackStack() }) }
            composable("history") { HistoryScreen(vm) }
            composable("caretakers") { CaretakersScreen(vm) }
            composable("settings") { SettingsScreen(vm) }
        }
    }
}
