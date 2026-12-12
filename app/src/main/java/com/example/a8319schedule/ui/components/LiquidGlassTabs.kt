package com.example.a8319schedule.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.ui.theme.AppMotion
import kotlin.math.abs
import com.example.a8319schedule.ui.components.AppText

data class LiquidTabItem(
    val label: String,
    val badge: String? = null
)

/**
 * 与底部导航一致的液态玻璃 tab：
 * 半透明白色胶囊 + 白色液滴随选中项滑动。
 */
@Composable
fun LiquidGlassTabs(
    items: List<LiquidTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    if (items.isEmpty()) return
    val selected = selectedIndex.coerceIn(0, items.size - 1)
    val shape = RoundedCornerShape(50)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selected.toFloat()) }
    val selectedState = rememberUpdatedState(selected)
    val onSelectState = rememberUpdatedState(onSelect)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.12f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.52f), shape)
            .padding(4.dp)
            .pointerInput(items.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val seg = size.width / items.size.toFloat()
                    var lastX = down.position.x
                    var isDrag = false
                    var vertical = false
                    drag(down.id) { change ->
                        lastX = change.position.x
                        val dx = lastX - down.position.x
                        val dy = change.position.y - down.position.y
                        if (!isDrag && !vertical &&
                            (abs(dx) > viewConfiguration.touchSlop ||
                                abs(dy) > viewConfiguration.touchSlop)
                        ) {
                            if (abs(dx) > abs(dy)) isDrag = true
                            else vertical = true
                        }
                        if (isDrag) {
                            dragging = true
                            dragFraction = (lastX / seg - 0.5f)
                                .coerceIn(0f, (items.size - 1).toFloat())
                            change.consume()
                        }
                    }
                    dragging = false
                    if (!vertical) {
                        val target = (lastX / seg).toInt()
                            .coerceIn(0, items.size - 1)
                        if (target != selectedState.value) {
                            onSelectState.value(target)
                        }
                    }
                }
            }
    ) {
        val segment = maxWidth / items.size
        val targetIndex = if (dragging) dragFraction else selected.toFloat()
        val x by animateDpAsState(
            targetValue = segment * targetIndex + 2.dp,
            animationSpec = if (dragging) {
                snap()
            } else {
                AppMotion.selectDpSpring
            },
            label = "liquidTabOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = x)
                .width(segment - 4.dp)
                .fillMaxHeight()
                .padding(vertical = 2.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.58f),
                            Color.White.copy(alpha = 0.46f)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.42f), shape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selected
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = item.label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                        color = if (isSelected) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (!item.badge.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        AppText(
                            text = item.badge,
                            fontSize = 10.sp,
                            color = if (isSelected) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.8f)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Modifier.liquidGlassFrame(corner: Dp = 20.dp): Modifier {
    val frameShape = RoundedCornerShape(corner)
    return this
        .clip(frameShape)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        )
        .border(1.dp, Color.White.copy(alpha = 0.48f), frameShape)
}
