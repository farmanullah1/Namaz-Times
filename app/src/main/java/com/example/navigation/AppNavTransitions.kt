package com.example.navigation

import androidx.compose.animation.AnimatedContentScope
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
import androidx.compose.runtime.Composable
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.core.design.Motion

internal class NavTransitionSpecs(motion: Motion) {
    val tabEnter: EnterTransition = if (motion.reduced) {
        EnterTransition.None
    } else {
        fadeIn(tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing)
            )
    }

    val tabExit: ExitTransition = if (motion.reduced) {
        ExitTransition.None
    } else {
        fadeOut(tween(motion.ms(Motion.MICRO), easing = FastOutSlowInEasing))
    }

    val detailEnter: EnterTransition = if (motion.reduced) {
        EnterTransition.None
    } else {
        slideInHorizontally(
            animationSpec = tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing)
        ) { it / 5 } + fadeIn(tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing))
    }

    val detailExit: ExitTransition = if (motion.reduced) {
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

    val detailPopEnter: EnterTransition = if (motion.reduced) {
        EnterTransition.None
    } else {
        scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(motion.ms(Motion.SCREEN), easing = FastOutSlowInEasing)
        ) + fadeIn(tween(motion.ms(Motion.ELEMENT), easing = FastOutSlowInEasing))
    }
}

internal fun NavGraphBuilder.detailComposable(
    route: String,
    specs: NavTransitionSpecs,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = arguments,
        enterTransition = { specs.detailEnter },
        exitTransition = { specs.tabExit },
        popEnterTransition = { specs.detailPopEnter },
        popExitTransition = { specs.detailExit },
        content = content
    )
}
