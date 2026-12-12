package com.example.a8319schedule.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.ui.components.ColorPalette
import com.example.a8319schedule.ui.components.GlassFormCard
import com.example.a8319schedule.ui.components.SectionLabel
import com.example.a8319schedule.ui.components.StudioOutlinedButton
import com.example.a8319schedule.ui.theme.AppBackground
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.ui.theme.darken
import com.example.a8319schedule.ui.theme.studioPalette
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.roundToInt
import com.example.a8319schedule.ui.components.AppText

private val presetAccents = listOf(
    0xFFE54728L,
    0xFF286CABL,
    0xFF2E7D32L,
    0xFF7B4D9EL,
    0xFFE67E22L,
    0xFF0F8B8DL,
    0xFFD81B60L,
    0xFF5D4037L
)

@Composable
fun AppearanceSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by AppThemeManager.settings.collectAsState()
    val currentAccent = Color(settings.accent)

    val initialHsv = remember(settings.accent) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(settings.accent, it) }
    }
    var hue by remember(settings.accent) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(settings.accent) { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(settings.accent) { mutableFloatStateOf(initialHsv[2]) }
    val previewColor = Color.hsv(hue, saturation, brightness)
    var cardAlpha by remember(settings.courseCardAlpha) {
        mutableFloatStateOf(settings.courseCardAlpha)
    }

    var cropUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) cropUri = uri
    }

    if (cropUri != null) {
        BackgroundCropScreen(
            uri = cropUri!!,
            onCancel = { cropUri = null },
            onConfirm = { path ->
                AppThemeManager.setBackgroundImage(context, path)
                cropUri = null
            }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassFormCard {
                SectionLabel("预览")
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioPaper)
                        .border(1.dp, StudioLine, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(previewColor)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = "高等数学",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioInk
                        )
                        AppText(
                            text = "第5-6节 · 教1-101",
                            fontSize = 10.sp,
                            color = StudioMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    AppText(
                        text = "第15周",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = previewColor
                    )
                }
            }

            GlassFormCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("主题色", Modifier.weight(1f))
                    AppText(
                        text = String.format("#%06X", settings.accent and 0xFFFFFF),
                        fontSize = 10.sp,
                        color = StudioMuted
                    )
                }
                Spacer(Modifier.height(12.dp))
                ColorPalette(
                    colors = presetAccents,
                    selected = settings.accent.toLong() and 0xFFFFFFFFL,
                    onSelect = { argb -> AppThemeManager.setAccent(context, argb.toInt()) }
                )

                Spacer(Modifier.height(16.dp))
                SectionLabel("自定义调色")
                Spacer(Modifier.height(8.dp))

                HsvColorPicker(
                    hue = hue,
                    saturation = saturation,
                    brightness = brightness,
                    onHueChange = { hue = it },
                    onSatValChange = { s, v ->
                        saturation = s
                        brightness = v
                    },
                    onFinished = {
                        AppThemeManager.setAccent(
                            context,
                            Color.hsv(hue, saturation, brightness).toArgb()
                        )
                    }
                )
            }

            GlassFormCard {
                SectionLabel("底色")
                Spacer(Modifier.height(10.dp))
                BackgroundOption(
                    mode = AppBackground.WARM,
                    title = "暖纸色",
                    description = "默认，偏暖的纸感",
                    accent = currentAccent,
                    selected = settings.background == AppBackground.WARM
                ) { AppThemeManager.setBackground(context, AppBackground.WARM) }
                Spacer(Modifier.height(8.dp))
                BackgroundOption(
                    mode = AppBackground.GRAY,
                    title = "灰纸色",
                    description = "中性冷灰，更克制",
                    accent = currentAccent,
                    selected = settings.background == AppBackground.GRAY
                ) { AppThemeManager.setBackground(context, AppBackground.GRAY) }
                Spacer(Modifier.height(8.dp))
                BackgroundOption(
                    mode = AppBackground.WHITE,
                    title = "白色",
                    description = "纯白背景，卡片靠描边区分",
                    accent = currentAccent,
                    selected = settings.background == AppBackground.WHITE
                ) { AppThemeManager.setBackground(context, AppBackground.WHITE) }
            }

            GlassFormCard {
                SectionLabel("背景图")
                Spacer(Modifier.height(10.dp))

                val bgPath = settings.backgroundImagePath
                val bgFile = bgPath?.let { File(it) }
                if (bgFile != null && bgFile.exists()) {
                    AsyncImage(
                        model = bgFile,
                        contentDescription = "当前背景图",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioOutlinedButton(
                            text = "更换图片",
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StudioOutlinedButton(
                            text = "移除",
                            onClick = {
                                AppThemeManager.setBackgroundImage(context, null)
                            },
                            contentColor = StudioAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    AppText(
                        text = "选择一张图片作为课表背景，支持按手机屏幕比例框选显示区域。",
                        fontSize = 11.sp,
                        color = StudioMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    StudioOutlinedButton(
                        text = "选择图片",
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                AppText(
                    text = "暖纸色 / 灰纸色会自动叠加对应色调的浅蒙版，白色不叠加。",
                    fontSize = 9.sp,
                    color = StudioMuted
                )
            }

            GlassFormCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = "课程卡片透明",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInk
                        )
                        AppText(
                            text = "降低卡片不透明度，让背景图透出来",
                            fontSize = 10.sp,
                            color = StudioMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = settings.transparentCourseCards,
                        onCheckedChange = {
                            AppThemeManager.setTransparentCourseCards(context, it)
                        }
                    )
                }

                if (settings.transparentCourseCards) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText("不透明度", fontSize = 11.sp, color = StudioMuted)
                        AppText(
                            text = "${(cardAlpha * 100).roundToInt()}%",
                            fontSize = 11.sp,
                            color = StudioMuted
                        )
                    }
                    Slider(
                        value = cardAlpha,
                        onValueChange = { cardAlpha = it },
                        valueRange = 0.15f..1f,
                        onValueChangeFinished = {
                            AppThemeManager.setCourseCardAlpha(context, cardAlpha)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = StudioAccent,
                            activeTrackColor = StudioAccent,
                            inactiveTrackColor = StudioLine
                        )
                    )
                }
            }

            GlassFormCard {
                val waterSupported = Build.VERSION.SDK_INT >= 33
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = "水波折射",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (waterSupported) StudioInk else StudioMuted
                        )
                        AppText(
                            text = if (waterSupported) {
                                "整个界面浸在水下，点击或滑动会搅动水波"
                            } else {
                                "需要 Android 13 及以上系统"
                            },
                            fontSize = 10.sp,
                            color = StudioMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = waterSupported && settings.waterRefraction,
                        onCheckedChange = {
                            AppThemeManager.setWaterRefraction(context, it)
                        },
                        enabled = waterSupported
                    )
                }

                if (waterSupported && settings.waterRefraction) {
                    var intensity by remember(settings.waterIntensity) {
                        mutableFloatStateOf(settings.waterIntensity)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppText("扰动力度", fontSize = 11.sp, color = StudioMuted)
                        AppText(
                            text = "${(intensity * 100).roundToInt()}%",
                            fontSize = 11.sp,
                            color = StudioMuted
                        )
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0.4f..2f,
                        onValueChangeFinished = {
                            AppThemeManager.setWaterIntensity(context, intensity)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = StudioAccent,
                            activeTrackColor = StudioAccent,
                            inactiveTrackColor = StudioLine
                        )
                    )
                }
            }

            StudioOutlinedButton(
                text = "恢复默认",
                onClick = {
                    AppThemeManager.reset(context)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun HsvColorPicker(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onHueChange: (Float) -> Unit,
    onSatValChange: (Float, Float) -> Unit,
    onFinished: () -> Unit,
    hint: String = "在方块内点击或拖动取色，松手后应用到全局"
) {
    var squareSize by remember { mutableStateOf(IntSize.Zero) }
    var hueSize by remember { mutableStateOf(IntSize.Zero) }
    val currentSatValChange by rememberUpdatedState(onSatValChange)
    val currentHueChange by rememberUpdatedState(onHueChange)
    val currentFinished by rememberUpdatedState(onFinished)

    Column(modifier = Modifier.fillMaxWidth()) {
        // 饱和度 / 明度 方块：点击或拖动直接取色
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, StudioLine, RoundedCornerShape(12.dp))
                .onSizeChanged { squareSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        fun update(position: Offset) {
                            if (squareSize.width > 0 && squareSize.height > 0) {
                                val s = (position.x / squareSize.width).coerceIn(0f, 1f)
                                val v = (1f - position.y / squareSize.height).coerceIn(0f, 1f)
                                currentSatValChange(s, v)
                            }
                        }
                        val down = awaitFirstDown()
                        update(down.position)
                        drag(down.id) { change ->
                            update(change.position)
                            change.consume()
                        }
                        currentFinished()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color.hsv(hue, 1f, 1f))
                drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val cx = saturation * size.width
                val cy = (1f - brightness) * size.height
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = 9.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 色相条
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .onSizeChanged { hueSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        fun updateHue(position: Offset) {
                            if (hueSize.width > 0) {
                                currentHueChange(
                                    (position.x / hueSize.width).coerceIn(0f, 1f) * 359f
                                )
                            }
                        }
                        val down = awaitFirstDown()
                        updateHue(down.position)
                        drag(down.id) { change ->
                            updateHue(change.position)
                            change.consume()
                        }
                        currentFinished()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Red,
                            Color.Yellow,
                            Color.Green,
                            Color.Cyan,
                            Color.Blue,
                            Color.Magenta,
                            Color.Red
                        )
                    )
                )
                val cx = (hue / 359f).coerceIn(0f, 1f) * size.width
                drawLine(
                    color = Color.White,
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AppText(
                text = "色相 ${hue.roundToInt()}°",
                fontSize = 10.sp,
                color = StudioMuted
            )
            AppText(
                text = "饱和度 ${(saturation * 100).roundToInt()}% · 明度 ${(brightness * 100).roundToInt()}%",
                fontSize = 10.sp,
                color = StudioMuted
            )
        }
        Spacer(Modifier.height(4.dp))
        AppText(
            text = hint,
            fontSize = 9.sp,
            color = StudioMuted
        )
    }
}

@Composable
private fun BackgroundOption(
    mode: AppBackground,
    title: String,
    description: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = studioPalette(mode, accent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.06f) else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else StudioLine,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.paper)
                .border(1.dp, palette.lineStrong, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(palette.card)
                    .border(1.dp, palette.line, CircleShape)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = StudioInk
            )
            AppText(
                text = description,
                fontSize = 10.sp,
                color = StudioMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "已选择",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
