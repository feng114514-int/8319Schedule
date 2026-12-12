package com.example.a8319schedule.ui.screens

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.CacheCleaner
import com.example.a8319schedule.ui.components.GlassFormCard
import com.example.a8319schedule.ui.components.SectionLabel
import com.example.a8319schedule.ui.components.UpdateCheckCard
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.a8319schedule.ui.components.AppText

/**
 * 设置中枢：把课表、小部件、通知、AI 等设置入口收在一页，
 * 避免"我的"页入口过多。
 */
@Composable
fun SettingsHubScreen(
    onBack: () -> Unit,
    onOpenScheduleSettings: () -> Unit,
    onOpenWidgetSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenAppearanceSettings: () -> Unit,
    onOpenUpdateAnnouncements: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clearingCache by remember { mutableStateOf(false) }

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
            SectionLabel("外观")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.Palette,
                    title = "界面设置",
                    description = "主题色、底色与自定义调色",
                    onClick = onOpenAppearanceSettings
                )
            }

            SectionLabel("课表")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.CalendarViewWeek,
                    title = "课表设置",
                    description = "开学日期、上课时间与节次",
                    onClick = onOpenScheduleSettings
                )
                HorizontalDivider(color = StudioLine.copy(alpha = 0.8f), thickness = 1.dp)
                SettingRow(
                    icon = Icons.Default.Widgets,
                    title = "桌面小部件",
                    description = "课程表、今日课程小部件",
                    onClick = onOpenWidgetSettings
                )
            }

            SectionLabel("提醒")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.Notifications,
                    title = "通知设置",
                    description = "上课提醒、实时通知与每日摘要",
                    onClick = onOpenNotificationSettings
                )
            }

            SectionLabel("AI")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "AI 助手设置",
                    description = "配置大模型 API 与助手行为",
                    onClick = onOpenAiSettings
                )
            }

            SectionLabel("关于")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.Info,
                    title = "更新公告",
                    description = "查看历史版本更新内容",
                    onClick = onOpenUpdateAnnouncements
                )
            }

            SectionLabel("版本")
            UpdateCheckCard()

            SectionLabel("存储")
            GlassFormCard {
                SettingRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "清理缓存",
                    description = if (clearingCache) {
                        "正在清理临时文件…"
                    } else {
                        "清理临时文件和图片缓存"
                    },
                    onClick = {
                        if (!clearingCache) {
                            clearingCache = true
                            scope.launch {
                                val freed = withContext(Dispatchers.IO) {
                                    runCatching {
                                        CacheCleaner.clear(context)
                                    }.getOrDefault(0L)
                                }
                                clearingCache = false
                                val message = if (freed > 0) {
                                    "已清理 ${Formatter.formatShortFileSize(context, freed)}"
                                } else {
                                    "缓存已清理"
                                }
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    tint: Color = StudioAccent
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = StudioInk
            )
            AppText(
                text = description,
                fontSize = 11.sp,
                color = StudioMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = StudioLineStrong,
            modifier = Modifier.size(20.dp)
        )
    }
}
