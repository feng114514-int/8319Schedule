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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.CxWorkItem
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppLoadingState
import com.example.a8319schedule.ui.components.AppText

/**
 * 原生作业列表页。
 * 数据来自 /mooc2/work/list 的解析结果（见 ChaoxingWorkParser）。
 */
@Composable
fun ChaoxingWorkScreen(
    title: String,
    works: List<Pair<String, CxWorkItem>>,
    onBack: () -> Unit,
    onOpenItem: (String, CxWorkItem) -> Unit,
    isLoading: Boolean = false
) {
    BackHandler(enabled = true) { onBack() }

    if (isLoading && works.isEmpty()) {
        AppLoadingState("正在加载作业…")
        return
    }

    val done = works.count { it.second.finished }
    val total = works.size
    val pending = works.count { !it.second.finished }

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
                                text = "已完成",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            AppText(
                                text = "$done / $total",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (pending > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFF9500).copy(alpha = 0.16f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                AppText(
                                    text = "$pending 个待交",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFE07B00),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            items(works.size) { i ->
                val (course, item) = works[i]
                WorkRow(course, item) { onOpenItem(course, item) }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun WorkRow(courseName: String, item: CxWorkItem, onClick: () -> Unit) {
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
                AppText(
                    text = courseName,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (item.finished) Color(0xFF4CAF50).copy(alpha = 0.14f)
                                else Color(0xFFFF9500).copy(alpha = 0.16f)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        AppText(
                            text = item.status.ifBlank { if (item.finished) "已完成" else "未交" },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (item.finished) Color(0xFF3D9A46) else Color(0xFFE07B00)
                        )
                    }
                    if (item.remaining.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = item.remaining,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (item.urgent) Color(0xFFE53935)
                            else MaterialTheme.colorScheme.onSurfaceVariant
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
