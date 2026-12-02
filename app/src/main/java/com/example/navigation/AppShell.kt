package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.design.GlassBackground
import com.example.core.design.GlassSnackbar
import com.example.ui.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

val LocalContentPadding = compositionLocalOf { PaddingValues(0.dp) }

@Composable
fun AppShell(
    widthSizeClass: WindowWidthSizeClass,
    viewModel: AppViewModel,
    destinationRequests: StateFlow<String?>
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.TODAY.route
    val currentDestination = AppDestination.fromRoute(currentRoute) ?: AppDestination.TODAY

    val shell by viewModel.shellState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(shell.snackbarEvent?.id) {
        val event = shell.snackbarEvent ?: return@LaunchedEffect
        val autoDismissJob = launch {
            delay(6_000L)
            snackbarHostState.currentSnackbarData?.dismiss()
        }
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
            duration = SnackbarDuration.Indefinite
        )
        autoDismissJob.cancel()
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.triggerUndo(event)
        }
        viewModel.clearMessage()
    }

    val topLevelRoutes = remember { AppDestination.entries.map { it.route }.toSet() }
    val isTopLevel = currentRoute in topLevelRoutes
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val showBottomBar = isTopLevel && !useRail && !imeVisible
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val contentPadding = PaddingValues(
        bottom = if (showBottomBar) BottomBarHeight + BottomBarOuterMargin * 2 + navigationInset + 16.dp
        else navigationInset + 20.dp
    )

    GlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (showBottomBar) BottomBarHeight + BottomBarOuterMargin * 2 + navigationInset + 10.dp
                        else navigationInset + 10.dp
                    )
                ) { data ->
                    GlassSnackbar(
                        data = data,
                        isError = shell.snackbarEvent?.isError == true
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    GlassBottomBar(
                        destinations = AppDestination.entries,
                        current = currentDestination,
                        attentionDestinations = shell.destinationsNeedingAttention,
                        onSelect = { navigateToTab(navController, it) }
                    )
                }
            }
        ) { _ ->
            Row(Modifier.fillMaxSize()) {
                if (useRail && isTopLevel) {
                    GlassNavigationRail(
                        destinations = AppDestination.entries,
                        current = currentDestination,
                        attentionDestinations = shell.destinationsNeedingAttention,
                        onSelect = { navigateToTab(navController, it) }
                    )
                }
                CompositionLocalProvider(LocalContentPadding provides contentPadding) {
                    val maxContentWidth = if (widthSizeClass == WindowWidthSizeClass.Compact) 840.dp else 1080.dp
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.widthIn(max = maxContentWidth).fillMaxSize()) {
                            AppNavHost(
                                navController = navController,
                                widthSizeClass = widthSizeClass,
                                viewModel = viewModel,
                                destinationRequests = destinationRequests
                            )
                        }
                    }
                }
            }
        }
    }
}
