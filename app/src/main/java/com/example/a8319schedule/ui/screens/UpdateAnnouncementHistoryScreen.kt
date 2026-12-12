package com.example.a8319schedule.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.ui.components.UpdateAnnouncement
import com.example.a8319schedule.ui.components.UpdateAnnouncementHistory
import com.example.a8319schedule.ui.components.UpdateSectionTone
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioBlue
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.components.AppText

@Composable
fun UpdateAnnouncementHistoryScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AppText(
                text = "更新公告",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            AppText(
                text = "历史版本更新内容",
                fontSize = 11.sp,
                color = StudioMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        items(UpdateAnnouncementHistory) { announcement ->
            AnnouncementHistoryCard(announcement)
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun AnnouncementHistoryCard(announcement: UpdateAnnouncement) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(20.dp)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            Spacer(modifier = Modifier.weight(1f))
            AppText(
                text = "更新日期 ${announcement.date}",
                fontSize = 11.sp,
                color = StudioMuted
            )
        }

        if (announcement.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            AppText(
                text = announcement.subtitle,
                fontSize = 12.sp,
                color = StudioMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        announcement.sections.forEachIndexed { index, section ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(14.dp))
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

        if (announcement.group.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            AppText(
                text = "交流群 ${announcement.group}",
                fontSize = 11.sp,
                color = StudioMuted
            )
        }
    }
}
