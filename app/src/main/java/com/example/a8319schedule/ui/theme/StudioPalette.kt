package com.example.a8319schedule.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

enum class AppBackground {
    WARM,
    GRAY,
    WHITE
}

/**
 * 全局界面调色板。底色由用户选择，主题色（accent）可自定义，
 * 其它中性色跟随底色自动匹配。
 */
data class StudioPalette(
    val accent: Color,
    val accentPress: Color,
    val accentSoft: Color,
    val blue: Color,
    val paper: Color,
    val paper2: Color,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val muted: Color,
    val line: Color,
    val lineStrong: Color
)

val LocalStudioPalette = staticCompositionLocalOf {
    studioPalette(AppBackground.WARM, Color(0xFFE54728))
}

fun studioPalette(background: AppBackground, accent: Color): StudioPalette {
    val neutral = when (background) {
        AppBackground.WARM -> StudioPalette(
            accent = accent,
            accentPress = Color(0xFF000000),
            accentSoft = Color(0xFF000000),
            blue = Color(0xFF286CAB),
            paper = Color(0xFFF8F4EF),
            paper2 = Color(0xFFF1EBE3),
            card = Color(0xFFFEFBF8),
            ink = Color(0xFF281E17),
            inkSoft = Color(0xFF594D46),
            muted = Color(0xFF7E766F),
            line = Color(0xFFDBD6D1),
            lineStrong = Color(0xFFBEB8B3)
        )
        AppBackground.GRAY -> StudioPalette(
            accent = accent,
            accentPress = Color(0xFF000000),
            accentSoft = Color(0xFF000000),
            blue = Color(0xFF286CAB),
            paper = Color(0xFFF2F3F5),
            paper2 = Color(0xFFE8EAED),
            card = Color(0xFFFFFFFF),
            ink = Color(0xFF1F2328),
            inkSoft = Color(0xFF4B5563),
            muted = Color(0xFF6B7280),
            line = Color(0xFFDDE1E6),
            lineStrong = Color(0xFFC4C9D0)
        )
        AppBackground.WHITE -> StudioPalette(
            accent = accent,
            accentPress = Color(0xFF000000),
            accentSoft = Color(0xFF000000),
            blue = Color(0xFF286CAB),
            paper = Color(0xFFFFFFFF),
            paper2 = Color(0xFFF5F6F7),
            card = Color(0xFFFFFFFF),
            ink = Color(0xFF17181A),
            inkSoft = Color(0xFF4A4D52),
            muted = Color(0xFF7A7E85),
            line = Color(0xFFE7E8EA),
            lineStrong = Color(0xFFCFD2D6)
        )
    }
    return neutral.copy(
        accent = accent,
        accentPress = darken(accent, 0.18f),
        accentSoft = accent.copy(alpha = 0.10f).compositeOver(neutral.card)
    )
}

fun readableOnAccent(accent: Color): Color {
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance > 0.62f) Color(0xFF1F1A17) else Color.White
}

fun darken(color: Color, ratio: Float): Color {
    val r = (color.red * (1f - ratio)).coerceIn(0f, 1f)
    val g = (color.green * (1f - ratio)).coerceIn(0f, 1f)
    val b = (color.blue * (1f - ratio)).coerceIn(0f, 1f)
    return Color(r, g, b, color.alpha)
}

fun lighten(color: Color, ratio: Float): Color {
    fun mix(c: Float) = (c + (1f - c) * ratio).coerceIn(0f, 1f)
    return Color(mix(color.red), mix(color.green), mix(color.blue), color.alpha)
}
