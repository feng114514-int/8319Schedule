package com.example.a8319schedule.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioLineStrong
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 统一弹窗容器：暖纸卡片 + 细描边 + 弹性缩放进出。
 * 周次选择、课程详情等弹窗共用，保证动画一致。
 */
@Composable
fun StudioDialog(
    onDismiss: () -> Unit,
    shape: Shape = RoundedCornerShape(24.dp),
    backgroundColor: Color = StudioCard,
    overlayColor: Color? = null,
    borderColor: Color = StudioLineStrong,
    content: @Composable ColumnScope.((closedAction: () -> Unit) -> Unit) -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "studioDialogScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(180),
        label = "studioDialogAlpha"
    )
    val scope = rememberCoroutineScope()

    val closeWith: (() -> Unit) -> Unit = { action ->
        if (visible) {
            visible = false
            scope.launch {
                delay(160)
                action()
            }
        }
    }

    Dialog(onDismissRequest = { closeWith(onDismiss) }) {
        val themeSettings by AppThemeManager.settings.collectAsState()
        WaterRefractionHost(
            enabled = themeSettings.waterRefraction,
            intensity = themeSettings.waterIntensity,
            rainEnabled = false,
            fillMaxSize = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(shape)
                    .background(backgroundColor)
                    .then(
                        if (overlayColor != null) Modifier.background(overlayColor)
                        else Modifier
                    )
                    .border(1.dp, borderColor, shape)
                    .padding(20.dp),
                content = { content(closeWith) }
            )
        }
    }
}
