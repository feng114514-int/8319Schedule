package com.example.a8319schedule.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.ui.components.CourseCard
import com.example.a8319schedule.ui.components.StudioRangeSlider
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.theme.AppMotion

private val editorFieldBg = Color.White.copy(alpha = 0.12f)
private val editorFieldBorder = Color.White.copy(alpha = 0.34f)
private val editorHairline = Color.White.copy(alpha = 0.26f)

@Composable
fun CourseEditorPreviewHero(
    name: String,
    teacher: String,
    classroom: String,
    dayOfWeek: Int,
    startWeek: Int,
    endWeek: Int,
    startPeriod: Int,
    endPeriod: Int,
    selectedColor: Long,
    weekDayNames: List<String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(26.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = "实时预览",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                color = StudioMuted
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(selectedColor))
                )
                Spacer(Modifier.width(5.dp))
                AppText(
                    text = courseEditorColorHex(selectedColor),
                    fontSize = 10.sp,
                    color = StudioMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(94.dp)
                    .height(120.dp)
            ) {
                CourseCard(
                    course = Course(
                        name = name.ifBlank { "课程名称" },
                        teacher = teacher,
                        classroom = classroom,
                        dayOfWeek = dayOfWeek,
                        weekNumber = startWeek,
                        startPeriod = startPeriod,
                        endPeriod = endPeriod,
                        color = selectedColor
                    )
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = name.ifBlank { "课程名称" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(9.dp))
                PreviewInfoLine(
                    label = "时间",
                    value = "${weekDayNames.getOrNull(dayOfWeek - 1).orEmpty()} · " +
                        "第 $startPeriod - $endPeriod 节"
                )
                Spacer(Modifier.height(5.dp))
                PreviewInfoLine(
                    label = "周次",
                    value = if (startWeek == endWeek) {
                        "第 $startWeek 周"
                    } else {
                        "第 $startWeek - $endWeek 周"
                    }
                )
                Spacer(Modifier.height(5.dp))
                PreviewInfoLine(
                    label = "地点",
                    value = classroom.ifBlank { "未填写" }
                )
            }
        }
    }
}

@Composable
private fun PreviewInfoLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        AppText(
            text = label,
            modifier = Modifier.width(28.dp),
            fontSize = 10.sp,
            color = StudioMuted
        )
        AppText(
            text = value,
            fontSize = 11.5.sp,
            color = StudioInkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CourseEditorSection(
    index: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(24.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = index,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = StudioAccent
            )
            Spacer(Modifier.width(8.dp))
            AppText(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
fun CourseEditorDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(editorHairline)
    )
}

@Composable
fun CourseEditorField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    required: Boolean = false
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                color = StudioInkSoft
            )
            if (required) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(StudioAccent)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = StudioInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(StudioAccent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(editorFieldBg)
                        .border(1.dp, editorFieldBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.text.isEmpty()) {
                        AppText(
                            text = placeholder,
                            fontSize = 13.sp,
                            color = StudioMuted.copy(alpha = 0.85f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
fun CourseEditorDaySelector(
    selected: Int,
    onSelect: (Int) -> Unit,
    labels: List<String>
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.26f),
                RoundedCornerShape(50)
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val day = index + 1
            val isSelected = selected == day
            val background by animateColorAsState(
                targetValue = if (isSelected) StudioAccent else Color.Transparent,
                animationSpec = AppMotion.medium(),
                label = "editorDayBackground"
            )
            val foreground by animateColorAsState(
                targetValue = if (isSelected) Color.White else StudioInkSoft,
                animationSpec = AppMotion.medium(),
                label = "editorDayForeground"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(background)
                    .clickable { onSelect(day) },
                contentAlignment = Alignment.Center
            ) {
                AppText(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = foreground
                )
            }
        }
    }
}

@Composable
fun CourseEditorRangeBlock(
    title: String,
    valueText: String,
    startCaption: String,
    endCaption: String,
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    footnote: String? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = StudioInk
            )
            Spacer(Modifier.weight(1f))
            CourseEditorValuePill(valueText)
        }
        Spacer(Modifier.height(6.dp))
        StudioRangeSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            AppText(
                text = startCaption,
                fontSize = 10.sp,
                color = StudioMuted
            )
            Spacer(Modifier.weight(1f))
            AppText(
                text = endCaption,
                fontSize = 10.sp,
                color = StudioMuted
            )
        }
        if (footnote != null) {
            Spacer(Modifier.height(4.dp))
            AppText(
                text = footnote,
                fontSize = 10.sp,
                color = StudioMuted
            )
        }
    }
}

@Composable
fun CourseEditorValuePill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(StudioAccent.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        AppText(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = StudioAccent
        )
    }
}

@Composable
fun CourseEditorActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val contentColor = if (danger) MaterialTheme.colorScheme.error else StudioInk
    val subColor = if (danger) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
    } else {
        StudioMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (danger) MaterialTheme.colorScheme.error.copy(alpha = 0.06f)
                else Color.White.copy(alpha = 0.10f)
            )
            .border(
                1.dp,
                Color.White.copy(alpha = 0.28f),
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
            AppText(
                text = subtitle,
                fontSize = 10.sp,
                color = subColor,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
        AppText(
            text = "›",
            fontSize = 20.sp,
            color = subColor
        )
    }
}

@Composable
fun CourseEditorDialogPill(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val contentColor = when {
        danger -> MaterialTheme.colorScheme.error
        filled -> Color.White
        else -> StudioInkSoft
    }
    val background = when {
        danger -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        filled -> StudioAccent
        else -> Color.Transparent
    }
    val borderColor = when {
        danger -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        filled -> StudioAccent
        else -> StudioInk.copy(alpha = 0.18f)
    }
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

fun courseEditorColorHex(color: Long): String {
    return "#" + (color.toInt() and 0xFFFFFF)
        .toString(16)
        .uppercase()
        .padStart(6, '0')
}
