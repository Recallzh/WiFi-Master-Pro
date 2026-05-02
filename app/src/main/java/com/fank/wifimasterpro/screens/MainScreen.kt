package com.fank.wifimasterpro.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "仪表盘", Icons.Default.WifiTethering)
    object Tools : BottomNavItem("tools", "功能", Icons.Default.Build)
    object Analysis : BottomNavItem("analysis", "信道", Icons.Default.Analytics)
    object Settings : BottomNavItem("settings", "设置", Icons.Default.Settings)
}

@Composable
// 👇 关键修改 1：在这里接收 MainActivity 传过来的 settingsViewModel
fun MainScreen(settingsViewModel: SettingsViewModel) {
    val navController = rememberNavController()
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Tools,
        BottomNavItem.Analysis,
        BottomNavItem.Settings
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                items.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState =true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(BottomNavItem.Home.route) { HomeScreen() }
            composable(BottomNavItem.Tools.route) { ToolsScreen(navController) }
            composable(BottomNavItem.Analysis.route) { AnalysisScreen() }// 👇 关键修改 2：把 settingsViewModel 继续接力传给 SettingsScreen
            composable(BottomNavItem.Settings.route) {
                SettingsScreen(navController, settingsViewModel)
            }

            composable("history") { HistoryScreen(navController) }
            composable("ping_tool") { PingScreen(navController) }
        }
    }
}