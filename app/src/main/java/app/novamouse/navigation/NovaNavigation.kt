package app.novamouse.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.novamouse.presentation.MainViewModel
import app.novamouse.presentation.MappingViewModel
import app.novamouse.presentation.editor.EditorScreen
import app.novamouse.presentation.games.GamesScreen
import app.novamouse.presentation.home.HomeScreen
import app.novamouse.presentation.profiles.ProfilesScreen
import app.novamouse.presentation.settings.SettingsScreen
import app.novamouse.presentation.tester.KeyboardTesterScreen

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Outlined.Home),
    Games("games", "Games", Icons.Outlined.SportsEsports),
    Editor("editor", "Editor", Icons.Outlined.Gamepad),
    Profiles("profiles", "Profiles", Icons.Outlined.Layers),
    Settings("settings", "Settings", Icons.Outlined.Settings),
}

@Composable
fun NovaNavigation(viewModel: MainViewModel, mapping: MappingViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    fun open(destination: Destination) {
        if (entry?.destination?.route == "tester") nav.popBackStack()
        nav.navigate(destination.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach {
                    NavigationBarItem(
                        selected = entry?.destination?.route == it.route,
                        onClick = { open(it) },
                        icon = { Icon(it.icon, null) },
                        label = { Text(it.label, maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        if (!settings.loaded) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        NavHost(
            nav, Destination.Home.route, Modifier.padding(padding),
            enterTransition = { fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 24 } },
            exitTransition = { fadeOut(tween(140)) },
        ) {
            composable(Destination.Home.route) { HomeScreen(viewModel, { nav.navigate("tester") }) { open(Destination.Editor) } }
            composable("tester") { KeyboardTesterScreen() }
            composable(Destination.Games.route) { GamesScreen(mapping) { open(Destination.Editor) } }
            composable(Destination.Editor.route) { EditorScreen(mapping) }
            composable(Destination.Profiles.route) { ProfilesScreen(mapping) { open(Destination.Editor) } }
            composable(Destination.Settings.route) { SettingsScreen(viewModel) }
        }
    }
}
