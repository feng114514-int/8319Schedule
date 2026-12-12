package com.example.a8319schedule.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.a8319schedule.data.AppVersion
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioBlue
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.components.AppText

enum class UpdateSectionTone {
    ACCENT,
    BLUE
}

data class UpdateAnnouncementSection(
    val title: String,
    val items: List<String>,
    val tone: UpdateSectionTone = UpdateSectionTone.ACCENT
)

data class UpdateAnnouncement(
    val version: String,
    val title: String = "更新公告",
    val subtitle: String = "",
    val sections: List<UpdateAnnouncementSection> = emptyList(),
    val footer: String = "",
    val date: String = "",
    val group: String = ""
)

// 从 2.2.0 起保存每个版本的公告，新增版本时在最前面添加即可。
private val Announcement220 = UpdateAnnouncement(
    version = "2.2.0",
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "新增",
            items = listOf(
                "学习通部分内容适配",
                "全局液态玻璃效果",
                "全局水波纹效果",
                "全新 UI",
                "界面设置：可更改背景图",
                "调色板",
                "安卓 16+ 灵动岛（焦点通知）适配",
                "自适应开学日期"
            ),
            tone = UpdateSectionTone.ACCENT
        ),
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "单双周课程识别/导入出错",
                "公选课绩点被错误计入总绩点"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/11",
    group = "1137435565"
)

private val Announcement221 = UpdateAnnouncement(
    version = "2.2.1",
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "设置界面的多个子页面与上级页面重叠问题"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/12",
    group = "1137435565"
)

private val Announcement230 = UpdateAnnouncement(
    version = "2.3.0",
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "新增",
            items = listOf(
                "继续重写部分页面",
                "重写部分动画",
                "字体随背景图反色",
                "重写小部件"
            ),
            tone = UpdateSectionTone.ACCENT
        ),
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "部分页面存在透视上一层内容的问题"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/13",
    group = "1137435565"
)

private val Announcement231 = UpdateAnnouncement(
    version = AppVersion.CURRENT,
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "新增",
            items = listOf(
                "设置页新增检测更新",
                "支持应用内下载并安装更新",
                "支持 Gitee 与 GitHub 更新源"
            ),
            tone = UpdateSectionTone.ACCENT
        ),
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "画中画只在视频播放器页面生效",
                "离开视频页后不再误进入小窗",
                "更新弹窗背面内容透出"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/13",
    group = "1137435565"
)

private val Announcement232 = UpdateAnnouncement(
    version = AppVersion.CURRENT,
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "自适应文字在中灰背景上发灰、对比度不足"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/13",
    group = "1137435565"
)

private val Announcement222 = UpdateAnnouncement(
    version = "2.2.2",
    subtitle = "感谢使用江理课程表",
    sections = listOf(
        UpdateAnnouncementSection(
            title = "新增",
            items = listOf(
                "液态玻璃主题页面覆盖更多页面",
                "重写部分页面结构"
            ),
            tone = UpdateSectionTone.ACCENT
        ),
        UpdateAnnouncementSection(
            title = "修复",
            items = listOf(
                "部分弹窗出现高亮/看不清的问题"
            ),
            tone = UpdateSectionTone.BLUE
        )
    ),
    footer = "",
    date = "2026/12/12",
    group = "1137435565"
)

val UpdateAnnouncementHistory = listOf(Announcement232, Announcement231, Announcement230, Announcement222, Announcement221, Announcement220)

val CurrentUpdateAnnouncement = UpdateAnnouncementHistory.first()

object UpdateAnnouncementManager {
    private const val PREFS = "update_announcement_prefs"
    private const val KEY_LAST_VERSION = "last_shown_version"

    fun shouldShow(context: Context): Boolean {
        val last = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_VERSION, null)
        return last != CurrentUpdateAnnouncement.version
    }

    fun markShown(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_VERSION, CurrentUpdateAnnouncement.version)
            .apply()
    }
}

@Composable
fun UpdateAnnouncementDialog(
    announcement: UpdateAnnouncement,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val settings by AppThemeManager.settings.collectAsState()
        WaterRefractionHost(
            enabled = settings.waterRefraction,
            intensity = settings.waterIntensity,
            rainEnabled = false,
            fillMaxSize = false
        ) {
            val dialogShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dialogShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.68f),
                                Color.White.copy(alpha = 0.48f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.65f), dialogShape)
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = announcement.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = StudioInk
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(StudioAccent.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        AppText(
                            text = "v${announcement.version}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioAccent
                        )
                    }
                }

                if (announcement.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AppText(
                        text = announcement.subtitle,
                        fontSize = 12.sp,
                        color = StudioMuted
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    announcement.sections.forEachIndexed { sectionIndex, section ->
                        if (sectionIndex > 0) {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                        val toneColor = when (section.tone) {
                            UpdateSectionTone.BLUE -> StudioBlue
                            else -> StudioAccent
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(toneColor.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            AppText(
                                text = section.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = toneColor
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        section.items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AppText(
                                    text = "•",
                                    fontSize = 13.sp,
                                    color = toneColor,
                                    modifier = Modifier.width(14.dp)
                                )
                                AppText(
                                    text = item,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = StudioInkSoft
                                )
                            }
                        }
                    }

                    if (announcement.footer.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppText(
                            text = announcement.footer,
                            fontSize = 11.sp,
                            color = StudioMuted
                        )
                    }
                }

                if (announcement.date.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AppText(
                        text = "更新日期 ${announcement.date}",
                        fontSize = 11.sp,
                        color = StudioMuted
                    )
                }
                if (announcement.group.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(
                        text = "交流群 ${announcement.group}",
                        fontSize = 11.sp,
                        color = StudioMuted
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StudioAccent)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = "我知道了",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
