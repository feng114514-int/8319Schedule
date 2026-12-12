package com.example.a8319schedule.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme as m3LightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun _8319ScheduleTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    AppThemeManager.init(context)
    val settings by AppThemeManager.settings.collectAsState()
    val palette = remember(settings.accent, settings.background) {
        studioPalette(settings.background, Color(settings.accent))
    }
    val onAccent = readableOnAccent(palette.accent)

    val colors = lightColorScheme().copy(
        primary = palette.accent,
        onPrimary = onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accentPress,
        secondary = palette.blue,
        onSecondary = Color.White,
        background = palette.paper.copy(alpha = 0.38f),
        onBackground = palette.ink,
        surface = palette.card.copy(alpha = 0.38f),
        onSurface = palette.ink,
        outline = palette.lineStrong
    )

    val m3Colors = m3LightColorScheme(
        primary = palette.accent,
        onPrimary = onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accentPress,
        secondary = palette.blue,
        onSecondary = Color.White,
        background = palette.paper.copy(alpha = 0.38f),
        onBackground = palette.ink,
        surface = palette.card.copy(alpha = 0.38f),
        onSurface = palette.ink,
        surfaceVariant = palette.paper2.copy(alpha = 0.28f),
        onSurfaceVariant = palette.inkSoft,
        outline = palette.lineStrong
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }

    CompositionLocalProvider(LocalStudioPalette provides palette) {
        MiuixTheme(
            colors = colors,
            content = {
                MaterialTheme(
                    colorScheme = m3Colors,
                    typography = Typography,
                    content = content
                )
            }
        )
    }
}
