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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.CxMaterialItem
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppText

/**
 * 课程资料列表页（原生）。
 * 数据来自 stu-datalist，按文件夹/文件分类展示。
 */
@Composable
fun ChaoxingMaterialScreen(
    courseName: String,
    materials: List<CxMaterialItem>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onOpenItem: (CxMaterialItem) -> Unit
) {
    BackHandler(enabled = true) { onBack() }

    val folders = materials.filter { it.isFolder }
    val files = materials.filterNot { it.isFolder }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = courseName.ifBlank { "资料" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppText(
                    text = when {
                        isLoading -> "正在加载…"
                        materials.isEmpty() -> "暂无资料"
                        else -> "${files.size} 个文件" + if (folders.isNotEmpty()) " · ${folders.size} 个文件夹" else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (folders.isNotEmpty()) {
                item {
                    AppText(
                        text = "文件夹",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
                    )
                }
                items(folders.size) { i ->
                    MaterialRow(folders[i]) { onOpenItem(folders[i]) }
                }
            }
            if (files.isNotEmpty()) {
                item {
                    AppText(
                        text = "文件",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp)
                    )
                }
                items(files.size) { i ->
                    MaterialRow(files[i]) { onOpenItem(files[i]) }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun MaterialRow(item: CxMaterialItem, onClick: () -> Unit) {
    val (icon, tint) = iconFor(item)

    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() }
                .padding(horizontal = 4.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                AppText(
                    text = when {
                        item.isCourseware -> "教师课件"
                        item.isFolder -> "文件夹"
                        !item.downloadable -> "仅在线预览"
                        else -> item.type.uppercase().ifBlank { "文件" }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@Composable
private fun iconFor(item: CxMaterialItem): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> =
    when {
        item.isCourseware -> Icons.Default.Folder to Color(0xFF2196F3)
        item.isFolder -> Icons.Default.Folder to Color(0xFFFFB300)
        item.type.lowercase() == "pdf" -> Icons.Default.PictureAsPdf to Color(0xFFE53935)
        item.type.lowercase() in listOf("ppt", "pptx", "pps", "ppsx") ->
            Icons.Default.Slideshow to Color(0xFFF57C00)
        item.type.lowercase() in listOf("mp4", "avi", "mov", "flv") ->
            Icons.Default.Videocam to Color(0xFF7E57C2)
        else -> Icons.Default.Description to Color(0xFF546E7A)
    }
