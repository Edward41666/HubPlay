package com.anon.hubplay.ui

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun HubApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == "home" || currentRoute == "library" ||
        currentRoute == "catalog" || currentRoute == "officials"

    fun openEntry(entry: com.anon.hubplay.library.LibraryEntry) {
        if (entry.isGroup) {
            navController.navigate("detail/${Uri.encode(entry.title)}/${entry.category.name}")
        } else {
            context.openEntryItem(entry.primaryItem)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = {
                            navController.navigate("home") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Início") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "library",
                        onClick = {
                            navController.navigate("library") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                        label = { Text("Biblioteca") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "catalog",
                        onClick = {
                            navController.navigate("catalog") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Explorar") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "officials",
                        onClick = {
                            navController.navigate("officials") {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.LiveTv, contentDescription = null) },
                        label = { Text("Oficiais") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    onOpenEntry = { entry -> openEntry(entry) },
                    onOpenItem = { item -> context.openEntryItem(item) },
                    onGoLibrary = {
                        navController.navigate("library") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onGoCatalog = {
                        navController.navigate("catalog") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("library") {
                LibraryScreen(onOpenEntry = { entry -> openEntry(entry) })
            }
            composable("catalog") {
                CatalogScreen(
                    onPlayUrl = { url, title, subtitle ->
                        context.openRemotePlayer(url, title, subtitle)
                    },
                    onOpenWeb = { url, title ->
                        context.openOfficial(url, title)
                    },
                    onGoLibrary = {
                        navController.navigate("library") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("officials") {
                OfficialsScreen()
            }
            composable(
                route = "detail/{group}/{category}",
                arguments = listOf(
                    navArgument("group") { type = NavType.StringType },
                    navArgument("category") { type = NavType.StringType }
                )
            ) { entry ->
                val group = entry.arguments?.getString("group").orEmpty()
                val category = entry.arguments?.getString("category").orEmpty()
                DetailScreen(
                    groupTitle = group,
                    categoryName = category,
                    onBack = { navController.popBackStack() },
                    onPlay = { mediaId -> context.openPlayer(mediaId) }
                )
            }
        }
    }
}
