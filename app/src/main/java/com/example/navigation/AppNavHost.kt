package com.example.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.core.design.LocalMotion
import com.example.ui.AppViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.AsmaUlHusnaScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CalculationSettingsScreen
import com.example.ui.screens.DevotionalRoutinesScreen
import com.example.ui.screens.HijriSettingsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LocationSettingsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.MosqueEditorScreen
import com.example.ui.screens.MosqueListScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RamadanDashboardScreen
import com.example.ui.screens.ReliabilityScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.UniversalSearchScreen
import com.example.ui.screens.ZakatScreen
import kotlinx.coroutines.flow.StateFlow

fun navigateToTab(navController: NavHostController, destination: AppDestination) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route
    if (currentRoute == destination.route) {
        navController.popBackStack(destination.route, inclusive = false)
    } else {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}

internal fun safePopBackStack(navController: NavHostController) {
    val currentEntry = navController.currentBackStackEntry ?: return
    if (currentEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
        navController.previousBackStackEntry != null
    ) {
        navController.popBackStack()
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    widthSizeClass: WindowWidthSizeClass,
    viewModel: AppViewModel,
    destinationRequests: StateFlow<String?>,
    modifier: Modifier = Modifier
) {
    val navGate by viewModel.navGateState.collectAsStateWithLifecycle()
    val permissions = rememberPermissionActions(viewModel)
    val motion = LocalMotion.current
    val specs = remember(motion) { NavTransitionSpecs(motion) }

    val request by destinationRequests.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        val destination = request?.substringBefore('#') ?: return@LaunchedEffect
        when (destination) {
            "qibla" -> navigateToTab(navController, AppDestination.QIBLA)
            "quran" -> navigateToTab(navController, AppDestination.QURAN)
            "today" -> navigateToTab(navController, AppDestination.TODAY)
            "adhkar" -> navController.navigate(DetailRoutes.ADHKAR) { launchSingleTop = true }
            "zakat" -> navController.navigate(DetailRoutes.ZAKAT) { launchSingleTop = true }
            "ramadan" -> navController.navigate(DetailRoutes.RAMADAN) { launchSingleTop = true }
            "routines" -> navController.navigate(DetailRoutes.ROUTINES) { launchSingleTop = true }
        }
    }

    LaunchedEffect(navGate.loading, navGate.onboardingComplete) {
        if (!navGate.loading && !navGate.onboardingComplete) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != DetailRoutes.ONBOARDING) {
                navController.navigate(DetailRoutes.ONBOARDING) { launchSingleTop = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestination.TODAY.route,
        modifier = modifier.fillMaxSize(),
        enterTransition = { specs.tabEnter },
        exitTransition = { specs.tabExit },
        popEnterTransition = { specs.tabEnter },
        popExitTransition = { specs.tabExit }
    ) {
        composable(AppDestination.TODAY.route) {
            val state by viewModel.todayTabState.collectAsStateWithLifecycle()
            TodayScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                widthSizeClass = widthSizeClass,
                onOpenPlaces = { navigateToTab(navController, AppDestination.PLACES) },
                onOpenMosques = { navController.navigate(DetailRoutes.MOSQUE_LIST) { launchSingleTop = true } },
                onOpenQibla = { navigateToTab(navController, AppDestination.QIBLA) },
                onOpenQuran = { navigateToTab(navController, AppDestination.QURAN) },
                onOpenReliability = { navController.navigate(DetailRoutes.RELIABILITY) { launchSingleTop = true } },
                onOpenNotificationSettings = { navController.navigate(DetailRoutes.NOTIFICATION) { launchSingleTop = true } },
                onOpenHijri = { navController.navigate(DetailRoutes.HIJRI) { launchSingleTop = true } },
                onOpenTasbih = { navController.navigate(DetailRoutes.TASBIH) { launchSingleTop = true } },
                onOpenAdhkar = { navController.navigate(DetailRoutes.ADHKAR) { launchSingleTop = true } },
                onOpenNames99 = { navController.navigate(DetailRoutes.NAMES_99) { launchSingleTop = true } },
                onOpenSearch = { navController.navigate(DetailRoutes.SEARCH) { launchSingleTop = true } }
            )
        }

        composable(AppDestination.QIBLA.route) {
            val state by viewModel.qiblaTabState.collectAsStateWithLifecycle()
            QiblaScreen(state = state, permissions = permissions, widthSizeClass = widthSizeClass)
        }

        composable(AppDestination.QURAN.route) {
            val state by viewModel.quranTabState.collectAsStateWithLifecycle()
            QuranScreen(state = state, viewModel = viewModel, widthSizeClass = widthSizeClass)
        }

        composable(AppDestination.PLACES.route) {
            val state by viewModel.placesTabState.collectAsStateWithLifecycle()
            PlacesScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onOpenMosqueEditor = { mosqueId -> navController.navigate(DetailRoutes.mosqueEditor(mosqueId)) { launchSingleTop = true } },
                onOpenMosqueList = { navController.navigate(DetailRoutes.MOSQUE_LIST) { launchSingleTop = true } },
                widthSizeClass = widthSizeClass
            )
        }

        composable(AppDestination.MORE.route) {
            val state by viewModel.moreTabState.collectAsStateWithLifecycle()
            MoreScreen(
                state = state,
                viewModel = viewModel,
                onNavigateRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                widthSizeClass = widthSizeClass
            )
        }

        detailComposable(DetailRoutes.MOSQUE_LIST, specs) {
            val state by viewModel.placesTabState.collectAsStateWithLifecycle()
            MosqueListScreen(
                state = state,
                viewModel = viewModel,
                onBack = { safePopBackStack(navController) },
                onEdit = { mosqueId -> navController.navigate(DetailRoutes.mosqueEditor(mosqueId)) { launchSingleTop = true } },
                widthSizeClass = widthSizeClass
            )
        }

        detailComposable(
            route = DetailRoutes.MOSQUE_EDITOR,
            specs = specs,
            arguments = listOf(
                navArgument("mosqueId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val mosqueId = entry.arguments?.getString("mosqueId")
            val state by viewModel.placesTabState.collectAsStateWithLifecycle()
            MosqueEditorScreen(
                state = state,
                viewModel = viewModel,
                mosqueId = mosqueId,
                onBack = { safePopBackStack(navController) },
                widthSizeClass = widthSizeClass
            )
        }

        detailComposable(DetailRoutes.HISTORY, specs) {
            val state by viewModel.historyTabState.collectAsStateWithLifecycle()
            HistoryScreen(
                state = state,
                viewModel = viewModel,
                onBack = { safePopBackStack(navController) },
                widthSizeClass = widthSizeClass
            )
        }

        detailComposable(DetailRoutes.CALCULATION, specs) {
            val state by viewModel.prayerSettingsDetailState.collectAsStateWithLifecycle()
            CalculationSettingsScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.NOTIFICATION, specs) {
            val state by viewModel.systemDetailState.collectAsStateWithLifecycle()
            NotificationSettingsScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.HIJRI, specs) {
            val state by viewModel.prayerSettingsDetailState.collectAsStateWithLifecycle()
            HijriSettingsScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.LOCATION, specs) {
            val state by viewModel.prayerSettingsDetailState.collectAsStateWithLifecycle()
            LocationSettingsScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.RELIABILITY, specs) {
            val state by viewModel.systemDetailState.collectAsStateWithLifecycle()
            ReliabilityScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.TASBIH, specs) {
            val state by viewModel.devotionalDetailState.collectAsStateWithLifecycle()
            TasbihScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.ADHKAR, specs) {
            val state by viewModel.devotionalDetailState.collectAsStateWithLifecycle()
            AdhkarScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.NAMES_99, specs) {
            val state by viewModel.devotionalDetailState.collectAsStateWithLifecycle()
            AsmaUlHusnaScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.ZAKAT, specs) {
            val state by viewModel.zakatTabState.collectAsStateWithLifecycle()
            ZakatScreen(
                state = state,
                viewModel = viewModel,
                widthSizeClass = widthSizeClass,
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.BACKUP, specs) {
            val state by viewModel.systemDetailState.collectAsStateWithLifecycle()
            BackupScreen(
                state = state,
                viewModel = viewModel,
                onOpenPrivacy = { navController.navigate(DetailRoutes.PRIVACY) { launchSingleTop = true } },
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.PRIVACY, specs) {
            val state by viewModel.systemDetailState.collectAsStateWithLifecycle()
            PrivacySettingsScreen(
                state = state,
                viewModel = viewModel,
                onOpenBackup = { navController.navigate(DetailRoutes.BACKUP) { launchSingleTop = true } },
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.APPEARANCE, specs) {
            val state by viewModel.systemDetailState.collectAsStateWithLifecycle()
            AppearanceScreen(state = state, viewModel = viewModel, onBack = { safePopBackStack(navController) })
        }

        detailComposable(DetailRoutes.ABOUT, specs) {
            AboutScreen(onBack = { safePopBackStack(navController) })
        }

        composable(DetailRoutes.ONBOARDING) {
            val state by viewModel.searchOnboardingState.collectAsStateWithLifecycle()
            OnboardingScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onFinish = {
                    if (navController.currentBackStackEntry?.destination?.route == DetailRoutes.ONBOARDING) {
                        navController.popBackStack(AppDestination.TODAY.route, inclusive = false)
                    }
                }
            )
        }

        detailComposable(DetailRoutes.SEARCH, specs) {
            val state by viewModel.searchOnboardingState.collectAsStateWithLifecycle()
            UniversalSearchScreen(
                state = state,
                viewModel = viewModel,
                onBack = { safePopBackStack(navController) },
                onOpenTabRoute = { route ->
                    val dest = AppDestination.fromRoute(route) ?: AppDestination.TODAY
                    navigateToTab(navController, dest)
                },
                onOpenDetailRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                onEditMosque = { mosqueId -> navController.navigate(DetailRoutes.mosqueEditor(mosqueId)) { launchSingleTop = true } }
            )
        }

        detailComposable(DetailRoutes.RAMADAN, specs) {
            val state by viewModel.devotionalDetailState.collectAsStateWithLifecycle()
            RamadanDashboardScreen(
                state = state,
                viewModel = viewModel,
                onBack = { safePopBackStack(navController) }
            )
        }

        detailComposable(DetailRoutes.ROUTINES, specs) {
            val state by viewModel.devotionalDetailState.collectAsStateWithLifecycle()
            DevotionalRoutinesScreen(
                state = state,
                viewModel = viewModel,
                onBack = { safePopBackStack(navController) }
            )
        }
    }
}
