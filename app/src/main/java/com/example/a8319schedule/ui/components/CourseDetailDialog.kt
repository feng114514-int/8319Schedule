package com.example.a8319schedule.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.CourseScheduleTimes
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.components.AppText

private val dayNames = listOf("", "周一", "周二", "周三", "周四", "周五", "周六", "周日")

@Composable
fun CourseDetailDialog(
    course: Course?,
    weekNumber: Int,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    if (!isVisible || course == null) return

    val courseColor = Color(course.color)
    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(0.dp),
        backgroundColor = StudioCard.copy(alpha = 0.90f),
        overlayColor = courseColor.copy(alpha = 0.10f),
        borderColor = courseColor.copy(alpha = 0.55f)
    ) { closeWith ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "课程详情",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioInk
                )
                AppText(
                    text = "${dayNames.getOrNull(course.dayOfWeek).orEmpty()} · 第${course.weekNumber}周",
                    fontSize = 11.sp,
                    color = StudioMuted,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "关闭",
                tint = StudioMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { closeWith(onDismiss) }
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(course.color))
            )
            Spacer(Modifier.width(10.dp))
            AppText(
                text = course.name,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = StudioInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        val info = buildList {
            add("教师" to course.teacher)
            add(
                "时间" to "${dayNames.getOrNull(course.dayOfWeek).orEmpty()} " +
                    CourseScheduleTimes.getTimeRangeText(course.startPeriod, course.endPeriod)
            )
            add("地点" to course.classroom)
            add("教学周" to "第${course.weekNumber}周")
        }.filter { it.second.isNotBlank() }

        info.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                HorizontalDivider(color = StudioLine.copy(alpha = 0.8f), thickness = 1.dp)
            }
            InfoRow(label = label, value = value)
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .border(
                        1.dp, StudioAccent.copy(alpha = 0.55f), RoundedCornerShape(0.dp)
                    )
                    .clickable { closeWith(onDelete) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                AppText(
                    text = "删除",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = StudioAccent
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .background(StudioAccent)
                    .border(
                        1.dp, StudioAccent.copy(alpha = 0.6f), RoundedCornerShape(0.dp)
                    )
                    .clickable { closeWith(onEdit) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = StudioCard,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                AppText(
                    text = "编辑",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = StudioCard
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = label,
            fontSize = 12.sp,
            color = StudioMuted
        )
        AppText(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = StudioInk,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}
