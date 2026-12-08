package ru.eventnearby.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import ru.eventnearby.AppContainer
import ru.eventnearby.data.dto.UserDto
import ru.eventnearby.data.local.ThemeMode
import ru.eventnearby.ui.navigation.Routes
import ru.eventnearby.ui.screens.admin.AdminScreen
import ru.eventnearby.ui.screens.admin.AdminViewModel
import ru.eventnearby.ui.screens.create.CreateEventScreen
import ru.eventnearby.ui.screens.create.CreateEventViewModel
import ru.eventnearby.ui.screens.event.EventDetailsScreen
import ru.eventnearby.ui.screens.event.EventDetailsViewModel
import ru.eventnearby.ui.screens.login.LoginScreen
import ru.eventnearby.ui.screens.login.LoginViewModel
import ru.eventnearby.ui.screens.main.MainScaffold
import ru.eventnearby.ui.screens.picker.LocationPickerScreen
import ru.eventnearby.ui.screens.search.SearchScreen
import ru.eventnearby.ui.screens.search.SearchViewModel
import ru.eventnearby.ui.screens.settings.SettingsScreen
import ru.eventnearby.ui.theme.EventNearbyTheme

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
fun EventNearbyRoot(container: AppContainer) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var startRoute by remember { mutableStateOf<String?>(null) }
    var currentUser by remember { mutableStateOf<UserDto?>(null) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var locationFocus by remember { mutableIntStateOf(0) }
    var pickedLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var radiusKm by remember { mutableStateOf(5f) }

    // Точка, на которую надо навести карту, и счётчик —
    // чтобы повторное нажатие на то же событие снова её центрировало
    var mapFocus by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var mapFocusToken by remember { mutableIntStateOf(0) }

    fun fetchLocation() {
        scope.launch {
            val location = container.locationProvider.current()
            if (location != null) {
                userLocation = location
                locationFocus += 1
            } else {
                Toast.makeText(
                    context,
                    "Не удалось определить местоположение. Задайте точку в эмуляторе.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) fetchLocation()
    }

    fun requestLocation() {
        if (!container.locationProvider.hasPermission()) {
            permissionLauncher.launch(LOCATION_PERMISSIONS)
            return
        }
        fetchLocation()
    }

    val logout: () -> Unit = {
        scope.launch {
            container.authRepository.logout()
            currentUser = null
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    LaunchedEffect(Unit) {
        container.settingsStore.load()
        themeMode = container.settingsStore.themeMode
        radiusKm = container.settingsStore.radiusKm

        container.tokenStore.load()

        if (container.tokenStore.cachedToken != null) {
            container.authRepository.me()
                .onSuccess {
                    currentUser = it
                    startRoute = Routes.MAIN
                }
                .onFailure {
                    container.authRepository.logout()
                    startRoute = Routes.LOGIN
                }
        } else {
            startRoute = Routes.LOGIN
        }

        userLocation = container.locationProvider.lastKnown()
    }

    EventNearbyTheme(themeMode = themeMode) {
        val route = startRoute

        if (route == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            NavHost(navController = navController, startDestination = route) {

                composable(Routes.LOGIN) {
                    LoginScreen(
                        viewModel = viewModel(
                            factory = LoginViewModel.factory(container.authRepository)
                        ),
                        onLoggedIn = { user ->
                            currentUser = user
                            navController.navigate(Routes.MAIN) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                            requestLocation()
                        }
                    )
                }

                composable(Routes.MAIN) {
                    MainScaffold(
                        container = container,
                        currentUser = currentUser,
                        userLocation = userLocation,
                        locationFocusToken = locationFocus,
                        defaultRadiusKm = radiusKm.toDouble(),
                        mapFocus = mapFocus,
                        mapFocusToken = mapFocusToken,
                        onRequestLocation = { requestLocation() },
                        onOpenEvent = { id -> navController.navigate(Routes.eventDetails(id)) },
                        onCreateEvent = {
                            pickedLocation = null
                            navController.navigate(Routes.CREATE_EVENT)
                        },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                        onUserUpdated = { currentUser = it },
                        onLogout = logout
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        themeMode = themeMode,
                        radiusKm = radiusKm,
                        onThemeChange = { mode ->
                            themeMode = mode
                            scope.launch { container.settingsStore.setThemeMode(mode) }
                        },
                        onRadiusChange = { km ->
                            radiusKm = km
                            scope.launch { container.settingsStore.setRadiusKm(km) }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.ADMIN) {
                    AdminScreen(
                        viewModel = viewModel(
                            factory = AdminViewModel.factory(container.eventRepository)
                        ),
                        onOpenEvent = { id -> navController.navigate(Routes.eventDetails(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.CREATE_EVENT) {
                    CreateEventScreen(
                        viewModel = viewModel(
                            factory = CreateEventViewModel.factory(container.eventRepository)
                        ),
                        locationProvider = container.locationProvider,
                        pickedLocation = pickedLocation,
                        onPickOnMap = { navController.navigate(Routes.PICK_LOCATION) },
                        onBack = { navController.popBackStack() },
                        onCreated = { id ->
                            pickedLocation = null
                            navController.popBackStack()
                            navController.navigate(Routes.eventDetails(id))
                        }
                    )
                }

                composable(Routes.PICK_LOCATION) {
                    LocationPickerScreen(
                        initial = pickedLocation ?: userLocation,
                        onBack = { navController.popBackStack() },
                        onConfirm = { lat, lon ->
                            pickedLocation = lat to lon
                            navController.popBackStack()
                        }
                    )
                }

                composable(
                    route = Routes.EVENT_DETAILS_PATTERN,
                    arguments = listOf(navArgument("eventId") { type = NavType.IntType })
                ) { entry ->
                    val eventId = entry.arguments?.getInt("eventId") ?: return@composable
                    EventDetailsScreen(
                        viewModel = viewModel(
                            factory = EventDetailsViewModel.factory(
                                container.eventRepository, eventId
                            )
                        ),
                        currentUserId = currentUser?.id,
                        isAdmin = container.tokenStore.isAdmin,
                        onHideEvent = { reason ->
                            scope.launch {
                                container.eventRepository
                                    .updateEventStatus(eventId, "HIDDEN", reason)
                                    .onSuccess { navController.popBackStack() }
                                    .onFailure { e ->
                                        Toast.makeText(
                                            context,
                                            e.message ?: "Не удалось скрыть событие",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        },
                        onShowOnMap = { lat, lon ->
                            mapFocus = lat to lon
                            mapFocusToken += 1
                            // снимаем экран события и всё, что под ним
                            // (поиск, модерацию) — остаёмся на вкладках
                            navController.popBackStack(Routes.MAIN, inclusive = false)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        viewModel = viewModel(
                            factory = SearchViewModel.factory(container.eventRepository)
                        ),
                        onOpenEvent = { id -> navController.navigate(Routes.eventDetails(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}