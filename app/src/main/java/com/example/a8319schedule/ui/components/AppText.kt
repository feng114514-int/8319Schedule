package com.example.a8319schedule.ui.components

import android.os.Build
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.readableOnAccent

enum class AppTextTone {
    Inherit,
    Primary,
    Secondary,
    Muted,
    Accent,
    OnAccent,
    Error
}

val LocalAdaptiveTextEnabled = staticCompositionLocalOf { true }

@Composable
fun rememberAdaptiveTextTransition(key: Any?, durationMillis: Int): Boolean {
    var transitioning by remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        transitioning = true
        delay(durationMillis.toLong())
        transitioning = false
    }
    return transitioning
}

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
    tone: AppTextTone = AppTextTone.Inherit
) {
    AppText(
        text = AnnotatedString(text),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
        tone = tone
    )
}

@Composable
fun AppText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = mapOf(),
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
    tone: AppTextTone = AppTextTone.Inherit
) {
    val adaptive = LocalAdaptiveTextEnabled.current && (
        tone.isAdaptiveTone() ||
            (tone == AppTextTone.Inherit && color.isNeutralInkColor())
        )
    Text(
        text = text,
        modifier = if (adaptive) modifier.adaptiveTextContrast() else modifier,
        color = if (adaptive) {
            // 阈值源略低于纯白，让 50% 灰落到黑字，而不是白字
            Color(
                red = 0.98f,
                green = 0.98f,
                blue = 0.98f,
                alpha = if (color == Color.Unspecified) 1f else color.alpha
            )
        } else {
            resolveTextColor(color, tone)
        },
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineContent,
        onTextLayout = onTextLayout ?: {},
        style = style
    )
}

@Composable
private fun resolveTextColor(color: Color, tone: AppTextTone): Color {
    if (color != Color.Unspecified) return color
    return when (tone) {
        AppTextTone.Inherit -> Color.Unspecified
        AppTextTone.Primary -> StudioInk
        AppTextTone.Secondary -> StudioInkSoft
        AppTextTone.Muted -> StudioMuted
        AppTextTone.Accent -> StudioAccent
        AppTextTone.OnAccent -> readableOnAccent(StudioAccent)
        AppTextTone.Error -> MaterialTheme.colorScheme.error
    }
}

private fun AppTextTone.isAdaptiveTone(): Boolean {
    return this == AppTextTone.Primary ||
        this == AppTextTone.Secondary ||
        this == AppTextTone.Muted
}

@Composable
private fun Color.isNeutralInkColor(): Boolean {
    if (this == Color.Unspecified) return false
    fun sameRgb(a: Color, b: Color): Boolean {
        return a.red == b.red && a.green == b.green && a.blue == b.blue
    }
    val scheme = MaterialTheme.colorScheme
    return sameRgb(this, StudioInk) ||
        sameRgb(this, StudioInkSoft) ||
        sameRgb(this, StudioMuted) ||
        sameRgb(this, scheme.onSurface) ||
        sameRgb(this, scheme.onSurfaceVariant)
}

@Composable
private fun Modifier.adaptiveTextContrast(): Modifier {
    val paint = remember { Paint() }
    // Difference 反色后，中灰仍是中灰。Overlay 把 >=50% 的部分推到纯白，
    // 再用 ColorBurn(黑) 二分，确保任何背景上的文字都落到黑或白。
    val blackFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return this.drawWithContent {
        paint.blendMode = BlendMode.Difference
        drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        drawContext.canvas.restore()

        paint.blendMode = BlendMode.Overlay
        drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        drawContext.canvas.restore()

        paint.colorFilter = blackFilter
        paint.blendMode = BlendMode.ColorBurn
        drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        drawContext.canvas.restore()
        paint.colorFilter = null

        paint.blendMode = BlendMode.Saturation
        drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        drawContext.canvas.restore()
    }
}
