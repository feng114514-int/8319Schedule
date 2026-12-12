package com.example.a8319schedule.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.example.a8319schedule.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.ui.components.CurrentUpdateAnnouncement
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.viewmodel.ScheduleViewModel
import top.yukonga.miuix.kmp.basic.*

@Composable
fun MyScreen(
    scheduleViewModel: ScheduleViewModel = viewModel(),
    onNavigateToScheduleManagement: () -> Unit = {},
    onNavigateToSettingsHub: () -> Unit = {},
    onNavigateToImport: () -> Unit = {},
    onNavigateToUpdateOtherInfo: () -> Unit = {},
    onNavigateToExamList: () -> Unit = {},
    onNavigateToScore: () -> Unit = {},
    onNavigateToTrainingPlan: () -> Unit = {},
    onNavigateToExport: () -> Unit = {},
    onNavigateToAIChat: () -> Unit = {},
    onNavigateToAIVisionImport: () -> Unit = {},
    onNavigateToShareCode: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // 顶部导航栏 - HyperOS 风格
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                
                Text(
                    text = "我的",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // 用户信息卡片 - HyperOS 渐变风格
            item {
                HyperOSProfileCard(
                    appName = "江理课程表",
                    version = "v${CurrentUpdateAnnouncement.version}",
                    slogan = "志存高远，责任为先",
                    primaryColor = primaryColor
                )
            }
            
            // 功能菜单区标题
            item {
                Text(
                    text = "功能",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            // 功能组：同一栏目的行直接相连，用主题色细线分隔
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame()
                ) {
                    MyMenuItem(
                        title = "课表管理",
                        description = "管理多个课表",
                        iconVector = Icons.Default.CalendarViewWeek,
                        onClick = onNavigateToScheduleManagement,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "导入课表",
                        description = "从教务系统导入新课表",
                        iconVector = Icons.Default.Download,
                        onClick = onNavigateToImport,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "更新其它信息",
                        description = "单独导入考试/成绩/培养方案",
                        iconVector = Icons.Default.Sync,
                        onClick = onNavigateToUpdateOtherInfo,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "考试安排",
                        description = "查看本学期考试安排",
                        iconVector = Icons.Default.Event,
                        onClick = onNavigateToExamList,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "成绩查询",
                        description = "查看历史成绩和绩点",
                        iconVector = Icons.Default.Grade,
                        onClick = onNavigateToScore,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "培养方案",
                        description = "查看培养方案和执行计划",
                        iconVector = Icons.Default.MenuBook,
                        onClick = onNavigateToTrainingPlan,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "导出课表",
                        description = "导出当前课表数据",
                        iconVector = Icons.Default.Share,
                        onClick = onNavigateToExport,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "分享课表",
                        description = "生成分享码或从分享码导入",
                        iconVector = Icons.Default.QrCode,
                        onClick = onNavigateToShareCode,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "设置",
                        description = "课表、小部件、通知与 AI 设置",
                        iconVector = Icons.Default.Settings,
                        onClick = onNavigateToSettingsHub,
                        primaryColor = primaryColor
                    )
                }
            }

            // AI 助手区标题
            item {
                Text(
                    text = "AI 助手",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame()
                ) {
                    MyMenuItem(
                        title = "AI助手",
                        description = "用AI帮你管理信息",
                        iconVector = Icons.Default.Chat,
                        onClick = onNavigateToAIChat,
                        primaryColor = primaryColor
                    )
                    MyMenuDivider()
                    MyMenuItem(
                        title = "AI导入（敬请期待）",
                        description = "拍照或上传课表图片识别导入",
                        iconVector = Icons.Default.PhotoCamera,
                        onClick = onNavigateToAIVisionImport,
                        primaryColor = primaryColor
                    )
                }
            }
            
            // 关于信息
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "关于",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame()
                        .padding(16.dp)
                ) {
                        Text(
                            text = "关于江理课程表",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "欢迎使用江理课程表，支持从教务系统一键导入课表、培养方案、考试时间、考试成绩，支持分享课表、多课表切换、将课表导出为日历文件、查看成绩可视化图等。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "鸣谢",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "虚拟现实技术 许晨\n电气工程及其自动化 陶学帅\n材料成型与控制工程 宁佳俊\n软件工程 李翰深\n软件工程 林惠康\n" +
                                    "虚拟现实技术 张志凯\n软件工程 徐强\n化学工程与工艺 曾庆灵\n化学工程与工艺 李强\n计算机科学与技术 黄川云\n机械电子工程 郭超\n网络空间安全 朱祥云\nZero_One工作室\n(排名不分先后)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "特别鸣谢",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "拾光课程表\n本项目初期曾向拾光课程表借鉴教务系统课表导入经验",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "交流群",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "1137435565",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
            
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun MyMenuDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.45f)
    )
}

@Composable
fun HyperOSProfileCard(
    appName: String,
    version: String,
    slogan: String,
    primaryColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 校徽直接放在页面底色上，不加任何底板
        Icon(
            painter = painterResource(R.drawable.ic_notification_jxust),
            contentDescription = "江西理工大学校徽",
            tint = primaryColor,
            modifier = Modifier.size(94.dp)
        )
            
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = appName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = version,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = slogan,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}

@Composable
fun MyMenuItem(
    title: String,
    description: String,
    iconVector: ImageVector,
    onClick: () -> Unit,
    primaryColor: Color,
    showArrow: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            // 图标不加底板，直接使用主题色
            Icon(
                imageVector = iconVector,
                contentDescription = title,
                tint = primaryColor,
                modifier = Modifier.size(26.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (showArrow) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "进入",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = 180f }
                )
            }
    }
}
