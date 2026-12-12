package com.example.a8319schedule.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object AppMotion {
    const val QuickDuration = 180
    const val MediumDuration = 260
    const val EnterDuration = 320
    const val ExitDuration = 280
    const val SlowDuration = 400

    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val Standard = FastOutSlowInEasing

    fun <T> quick(): TweenSpec<T> = tween(QuickDuration, easing = Standard)
    fun <T> medium(): TweenSpec<T> = tween(MediumDuration, easing = Standard)
    fun <T> enter(): TweenSpec<T> = tween(EnterDuration, easing = EmphasizedDecelerate)
    fun <T> exit(): TweenSpec<T> = tween(ExitDuration, easing = EmphasizedAccelerate)
    fun <T> slow(): TweenSpec<T> = tween(SlowDuration, easing = EmphasizedDecelerate)

    val pageEnter: EnterTransition = slideInHorizontally(
        animationSpec = tween(EnterDuration, easing = EmphasizedDecelerate)
    ) { it }

    val pageExit: ExitTransition = slideOutHorizontally(
        animationSpec = tween(ExitDuration, easing = EmphasizedAccelerate)
    ) { it }

    val pressSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val selectSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    val stretchSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.6f,
        stiffness = 500f
    )

    val selectDpSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    val dialogSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
