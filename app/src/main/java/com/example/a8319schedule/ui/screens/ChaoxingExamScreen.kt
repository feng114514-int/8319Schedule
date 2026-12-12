package com.example.a8319schedule.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.CxExamItem
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppLoadingState
import com.example.a8319schedule.ui.components.AppText

/**
 * 考试列表页。
 * 数据来自全局接口 exam-ans/exam/test/examcode/examlist（一次返回全部课程）。
 */
@Composable
fun ChaoxingExamScreen(
    exams: List<CxExamItem>,
    onBack: () -> Unit,
    onOpenItem: (CxExamItem) -> Unit,
    isLoading: Boolean = false
) {
    BackHandler(enabled = true) { onBack() }

    if (isLoading && exams.isEmpty()) {
        AppLoadingState("正在加载考试…")
        return
    }

    // 待考 = 未交 且 还没到截止时间。已过截止的属于"已错过"，不算待考。
    val nowText = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
            .format(java.util.Date())
    }
    val pending = exams.count {
        !it.graded &&
            (it.statusText.contains("未交") || it.statusText.contains("Not submitted")) &&
            it.endTime.isNotBlank() && it.endTime >= nowText
    }
    val graded = exams.count { it.graded }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                HyperOSCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "已出成绩",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AppText(
                                text = "$graded / ${exams.size}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (pending > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF2196F3).copy(alpha = 0.16f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                AppText(
                                    text = "$pending 场待考",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF1565C0),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            items(exams.size) { i ->
                ExamRow(exams[i], nowText) { onOpenItem(exams[i]) }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun ExamRow(item: CxExamItem, nowText: String, onClick: () -> Unit) {
    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() }
                .padding(horizontal = 4.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                AppText(
                    text = if (item.endTime.isBlank()) item.timeText
                    else "${item.startTime}  至  ${item.endTime}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (item.graded) Color(0xFF4CAF50).copy(alpha = 0.14f)
                                else Color(0xFF2196F3).copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        AppText(
                            text = when {
                                item.graded -> "已出分"
                                item.statusText.contains("未交") && item.endTime.isNotBlank() &&
                                    item.endTime < nowText -> "已错过"
                                else -> item.statusText.ifBlank { "未考" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = when {
                                item.graded -> Color(0xFF3D9A46)
                                item.statusText.contains("未交") && item.endTime.isNotBlank() &&
                                    item.endTime < nowText -> Color(0xFF9E9E9E)
                                else -> Color(0xFF1565C0)
                            }
                        )
                    }
                    if (item.score.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = "${item.score} 分",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE07B00)
                        )
                    }
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}
