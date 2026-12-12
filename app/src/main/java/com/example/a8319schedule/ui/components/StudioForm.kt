package com.example.a8319schedule.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted

/** 统一的浅色主题色半透明、无圆角卡片框 */
@Composable
fun Modifier.studioTintedFrame(
    accentAlpha: Float = 0.10f,
    baseAlpha: Float = 0.62f,
    borderAlpha: Float = 0.45f
): Modifier = this
    .clip(RoundedCornerShape(0.dp))
    .background(StudioCard.copy(alpha = baseAlpha))
    .background(StudioAccent.copy(alpha = accentAlpha))
    .border(1.dp, StudioAccent.copy(alpha = borderAlpha), RoundedCornerShape(0.dp))

@Composable
fun FormCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .studioTintedFrame()
            .padding(16.dp),
        content = content
    )
}

@Composable
fun GlassFormCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassFrame()
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
        color = StudioMuted,
        modifier = modifier
    )
}

@Composable
fun StudioTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        shape = RoundedCornerShape(0.dp),
        colors = studioTextFieldColors(),
        textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge
    )
}

@Composable
fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        shape = RoundedCornerShape(0.dp),
        colors = studioTextFieldColors(),
        textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
        keyboardOptions = keyboardOptions
    )
}

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = StudioInk,
    unfocusedTextColor = StudioInk,
    focusedBorderColor = StudioAccent,
    unfocusedBorderColor = StudioLine,
    focusedLabelColor = StudioAccent,
    unfocusedLabelColor = StudioMuted,
    cursorColor = StudioAccent,
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent
)

@Composable
fun DayChips(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labels: List<String> = listOf("一", "二", "三", "四", "五", "六", "日")
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val day = index + 1
            val isSelected = selected == day
            val bg by animateColorAsState(
                targetValue = if (isSelected) StudioAccent else Color.Transparent,
                animationSpec = tween(180),
                label = "dayBg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) StudioCard else StudioInkSoft,
                animationSpec = tween(180),
                label = "dayFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(bg)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) StudioAccent else StudioLine,
                        shape = RoundedCornerShape(0.dp)
                    )
                    .clickable { onSelect(day) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = fg
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier
) {
    RangeSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        modifier = modifier.fillMaxWidth(),
        colors = SliderDefaults.colors(
            thumbColor = StudioAccent,
            activeTrackColor = StudioAccent,
            inactiveTrackColor = StudioLine,
            activeTickColor = StudioCard,
            inactiveTickColor = StudioLineStrong
        )
    )
}

@Composable
fun ColorPalette(
    colors: List<Long>,
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = 8
        val gap = 10.dp
        val cell = ((maxWidth - gap * (columns - 1)) / columns)
            .coerceIn(24.dp, 36.dp)
        val inner = (cell - 10.dp).coerceAtLeast(14.dp)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            colors.chunked(columns).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    rowColors.forEach { color ->
                        val isSelected = color == selected
                        val checkScale by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "colorCheck"
                        )
                        Box(
                            modifier = Modifier
                                .size(cell)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) StudioInk else StudioLine,
                                    shape = CircleShape
                                )
                                .clickable { onSelect(color) }
                                .padding(if (isSelected) 4.dp else 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(inner)
                                    .clip(CircleShape)
                                    .background(Color(color)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (checkScale > 0.01f) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                                alpha = checkScale
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .background(if (enabled) StudioAccent else StudioAccent.copy(alpha = 0.35f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StudioCard,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = StudioCard
        )
    }
}

@Composable
fun StudioOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = StudioInkSoft,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .border(1.dp, contentColor.copy(alpha = 0.35f), RoundedCornerShape(0.dp))
            .clickable { onClick() }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )
    }
}
