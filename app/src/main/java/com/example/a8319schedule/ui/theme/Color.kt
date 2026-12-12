package com.example.a8319schedule.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// 以下颜色会跟随用户在「界面设置」里选的主题色和底色动态变化。
val StudioAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.accent

val StudioAccentPress: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.accentPress

val StudioAccentSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.accentSoft

val StudioBlue: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.blue

val StudioPaper: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.paper

val StudioPaper2: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.paper2

val StudioCard: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.card

val StudioInk: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.ink

val StudioInkSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.inkSoft

val StudioMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.muted

val StudioLine: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.line

val StudioLineStrong: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalStudioPalette.current.lineStrong
