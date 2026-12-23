package com.skinlog.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.skinlog.app.SkinLogApp
import com.skinlog.app.ui.screens.*
import com.skinlog.app.ui.viewmodel.*

@Composable
fun SkinLogNavigation(container: SkinLogApp, app: AppViewModel) {
    // Created here so they are shared by every destination.
    val products = viewModel { ProductViewModel(container) }
    val routines = viewModel { RoutineViewModel(container) }
    val journal = viewModel { JournalViewModel(container) }
    val insights = viewModel { InsightsViewModel(container) }
    val community = viewModel { CommunityViewModel(container) }

    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { container.messages.collect { snackbar.showSnackbar(it) } }

    val tabs = listOf(
        Triple("home", "Home", Icons.Filled.Home),
        Triple("routines", "Routine", Icons.Filled.CheckCircle),
        Triple("journal", "Journal", Icons.Filled.Edit),
        Triple("products", "Products", Icons.Filled.List),
        Triple("more", "More", Icons.Filled.Menu)
    )
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    val open: (String) -> Unit = { route ->
        nav.navigate(route) {
            if (tabs.any { it.first == route }) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                restoreState = true
            }
            launchSingleTop = true
        }
    }
    val back: () -> Unit = { nav.popBackStack() }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                tabs.forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = current == route,
                        onClick = { open(route) },
                        icon = { Icon(icon, null) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            nav, startDestination = "home",
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(tween(150)) }, exitTransition = { fadeOut(tween(100)) }
        ) {
            composable("home") { HomeScreen(app, routines, journal, insights, open) }
            composable("routines") { RoutinesScreen(routines, products, insights, app) }
            composable("journal") { JournalScreen(journal, app, open) }
            composable("products") { ProductsScreen(products, open) }
            composable("more") { MoreScreen(open) }
            composable("profiles") { ProfilesScreen(app, back, open) }
            composable("profile/{id}") { ProfileEditor(app, it.arguments?.getString("id")?.toLongOrNull() ?: 0, back) }
            composable("product/{id}") { ProductEditor(products, insights, it.arguments?.getString("id")?.toLongOrNull() ?: 0, back) }
            composable("ingredients") { IngredientsScreen(app, back) }
            composable("search") { SearchScreen(app, products, back, open) }
            composable("photos") { PhotosScreen(journal, app, back) }
            composable("history") { HistoryScreen(routines, products, back) }
            composable("analytics") { AnalyticsScreen(insights, back) }
            composable("reactions") { ReactionsScreen(insights, back) }
            composable("recommendations") { RecommendationsScreen(insights, back) }
            composable("community") { CommunityScreen(app, community, back, open) }
            composable("settings") { SettingsScreen(app, back) }
        }
    }
}
