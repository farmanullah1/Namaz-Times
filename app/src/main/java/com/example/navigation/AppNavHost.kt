package com.example.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
            "adhkar" -> navController.navigate(DetailRoutes.ADHKAR) { launchSingleTop = true }
            "zakat" -> navController.navigate(DetailRoutes.ZAKAT) { launchSingleTop = true }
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

    val tabEnter = if (motion.reduced) {
        EnterTransition.None
    } else {
        fadeIn(tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing)
            )
    }
    val tabExit = if (motion.reduced) {
        ExitTransition.None
    } else {
        fadeOut(tween(motion.ms(Motion.MICRO), easing = FastOutSlowInEasing))
    }
    val detailEnter = if (motion.reduced) {
        EnterTransition.None
    } else {
        slideInHorizontally(
            animationSpec = tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing)
        ) { it / 5 } + fadeIn(tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing))
    }
    val detailExit = if (motion.reduced) {
        ExitTransition.None
    } else {
        slideOutHorizontally(
            animationSpec = tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing)
        ) { it / 5 } +
            scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(motion.ms(Motion.MICRO), easing = FastOutSlowInEasing)
            ) +
            fadeOut(tween(motion.ms(Motion.MICRO), easing = FastOutSlowInEasing))
    }
    val detailPopEnter = if (motion.reduced) {
        EnterTransition.None
    } else {
        scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing)
        ) + fadeIn(tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing))
    }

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
                onOpenMosqueList = { navController.navigate(DetailRoutes.MOSQUE_LIST) },
                widthSizeClass = widthSizeClass
            )
        }

        composable(AppDestination.MORE.route) {
            MoreScreen(
                state = state,
                viewModel = viewModel,
                onNavigateRoute = { route -> navController.navigate(route) },
                widthSizeClass = widthSizeClass
            )
        }

        composable(
            route = DetailRoutes.MOSQUE_LIST,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) {
            MosqueListScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEdit = { mosqueId -> navController.navigate(DetailRoutes.mosqueEditor(mosqueId)) },
                widthSizeClass = widthSizeClass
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
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) { entry ->
            val mosqueId = entry.arguments?.getString("mosqueId")
            MosqueEditorScreen(
                state = state,
                viewModel = viewModel,
                mosqueId = mosqueId,
                onBack = { navController.popBackStack() },
                widthSizeClass = widthSizeClass
            )
        }

        composable(
            route = DetailRoutes.HISTORY,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) {
            HistoryScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                widthSizeClass = widthSizeClass
            )
        }

        composable(
            route = DetailRoutes.CALCULATION,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) {
            AsmaUlHusnaScreen(
                state = state,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.ZAKAT,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) {
            ZakatScreen(
                state = state,
                viewModel = viewModel,
                widthSizeClass = widthSizeClass,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = DetailRoutes.BACKUP,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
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
            popEnterTransition = { detailPopEnter },
            popExitTransition = { detailExit }
        ) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = DetailRoutes.ONBOARDING,
            enterTransition = { detailEnter },
            exitTransition = { tabExit },
            popEnterTransition = { detailPopEnter },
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
