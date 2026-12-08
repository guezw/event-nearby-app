package ru.eventnearby.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.eventnearby.AppContainer
import ru.eventnearby.data.dto.UserDto
import ru.eventnearby.ui.navigation.Routes
import ru.eventnearby.ui.screens.events.EventsViewModel
import ru.eventnearby.ui.screens.favorites.FavoritesScreen
import ru.eventnearby.ui.screens.favorites.FavoritesViewModel
import ru.eventnearby.ui.screens.feed.FeedScreen
import ru.eventnearby.ui.screens.map.MapScreen
import ru.eventnearby.ui.screens.profile.ProfileScreen
import ru.eventnearby.ui.screens.profile.ProfileViewModel

private data class TabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    TabItem(Routes.MAP, "Карта", Icons.Default.Map),
    TabItem(Routes.FEED, "Лента", Icons.Default.List),
    TabItem(Routes.FAVORITES, "Избранное", Icons.Default.Favorite),
    TabItem(Routes.PROFILE, "Профиль", Icons.Default.Person)
)

@Composable
fun MainScaffold(
    container: AppContainer,
    currentUser: UserDto?,
    userLocation: Pair<Double, Double>?,
    locationFocusToken: Int,
    defaultRadiusKm: Double,
    mapFocus: Pair<Double, Double>?,
    mapFocusToken: Int,
    onRequestLocation: () -> Unit,
    onOpenEvent: (Int) -> Unit,
    onCreateEvent: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onUserUpdated: (UserDto) -> Unit,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()

    val eventsViewModel: EventsViewModel = viewModel(
        factory = EventsViewModel.factory(container.eventRepository)
    )

    LaunchedEffect(userLocation) {
        eventsViewModel.setUserLocation(userLocation)
    }

    LaunchedEffect(defaultRadiusKm) {
        eventsViewModel.setRadius(defaultRadiusKm)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Пришли с экрана события по кнопке «Показать на карте» —
    // переключаем вкладку на карту. Саму точку обработает MapScreen
    LaunchedEffect(mapFocusToken) {
        if (mapFocusToken > 0 && currentRoute != Routes.MAP) {
            navController.navigate(Routes.MAP) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(27.dp)
                            )
                        },
                        label = null,
                        alwaysShowLabel = false
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            NavHost(navController = navController, startDestination = Routes.MAP) {

                composable(Routes.MAP) {
                    MapScreen(
                        viewModel = eventsViewModel,
                        userLocation = userLocation,
                        locationFocusToken = locationFocusToken,
                        onOpenEvent = onOpenEvent,
                        onCreateEvent = onCreateEvent,
                        onOpenSearch = onOpenSearch,
                        onRequestLocation = onRequestLocation,
                        focusPoint = mapFocus,
                        focusToken = mapFocusToken
                    )
                }

                composable(Routes.FEED) {
                    FeedScreen(
                        viewModel = eventsViewModel,
                        onOpenEvent = onOpenEvent,
                        onOpenSearch = onOpenSearch
                    )
                }

                composable(Routes.FAVORITES) {
                    FavoritesScreen(
                        viewModel = viewModel(
                            factory = FavoritesViewModel.factory(container.eventRepository)
                        ),
                        onOpenEvent = onOpenEvent
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        user = currentUser,
                        isAdmin = container.tokenStore.isAdmin,
                        viewModel = viewModel(
                            factory = ProfileViewModel.factory(container.authRepository)
                        ),
                        onUserUpdated = onUserUpdated,
                        onOpenSettings = onOpenSettings,
                        onOpenAdmin = onOpenAdmin,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}