package com.example.a8319schedule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import com.example.a8319schedule.data.CxWorkItem
import com.example.a8319schedule.data.CxExamItem
import com.example.a8319schedule.data.ChaoxingExamParser
import com.example.a8319schedule.data.ChaoxingAuth
import com.example.a8319schedule.data.ChaoxingService
import com.example.a8319schedule.data.CourseColors
import com.example.a8319schedule.data.CxCourseItem
import com.example.a8319schedule.ui.components.LiquidGlassTabs
import com.example.a8319schedule.ui.components.LiquidTabItem
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.components.studioTintedFrame
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppText

/**
 * 学习通页面。
 *
 * 登录态来自 [ChaoxingAuth]，课程来自 [ChaoxingService]；
 * 未登录时功能入口全部置灰，避免出现"点得到但没数据"的空壳。
 */
@Composable
fun ChaoxingScreen(
    isLoggedIn: Boolean,
    onBack: () -> Unit,
    onOpenAllWorks: () -> Unit = {},
    onOpenExams: () -> Unit = {},
    onOpenCourseList: (List<CxCourseItem>) -> Unit = {},
    onLogin: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenCourse: (CxCourseItem) -> Unit = {},
    onScanSign: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary

    var courses by remember { mutableStateOf<List<CxCourseItem>>(emptyList()) }
    var realName by remember { mutableStateOf(ChaoxingAuth.realName(context)) }
    var pendingWorks by remember { mutableStateOf<List<CxWorkItem>>(emptyList()) }
    var pendingExams by remember { mutableStateOf<List<CxExamItem>>(emptyList()) }
    var avatar by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var hasUnread by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // 登录后拉一次课程列表；退出登录即时清空，避免残留上一账号的数据
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn) {
            isLoading = true
            if (isLoggedIn) {
                ChaoxingAuth.uid(context)?.let { u ->
                    if (avatar == null) avatar = ChaoxingService.fetchAvatar(context, u)
                }
            }
            if (isLoggedIn && realName.isNullOrBlank()) {
                val n = ChaoxingService.fetchRealName()
                if (!n.isNullOrBlank()) {
                    ChaoxingAuth.saveRealName(context, n)
                    realName = n
                }
            }
            pendingExams = ChaoxingExamParser.sortForDisplay(ChaoxingService.fetchExams())
            val loaded = ChaoxingService.fetchCourses(context)
            courses = loaded
            // 作业要遍历课程，放后台不阻塞首页
            if (loaded.isNotEmpty()) {
                launch {
                    pendingWorks = ChaoxingService.syncAllWorks(loaded, "")
                        .map { it.second }
                        .distinctBy { it.name + "|" + it.url }
                }
            }
            isLoading = false
        } else {
            courses = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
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


                AppText(
                    text = "学习通",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = {
                            hasUnread = false
                            scope.launch { }
                        },
                        enabled = isLoggedIn
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "消息",
                            tint = if (isLoggedIn) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                    if (hasUnread) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30))
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame()
                ) {
                    CxAccountCard(
                        isLoggedIn = isLoggedIn,
                        uid = ChaoxingAuth.uid(context),
                        realName = realName,
                        avatar = avatar,
                        loginAt = ChaoxingAuth.loginAt(context),
                        primaryColor = primaryColor,
                        onLogin = onLogin,
                        onLogout = onLogout,
                        framed = false
                    )
                    if (isLoggedIn) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = primaryColor.copy(alpha = 0.35f)
                        )
                        CxSummaryCard(
                            courseCount = courses.size,
                            isLoading = isLoading,
                            primaryColor = primaryColor,
                            framed = false
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "我的课程",
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                CxCourseEntry(
                    enabled = isLoggedIn && courses.isNotEmpty(),
                    courseCount = courses.size,
                    isLoading = isLoading,
                    onClick = { onOpenCourseList(courses) }
                )
            }

            item {
                SectionHeader(title = "快捷入口", modifier = Modifier.padding(top = 8.dp))
            }

            item {
                CxQuickEntries(
                    enabled = isLoggedIn,
                    onEntryClick = { label ->
                        when (label) {
                            "签到" -> onScanSign()
                            "作业" -> onOpenAllWorks()
                            "考试" -> onOpenExams()
                        }
                    }
                )
            }

            // 未完成的作业 / 未开始的考试
            item {
                CxRemainingTabs(
                    enabled = isLoggedIn,
                    works = pendingWorks,
                    exams = pendingExams,
                    onOpenWorks = onOpenAllWorks,
                    onOpenExams = onOpenExams
                )
            }
        }
    }
}

@Composable
private fun CxAccountCard(
    isLoggedIn: Boolean,
    uid: String?,
    realName: String?,
    avatar: android.graphics.Bitmap?,
    loginAt: Long,
    primaryColor: Color,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    framed: Boolean = true
) {
    if (!isLoggedIn) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (framed) Modifier.liquidGlassFrame() else Modifier)
                .clickable { onLogin() }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(primaryColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "登录学习通",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                AppText(
                    text = "同步课程、作业与任务点进度",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .background(primaryColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AppText(
                    text = "登录",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (framed) Modifier.liquidGlassFrame() else Modifier)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatar != null) {
                        androidx.compose.foundation.Image(
                            bitmap = avatar!!.asImageBitmap(),
                            contentDescription = "头像",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = realName?.takeIf { it.isNotBlank() } ?: "已登录学习通",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AppText(
                        text = buildLoginSubtitle(uid, loginAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AppText(
                    text = "退出",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clickable { onLogout() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
    }
}

private fun buildLoginSubtitle(uid: String?, loginAt: Long): String {
    val uidPart = if (uid.isNullOrEmpty()) "账号已连接" else "UID $uid"
    if (loginAt <= 0L) return uidPart
    val days = (System.currentTimeMillis() - loginAt) / (1000L * 60 * 60 * 24)
    val whenPart = if (days <= 0) "今天登录" else "登录 $days 天"
    return "$uidPart · $whenPart"
}

@Composable
private fun CxSummaryCard(
    courseCount: Int,
    isLoading: Boolean,
    primaryColor: Color,
    framed: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (framed) Modifier.liquidGlassFrame() else Modifier)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "已同步课程",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                AppText(
                    text = if (isLoading) "同步中…" else "$courseCount 门",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
    }
}

@Composable
private fun CxLoadingCard() {
    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            AppText(
                text = "正在同步课程…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun CxCourseRow(course: CxCourseItem, index: Int, onClick: () -> Unit) {
    val courseColor = Color(CourseColors.getColor(index))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .background(courseColor)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = course.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (course.teacher.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    AppText(
                        text = course.teacher,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .size(20.dp)
                    .padding(end = 4.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
    }
}

@Composable
private fun CxHintCard(text: String, primaryColor: Color) {
    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = primaryColor.copy(alpha = 0.28f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            AppText(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null) {
            AppText(
                text = actionText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun CxQuickEntries(enabled: Boolean, onEntryClick: (String) -> Unit) {
    val entries = listOf(
        Triple("签到", Icons.Default.QrCodeScanner, Color(0xFF00BCD4)),
        Triple("作业", Icons.Default.Assignment, Color(0xFF2196F3)),
        Triple("考试", Icons.Default.Event, Color(0xFFFF9500)),
        Triple("资料", Icons.Default.Description, Color(0xFF4CAF50))
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        entries.forEach { entry ->
            val label = entry.first
            val icon: ImageVector = entry.second
            val color = entry.third

            val accent = MaterialTheme.colorScheme.primary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassFrame()
                    .clickable(enabled = enabled) { onEntryClick(label) }
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (enabled) accent else accent.copy(alpha = 0.35f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                AppText(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                )
            }
        }
    }
}


/** 首页「我的课程」入口：不再把所有课程平铺，收束成一张卡 */
@Composable
private fun CxCourseEntry(
    enabled: Boolean,
    courseCount: Int,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame()
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            val accent = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.School,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "我的课程",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                AppText(
                    text = when {
                        isLoading -> "正在同步课程…"
                        courseCount > 0 -> "$courseCount 门课程"
                        else -> "暂无课程"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
}

/**
 * 首页快捷入口下方的两个 tab：剩余作业 / 剩余考试。
 * 只展示未完成、未开始的条目，点标题跳到完整列表。
 */
@Composable
private fun CxRemainingTabs(
    enabled: Boolean,
    works: List<CxWorkItem>,
    exams: List<CxExamItem>,
    onOpenWorks: () -> Unit,
    onOpenExams: () -> Unit
) {
    if (!enabled) return

    var selected by remember { mutableStateOf(0) }

    // 剩余作业：未完成且未过期
    // 剩余作业：未完成，且仍在倒计时（已过截止时间的不算）
    val pendingWorks = remember(works) {
        works.filter { it.remaining.startsWith("剩余") && !it.finished }
    }
    // 剩余考试：未交且未截止
    val nowText = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
            .format(java.util.Date())
    }
    val pendingExams = remember(exams) {
        exams.filter {
            !it.graded && it.statusText.contains("未交") &&
                it.endTime.isNotBlank() && it.endTime >= nowText
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LiquidGlassTabs(
            items = listOf(
                LiquidTabItem(
                    "剩余作业",
                    pendingWorks.size.takeIf { it > 0 }?.toString()
                ),
                LiquidTabItem(
                    "剩余考试",
                    pendingExams.size.takeIf { it > 0 }?.toString()
                )
            ),
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassFrame()
                .padding(vertical = 4.dp)
        ) {
            val list = if (selected == 0) pendingWorks.take(5) else pendingExams.take(5)
            if (list.isEmpty()) {
                AppText(
                    text = if (selected == 0) "没有未完成的作业" else "没有待开始的考试",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
                )
            } else {
                if (selected == 0) {
                    pendingWorks.take(5).forEach { w ->
                        RemainingRow(
                            title = w.name,
                            subtitle = w.remaining.ifBlank { w.status },
                            badge = w.status
                        )
                    }
                } else {
                    pendingExams.take(5).forEach { e ->
                        RemainingRow(
                            title = e.name,
                            subtitle = "${e.startTime} 至 ${e.endTime}",
                            badge = "未考"
                        )
                    }
                }
                AppText(
                    text = "查看全部 >",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (selected == 0) onOpenWorks() else onOpenExams() }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun RemainingRow(title: String, subtitle: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            AppText(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        AppText(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
