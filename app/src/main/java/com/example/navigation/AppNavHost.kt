package com.example.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.core.design.LocalMotion
import com.example.core.design.Motion
import com.example.ui.AppViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.AsmaUlHusnaScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CalculationSettingsScreen
import com.example.ui.screens.HijriSettingsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LocationSettingsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.MosqueEditorScreen
import com.example.ui.screens.MosqueListScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.ReliabilityScreen
import com.example.ui.screens.TasbihScreen
import com.example.ui.screens.TodayScreen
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

@Composable
fun AppNavHost(
    navController: NavHostController,
    widthSizeClass: WindowWidthSizeClass,
    viewModel: AppViewModel,
    destinationRequests: StateFlow<String?>,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissions = rememberPermissionActions(viewModel)
    val motion = LocalMotion.current

    val request by destinationRequests.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        val destination = request?.substringBefore('#') ?: return@LaunchedEffect
        when (destination) {
            "qibla" -> navigateToTab(navController, AppDestination.QIBLA)
            "quran" -> navigateToTab(navController, AppDestination.QURAN)
            "today" -> navigateToTab(navController, AppDestination.TODAY)
        }
    }

    LaunchedEffect(state.loading, state.settings.onboardingComplete) {
        if (!state.loading && !state.settings.onboardingComplete) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != DetailRoutes.ONBOARDING) {
                navController.navigate(DetailRoutes.ONBOARDING) {
                    launchSingleTop = true
                }
            }
        }
    }

    val tabEnter = if (motion.reduced) EnterTransition.None else fadeIn(tween(motion.ms(Motion.ELEMENT)))
    val tabExit = if (motion.reduced) ExitTransition.None else fadeOut(tween(motion.ms(Motion.MICRO)))
    val detailEnter = if (motion.reduced) EnterTransition.None
    else slideInHorizontally(tween(motion.ms(Motion.SCREEN))) { it / 6 } + fadeIn(tween(motion.ms(Motion.SCREEN)))
    val detailExit = if (motion.reduced) ExitTransition.None
    else slideOutHorizontally(tween(motion.ms(Motion.SCREEN))) { it / 6 } + fadeOut(tween(motion.ms(Motion.MICRO)))

    NavHost(
        navController = navController,
        startDestination = AppDestination.TODAY.route,
        modifier = modifier.fillMaxSize(),
        enterTransition = { tabEnter },
        exitTransition = { tabExit },
        popEnterTransition = { tabEnter },
        popExitTransition = { tabExit }
    ) {
        composable(AppDestination.TODAY.route) {
            TodayScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                widthSizeClass = widthSizeClass,
                onOpenPlaces = { navigateToTab(navController, AppDestination.PLACES) },
                onOpenMosques = { navController.navigate(DetailRoutes.MOSQUE_LIST) },
                onOpenQibla = { navigateToTab(navController, AppDestination.QIBLA) },
                onOpenQuran = { navigateToTab(navController, AppDestination.QURAN) },
                onOpenReliability = { navController.navigate(DetailRoutes.RELIABILITY) },
                onOpenNotificationSettings = { navController.navigate(DetailRoutes.NOTIFICATION) },
                onOpenHijri = { navController.navigate(DetailRoutes.HIJRI) },
                onOpenTasbih = { navController.navigate(DetailRoutes.TASBIH) },
                onOpenAdhkar = { navController.navigate(DetailRoutes.ADHKAR) },
                onOpenNames99 = { navController.navigate(DetailRoutes.NAMES_99) }
            )
        }

        composable(AppDestination.QIBLA.route) {
            QiblaScreen(
                state = state,
                permissions = permissions,
                widthSizeClass = widthSizeClass
            )
        }

        composable(AppDestination.QURAN.route) {
            QuranScreen(
                state = state,
                viewModel = viewModel,
                widthSizeClass = widthSizeClass
            )
        }

        composable(AppDestination.PLACES.route) {
            PlacesScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onOpenMosqueEditor = { mosqueId ->
                    navController.navigate(DetailRoutes.mosqueEditor(mosqueId))
                },
                onOpenMosqueList = { navController.navigate(DetailRoutes.MOSQUE_LIST) }
            )
        }

        composable(AppDestination.MORE.route) {
            MoreScreen(
                state = state,
                viewModel = viewModel,
                onNavigateRoute = { route -> navController.navigate(route) }
            )
        }

        composable(
            route = DetailRoutes.MOSQUE_LIST,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            MosqueListScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEdit = { mosqueId -> navController.navigate(DetailRoutes.mosqueEditor(mosqueId)) }
            )
        }

        composable(
            route = DetailRoutes.MOSQUE_EDITOR,
            arguments = listOf(
                navArgument("mosqueId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) { entry ->
            val mosqueId = entry.arguments?.getString("mosqueId")
            MosqueEditorScreen(
                state = state,
                viewModel = viewModel,
                mosqueId = mosqueId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.HISTORY,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            HistoryScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.CALCULATION,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            CalculationSettingsScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.NOTIFICATION,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            NotificationSettingsScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.HIJRI,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            HijriSettingsScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.LOCATION,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            LocationSettingsScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.RELIABILITY,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            ReliabilityScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.TASBIH,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            TasbihScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.ADHKAR,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            AdhkarScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.NAMES_99,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            AsmaUlHusnaScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.BACKUP,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            BackupScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.APPEARANCE,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            AppearanceScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.ABOUT,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = DetailRoutes.ONBOARDING,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { tabEnter },
            popExitTransition = { detailExit }
        ) {
            OnboardingScreen(
                state = state,
                viewModel = viewModel,
                permissions = permissions,
                onFinish = {
                    navController.popBackStack(AppDestination.TODAY.route, inclusive = false)
                }
            )
        }
    }
}
