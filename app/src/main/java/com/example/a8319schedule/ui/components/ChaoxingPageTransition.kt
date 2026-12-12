package com.example.a8319schedule.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import com.example.a8319schedule.ui.theme.AppMotion
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex

@Composable
fun ChaoxingPageTransition(
    visible: Boolean,
    zIndex: Float,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = AppMotion.pageEnter,
        exit = ExitTransition.None,
        modifier = Modifier.zIndex(zIndex),
        content = { content() }
    )
}
