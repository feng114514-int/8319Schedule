package com.example.a8319schedule.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.ScheduleWidgetProvider
import com.example.a8319schedule.ScheduleWidgetProviderLarge
import com.example.a8319schedule.ScheduleWidgetProviderSmall
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.AppPageHeader
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.components.AppTextTone
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInkSoft

@Composable
fun WidgetSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    fun addWidget(providerClass: Class<*>) {
        val manager = AppWidgetManager.getInstance(context)
        val supported = manager.isRequestPinAppWidgetSupported
        if (supported) {
            val success = runCatching {
                manager.requestPinAppWidget(
                    ComponentName(context, providerClass),
                    null,
                    null
                )
            }.getOrDefault(false)
            if (success) return
        }
        Toast.makeText(
            context,
            "请在桌面长按空白处，选择“小组件”，找到“江理课程表”添加",
            Toast.LENGTH_LONG
        ).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(modifier = Modifier.fillMaxSize()) {
            AppPageHeader(
                title = "桌面小部件",
                subtitle = "把今日课程放到桌面，抬眼就能看见",
                onClose = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CourseEditorSection(
                    index = "01",
                    title = "选择尺寸",
                    trailing = {
                        AppText(
                            text = "点击添加",
                            fontSize = 9.5.sp,
                            tone = AppTextTone.Muted
                        )
                    }
                ) {
                    WidgetSizeRow(
                        sizeLabel = "2×2",
                        title = "下一节课",
                        description = "只显示当前或下一节课，信息最聚焦",
                        onClick = { addWidget(ScheduleWidgetProviderSmall::class.java) }
                    )
                    WidgetDivider()
                    WidgetSizeRow(
                        sizeLabel = "4×2",
                        title = "今日课程",
                        description = "显示今天的课程列表，兼顾时间和地点",
                        onClick = { addWidget(ScheduleWidgetProvider::class.java) }
                    )
                    WidgetDivider()
                    WidgetSizeRow(
                        sizeLabel = "4×4",
                        title = "今日时间线",
                        description = "更大的时间线视图，最多显示 5 节课",
                        onClick = { addWidget(ScheduleWidgetProviderLarge::class.java) }
                    )
                }

                CourseEditorSection(index = "02", title = "说明") {
                    WidgetTip(
                        icon = Icons.Default.Widgets,
                        title = "自动刷新",
                        description = "系统会定期刷新，课程变化也会立即同步。"
                    )
                    WidgetDivider()
                    WidgetTip(
                        icon = Icons.Default.Add,
                        title = "自由调整",
                        description = "长按小部件可以调整尺寸和位置，尺寸切换后会自动重排内容。"
                    )
                    WidgetDivider()
                    WidgetTip(
                        icon = Icons.Default.Widgets,
                        title = "点击打开",
                        description = "点击小部件任意位置会打开课表，继续查看完整安排。"
                    )
                }

                AppText(
                    text = "小部件会跟随主题色，课程颜色也会用于每一行的时间标记。",
                    fontSize = 9.5.sp,
                    tone = AppTextTone.Muted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun WidgetSizeRow(
    sizeLabel: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.28f),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = sizeLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Accent
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                tone = AppTextTone.Primary
            )
            AppText(
                text = description,
                fontSize = 10.sp,
                tone = AppTextTone.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(StudioAccent.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            AppText(
                text = "添加",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                tone = AppTextTone.Accent
            )
        }
    }
}

@Composable
private fun WidgetTip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = StudioInkSoft,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                tone = AppTextTone.Primary
            )
            AppText(
                text = description,
                fontSize = 9.5.sp,
                tone = AppTextTone.Muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun WidgetDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.26f))
    )
}
