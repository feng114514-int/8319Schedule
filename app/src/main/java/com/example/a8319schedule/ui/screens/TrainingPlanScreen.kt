package com.example.a8319schedule.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.example.a8319schedule.ui.components.LiquidGlassTabs
import com.example.a8319schedule.ui.components.LiquidTabItem
import com.example.a8319schedule.data.TrainingPlan
import com.example.a8319schedule.data.TrainingPlanAll
import com.example.a8319schedule.viewmodel.TrainingPlanViewModel
import top.yukonga.miuix.kmp.basic.*

private val TrainingPlanContentTopPadding = 124.dp

@Composable
fun TrainingPlanScreen(
    onNavigateBack: () -> Unit,
    trainingPlanViewModel: TrainingPlanViewModel = viewModel()
) {
    val plans by trainingPlanViewModel.trainingPlans.collectAsState()
    val allPlans by trainingPlanViewModel.allTrainingPlans.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(
                            animationSpec = tween(
                                320,
                                easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                            )
                        ) { it } + fadeIn(tween(240)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        280,
                                        easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
                                    )
                                ) { -it } + fadeOut(tween(200))
                            )
                    } else {
                        (slideInHorizontally(
                            animationSpec = tween(
                                320,
                                easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                            )
                        ) { -it } + fadeIn(tween(240)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(
                                        280,
                                        easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
                                    )
                                ) { it } + fadeOut(tween(200))
                            )
                    }
                },
                modifier = Modifier.fillMaxSize(),
                label = "planTabSlide"
            ) { tab ->
                when (tab) {
                    0 -> ExecutionPlanContent(plans = plans, primaryColor = primaryColor)
                    else -> AllPlansContent(allPlans = allPlans, primaryColor = primaryColor)
                }
            }

            LiquidGlassTabs(
                items = listOf(
                    LiquidTabItem("执行计划"),
                    LiquidTabItem("所有培养方案")
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                accentColor = primaryColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 60.dp
                    )
            )
        }
    }
}

@Composable
private fun ExecutionPlanContent(plans: List<TrainingPlan>, primaryColor: Color) {
    // 按学期分组
    val grouped = plans.groupBy { it.semester }
    val totalCourses = plans.size
    val totalCredits = plans.mapNotNull { it.credit.toDoubleOrNull() }.sum()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = TrainingPlanContentTopPadding,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 统计卡片
        item {
            StaggeredItem(0) {
                HyperOSCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(
                        color = primaryColor.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatItem(value = "$totalCourses", label = "课程", primaryColor = primaryColor)
                        StatItem(value = formatCredit(totalCredits), label = "总学分", primaryColor = primaryColor)
                        StatItem(value = "${grouped.size}", label = "学期", primaryColor = primaryColor)
                    }
                }
            }
        }

        var staggerIndex = 1

        if (plans.isEmpty()) {
            item {
                StaggeredItem(1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "暂无培养方案",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "导入课表时会自动获取培养方案",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                }
            }
        }

        // 按学期分组展示
        grouped.forEach { (semester, semesterPlans) ->
            val headerIndex = staggerIndex++
            item {
                StaggeredItem(headerIndex) {
                    SemesterHeader(
                        semester = semester,
                        count = semesterPlans.size,
                        primaryColor = primaryColor
                    )
                }
            }
            val startIndex = staggerIndex
            staggerIndex += semesterPlans.size
            itemsIndexed(semesterPlans, key = { _, plan -> plan.id }) { index, plan ->
                StaggeredItem(startIndex + index) {
                    PlanCard(plan = plan, primaryColor = primaryColor)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun StaggeredItem(
    index: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(10) * 42).toLong())
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "staggerCard"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * 26.dp.toPx()
            }
    ) {
        content()
    }
}

@Composable
private fun StatItem(value: String, label: String, primaryColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = primaryColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SemesterHeader(semester: String, count: Int, primaryColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(4.dp, 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(primaryColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = semester,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "（$count 门）",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlanCard(plan: TrainingPlan, primaryColor: Color) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(primaryColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = plan.courseCode,
                        fontSize = 12.sp,
                        color = onSurfaceVariant
                    )
                }
                // 学分标签
                Surface(
                    color = primaryColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "${plan.credit} 学分",
                        fontSize = 12.sp,
                        color = primaryColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 信息行：总学时 / 考核方式 / 课程性质
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlanTag(text = "总学时 ${plan.totalHours}")
                PlanTag(text = plan.assessmentType)
                PlanTag(text = plan.courseNature)
            }
        }
    }
}

@Composable
private fun PlanTag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

// ===================== 所有培养方案（课程设置总表） =====================

/**
 * 所有培养方案内容：支持按课程体系 / 按开课学期分组，并可按必修/选修筛选。
 */
@Composable
private fun AllPlansContent(allPlans: List<TrainingPlanAll>, primaryColor: Color) {
    // 分组方式：system=按课程体系 / semester=按开课学期
    var groupMode by remember { mutableStateOf("system") }
    // 筛选：all=全部 / required=必修 / optional=选修
    var filter by remember { mutableStateOf("all") }

    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    // 先按属性筛选（课程属性列：必修 / 任选 / 限选 等）
    val filtered = allPlans.filter { plan ->
        when (filter) {
            "required" -> plan.courseAttribute.trim() == "必修"
            "optional" -> plan.courseAttribute.trim() != "必修"
            else -> true
        }
    }

    // 统计
    val totalCourses = filtered.size
    val totalCredits = filtered.mapNotNull { it.credit.toDoubleOrNull() }.sum()
    val requiredCount = filtered.count { it.courseAttribute.trim() == "必修" }
    val optionalCount = filtered.count { it.courseAttribute.trim() != "必修" }

    // 再按选定维度分组
    val grouped: List<Pair<String, List<TrainingPlanAll>>> = when (groupMode) {
        "semester" -> filtered
            .groupBy { it.openSemester.ifBlank { "未安排" } }
            .toSortedMap(compareBy<String> { it.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it })
            .map { it.key to it.value }
        else -> filtered
            .groupBy { it.courseSystem.ifBlank { "未分类" } }
            .map { it.key to it.value }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = TrainingPlanContentTopPadding,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 统计卡片
        item {
            StaggeredItem(0) {
                HyperOSCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.defaultColors(
                        color = primaryColor.copy(alpha = 0.1f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatItem(value = "$totalCourses", label = "课程", primaryColor = primaryColor)
                        StatItem(value = formatCredit(totalCredits), label = "总学分", primaryColor = primaryColor)
                        StatItem(value = "$requiredCount", label = "必修", primaryColor = primaryColor)
                        StatItem(value = "$optionalCount", label = "选修", primaryColor = primaryColor)
                    }
                }
            }
        }

        // 分组方式切换
        item {
            StaggeredItem(1) {
                LiquidGlassTabs(
                    items = listOf(
                        LiquidTabItem("按课程体系"),
                        LiquidTabItem("按开课学期")
                    ),
                    selectedIndex = if (groupMode == "system") 0 else 1,
                    onSelect = { index ->
                        groupMode = if (index == 0) "system" else "semester"
                    },
                    accentColor = primaryColor
                )
            }
        }

        // 筛选
        item {
            StaggeredItem(2) {
                LiquidGlassTabs(
                    items = listOf(
                        LiquidTabItem("全部"),
                        LiquidTabItem("必修"),
                        LiquidTabItem("选修")
                    ),
                    selectedIndex = when (filter) {
                        "required" -> 1
                        "optional" -> 2
                        else -> 0
                    },
                    onSelect = { index ->
                        filter = when (index) {
                            1 -> "required"
                            2 -> "optional"
                            else -> "all"
                        }
                    },
                    accentColor = primaryColor
                )
            }
        }

        var staggerIndex = 3

        if (grouped.isEmpty()) {
            val emptyIndex = staggerIndex++
            item {
                StaggeredItem(emptyIndex) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (allPlans.isEmpty()) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        Text(
                            text = if (allPlans.isEmpty()) "暂无课程设置" else "当前筛选下无课程",
                            style = MaterialTheme.typography.titleMedium,
                            color = onSurfaceVariant
                        )
                        if (allPlans.isEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "导入课表时会自动获取培养方案",
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        } else {
            grouped.forEach { (title, list) ->
                val headerIndex = staggerIndex++
                item {
                    StaggeredItem(headerIndex) {
                        AllPlanGroupHeader(
                            title = title,
                            plans = list,
                            groupMode = groupMode,
                            primaryColor = primaryColor
                        )
                    }
                }
                val startIndex = staggerIndex
                staggerIndex += list.size
                itemsIndexed(list, key = { _, plan -> plan.id }) { index, plan ->
                    StaggeredItem(startIndex + index) {
                        AllPlanCard(plan = plan, primaryColor = primaryColor)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun AllPlanGroupHeader(
    title: String,
    plans: List<TrainingPlanAll>,
    groupMode: String,
    primaryColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(4.dp, 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(primaryColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        val displayTitle = if (groupMode == "semester") {
            val num = title.toIntOrNull()
            if (num != null) "第${num}学期" else title
        } else {
            title
        }
        Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(8.dp))
        val credits = plans.mapNotNull { it.credit.toDoubleOrNull() }.sum()
        Text(
            text = "（${plans.size} 门 · ${formatCredit(credits)} 学分）",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AllPlanCard(plan: TrainingPlanAll, primaryColor: Color) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    // 完成情况列：已修课程填入"已修（分数）"，未修为空
    val score = plan.completionStatus.trim()
    val completed = score.isNotEmpty()
    val doneColor = Color(0xFF34A853) // 绿色，表示已修完

    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (completed) doneColor.copy(alpha = 0.12f) else primaryColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (completed) Icons.Default.CheckCircle else Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = if (completed) doneColor else primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = plan.courseCode,
                        fontSize = 12.sp,
                        color = onSurfaceVariant
                    )
                }
                // 已修完显示绿色"已修（分数）"标签，未修显示学分标签
                Surface(
                    color = if (completed) doneColor.copy(alpha = 0.12f) else primaryColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = if (completed) "$score，${plan.credit.trim()} 学分" else "${plan.credit.trim()} 学分",
                        fontSize = 12.sp,
                        color = if (completed) doneColor else primaryColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 信息行：总学时 / 课程性质 / 课程属性 / 开设学期
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlanTag(text = "总学时 ${plan.totalHours}")
                if (plan.courseNature.isNotBlank()) PlanTag(text = plan.courseNature)
                if (plan.courseAttribute.isNotBlank()) PlanTag(text = plan.courseAttribute)
                val sem = plan.openSemester.trim()
                if (sem.isNotEmpty()) {
                    val num = sem.toIntOrNull()
                    PlanTag(text = if (num != null) "第${num}学期" else "学期 $sem")
                }
            }
        }
    }
}

private fun formatCredit(credit: Double): String {
    return if (credit % 1.0 == 0.0) credit.toInt().toString()
    else String.format("%.1f", credit)
}
