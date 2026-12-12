package com.example.a8319schedule.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.Exam
import com.example.a8319schedule.data.ExamParser
import com.example.a8319schedule.ui.components.HyperOSAlertDialog
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.viewmodel.ExamViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExamListScreen(
    onNavigateBack: () -> Unit,
    examViewModel: ExamViewModel = viewModel()
) {
    val exams by examViewModel.exams.collectAsState()

    var dialogVisible by remember { mutableStateOf(false) }
    var expandedExamId by remember { mutableStateOf<Long?>(null) }

    fun openAdd() {
        dialogVisible = true
    }

    val now = System.currentTimeMillis()
    val sorted = exams.sortedWith(
        compareBy { if (it.examStartTimestamp > 0) it.examStartTimestamp else Long.MAX_VALUE }
    )
    val upcoming = sorted.filter { !isPastExam(it, now) }
    val past = sorted.filter { isPastExam(it, now) }
    val nearest = upcoming.minByOrNull {
        if (it.examStartTimestamp > 0) it.examStartTimestamp else Long.MAX_VALUE
    }
    val nearestLabel = nearest?.let { countdownText(it.examStartTimestamp) } ?: "—"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "考试安排",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioInk
                )
                Text(
                    text = "共 ${exams.size} 场考试",
                    fontSize = 11.sp,
                    color = StudioMuted
                )
            }
            AddExamPill(onClick = { openAdd() })
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ExamSummaryCard(
                    upcoming = upcoming.size,
                    past = past.size,
                    nearest = nearestLabel
                )
            }

            if (exams.isEmpty()) {
                item {
                    EmptyExamCard(onAdd = { openAdd() })
                }
            } else {
                if (upcoming.isNotEmpty()) {
                    item {
                        ExamSectionHeader(
                            title = "待考",
                            count = upcoming.size,
                            color = StudioAccent
                        )
                    }
                    items(upcoming, key = { it.id }) { exam ->
                        ExamCard(
                            exam = exam,
                            isPast = false,
                            expanded = expandedExamId == exam.id,
                            onClick = {
                                expandedExamId =
                                    if (expandedExamId == exam.id) null else exam.id
                            },
                            onSave = { updated ->
                                examViewModel.updateExam(updated)
                                expandedExamId = null
                            },
                            onDelete = {
                                examViewModel.deleteExam(exam.id)
                                expandedExamId = null
                            },
                            onCollapse = { expandedExamId = null }
                        )
                    }
                }

                if (past.isNotEmpty()) {
                    item {
                        ExamSectionHeader(
                            title = "已结束",
                            count = past.size,
                            color = StudioMuted
                        )
                    }
                    items(past, key = { it.id }) { exam ->
                        ExamCard(
                            exam = exam,
                            isPast = true,
                            expanded = expandedExamId == exam.id,
                            onClick = {
                                expandedExamId =
                                    if (expandedExamId == exam.id) null else exam.id
                            },
                            onSave = { updated ->
                                examViewModel.updateExam(updated)
                                expandedExamId = null
                            },
                            onDelete = {
                                examViewModel.deleteExam(exam.id)
                                expandedExamId = null
                            },
                            onCollapse = { expandedExamId = null }
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (dialogVisible) {
        ExamEditDialog(
            exam = null,
            onDismiss = { dialogVisible = false },
            onConfirm = { exam ->
                examViewModel.addExam(exam)
                dialogVisible = false
            }
        )
    }
}

@Composable
private fun AddExamPill(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, StudioLineStrong, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = StudioInkSoft,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = "添加",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = StudioInkSoft
        )
    }
}

@Composable
private fun ExamSummaryCard(upcoming: Int, past: Int, nearest: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(20.dp)
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SummaryStat(value = "$upcoming", label = "待考", color = StudioAccent)
        SummaryStat(value = "$past", label = "已结束", color = StudioMuted)
        SummaryStat(value = nearest, label = "最近", color = StudioAccent)
    }
}

@Composable
private fun SummaryStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = StudioMuted
        )
    }
}

@Composable
private fun ExamSectionHeader(title: String, count: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(4.dp, 15.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = StudioInk
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$count 场",
            fontSize = 10.sp,
            color = StudioMuted
        )
    }
}

@Composable
private fun EmptyExamCard(onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(22.dp)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(StudioAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Event,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "暂无考试安排",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = StudioInk
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "导入课表会自动获取，或直接手动添加",
            fontSize = 11.sp,
            color = StudioMuted
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(StudioAccent)
                .clickable { onAdd() }
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "添加考试",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun ExamCard(
    exam: Exam,
    isPast: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    onSave: (Exam) -> Unit,
    onDelete: () -> Unit,
    onCollapse: () -> Unit
) {
    var selectedAction by remember(exam.id) { mutableStateOf<Int?>(null) }
    LaunchedEffect(expanded) {
        if (expanded) selectedAction = null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassFrame(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            ExamDateBadge(exam = exam, isPast = isPast)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = exam.courseName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    ExamStatusPill(exam = exam, isPast = isPast)
                }

                Spacer(Modifier.height(8.dp))
                ExamInfoLine(
                    icon = Icons.Default.Event,
                    text = formatExamTime(exam.examTimeRaw, exam.examStartTimestamp),
                    color = StudioInkSoft
                )

                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExamInfoLine(
                        icon = Icons.Default.Place,
                        text = "考场 ${exam.examRoom.ifBlank { "未公布" }}",
                        color = StudioMuted,
                        modifier = Modifier.weight(1f)
                    )
                    ExamInfoLine(
                        icon = Icons.Default.Chair,
                        text = "座位 ${exam.seatNumber.ifBlank { "未分配" }}",
                        color = StudioMuted
                    )
                }

                val invigilators = listOf(exam.teacher, exam.invigilator)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                val staff = if (invigilators.isNotEmpty()) {
                    "监考 " + invigilators.joinToString("、")
                } else {
                    ""
                }
                if (staff.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = staff,
                        fontSize = 11.sp,
                        color = StudioMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(240, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(160))
        ) {
            Column {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    thickness = 1.dp,
                    color = Color.White.copy(alpha = 0.35f)
                )
                ExamActionTabs(
                    selected = selectedAction,
                    onSelect = { action ->
                        selectedAction =
                            if (selectedAction == action) null else action
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
                AnimatedContent(
                    targetState = selectedAction,
                    transitionSpec = {
                        val target = targetState
                        val initial = initialState
                        when {
                            target == null -> {
                                fadeIn(tween(160)) togetherWith
                                    (fadeOut(tween(160)) + shrinkVertically(
                                        animationSpec = tween(
                                            220,
                                            easing = FastOutSlowInEasing
                                        )
                                    ))
                            }
                            initial == null -> {
                                (fadeIn(tween(200)) + expandVertically(
                                    animationSpec = tween(
                                        260,
                                        easing = FastOutSlowInEasing
                                    )
                                )) togetherWith fadeOut(tween(120))
                            }
                            target > initial -> {
                                (slideInHorizontally(
                                    animationSpec = tween(
                                        260,
                                        easing = FastOutSlowInEasing
                                    )
                                ) { it } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(
                                            220,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { -it } + fadeOut(tween(160)))
                            }
                            else -> {
                                (slideInHorizontally(
                                    animationSpec = tween(
                                        260,
                                        easing = FastOutSlowInEasing
                                    )
                                ) { -it } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(
                                            220,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { it } + fadeOut(tween(160)))
                            }
                        }
                    },
                    label = "examActionContent"
                ) { action ->
                    when (action) {
                        0 -> ExamInlineEditor(
                            exam = exam,
                            onSave = onSave,
                            onCancel = onCollapse
                        )
                        1 -> ExamInlineDelete(
                            exam = exam,
                            onDelete = onDelete,
                            onCancel = onCollapse
                        )
                        else -> Box(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamActionTabs(
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ExamActionTab(
            label = "编辑",
            selected = selected == 0,
            tone = StudioAccent,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(0) }
        )
        ExamActionTab(
            label = "删除",
            selected = selected == 1,
            tone = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(1) }
        )
    }
}

@Composable
private fun ExamActionTab(
    label: String,
    selected: Boolean,
    tone: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (selected) {
            Color.White.copy(alpha = 0.55f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(200),
        label = "examActionTabBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) tone else StudioInkSoft,
        animationSpec = tween(200),
        label = "examActionTabFg"
    )
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = foreground
        )
    }
}

@Composable
private fun ExamInlineEditor(
    exam: Exam,
    onSave: (Exam) -> Unit,
    onCancel: () -> Unit
) {
    var courseName by remember(exam.id) { mutableStateOf(exam.courseName) }
    var date by remember(exam.id) {
        mutableStateOf(
            exam.examStartTimestamp.takeIf { it > 0 }?.let { Date(it) }
                ?: runCatching {
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        .parse(exam.examTimeRaw.substringBefore(" ").trim())
                }.getOrNull()
                ?: Date()
        )
    }
    var startTime by remember(exam.id) {
        mutableStateOf(
            exam.examTimeRaw.substringAfter(" ", "").substringBefore("~", "")
        )
    }
    var endTime by remember(exam.id) {
        mutableStateOf(exam.examTimeRaw.substringAfter("~", "").trim())
    }
    var examRoom by remember(exam.id) { mutableStateOf(exam.examRoom) }
    var seatNumber by remember(exam.id) { mutableStateOf(exam.seatNumber) }
    var teacher by remember(exam.id) { mutableStateOf(exam.teacher) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val timeRegex = Regex("^\\d{2}:\\d{2}$")
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    fun submit() {
        when {
            courseName.isBlank() -> {
                errorMsg = "请输入课程名称"
                return
            }
            !timeRegex.matches(startTime) -> {
                errorMsg = "开始时间格式应为 HH:mm，如 08:30"
                return
            }
            !timeRegex.matches(endTime) -> {
                errorMsg = "结束时间格式应为 HH:mm，如 10:30"
                return
            }
        }
        val dateStr = dateFmt.format(date)
        val timeRaw = "$dateStr $startTime~$endTime"
        val (startTs, endTs) = ExamParser.parseTime(timeRaw)
        if (startTs <= 0) {
            errorMsg = "时间解析失败，请检查输入"
            return
        }
        errorMsg = null
        onSave(
            exam.copy(
                courseName = courseName.trim(),
                examTimeRaw = timeRaw,
                examStartTimestamp = startTs,
                examEndTimestamp = endTs,
                examRoom = examRoom.trim(),
                seatNumber = seatNumber.trim(),
                teacher = teacher.trim()
            )
        )
    }

    Column(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
    ) {
        errorMsg?.let { msg ->
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        DialogField(
            label = "课程名称",
            value = courseName,
            onValueChange = { courseName = it }
        )
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "考试日期",
                modifier = Modifier.width(72.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = StudioInkSoft
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, StudioLine, RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = dateFmt.format(date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioInk
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "开始时间",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioInkSoft,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                ExamField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "结束时间",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioInkSoft,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                ExamField(
                    value = endTime,
                    onValueChange = { endTime = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Text(
            text = "格式：HH:mm，如 08:30",
            fontSize = 10.sp,
            color = StudioMuted,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(Modifier.height(10.dp))
        DialogField(
            label = "考场",
            value = examRoom,
            onValueChange = { examRoom = it }
        )
        Spacer(Modifier.height(8.dp))
        DialogField(
            label = "座位号",
            value = seatNumber,
            onValueChange = { seatNumber = it }
        )
        Spacer(Modifier.height(8.dp))
        DialogField(
            label = "监考教师",
            value = teacher,
            onValueChange = { teacher = it }
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExamInlineButton(
                text = "取消",
                icon = null,
                containerColor = Color.Transparent,
                contentColor = StudioInkSoft,
                borderColor = StudioLine,
                modifier = Modifier.weight(1f),
                onClick = onCancel
            )
            ExamInlineButton(
                text = "保存",
                icon = Icons.Default.Save,
                containerColor = StudioAccent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                borderColor = StudioAccent,
                modifier = Modifier.weight(1f),
                onClick = { submit() }
            )
        }
    }

    HyperOSDatePickerDialog(
        visible = showDatePicker,
        onDateSelected = {
            date = it
            showDatePicker = false
        },
        onDismiss = { showDatePicker = false },
        initialDate = date
    )
}

@Composable
private fun ExamInlineDelete(
    exam: Exam,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
    ) {
        Text(
            text = "删除考试",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = StudioInk
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "确定要删除「${exam.courseName}」的考试安排吗？此操作不可撤销。",
            fontSize = 12.sp,
            color = StudioMuted
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExamInlineButton(
                text = "取消",
                icon = null,
                containerColor = Color.Transparent,
                contentColor = StudioInkSoft,
                borderColor = StudioLine,
                modifier = Modifier.weight(1f),
                onClick = onCancel
            )
            ExamInlineButton(
                text = "删除",
                icon = Icons.Default.Delete,
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                contentColor = MaterialTheme.colorScheme.error,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                modifier = Modifier.weight(1f),
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ExamInlineButton(
    text: String,
    icon: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )
    }
}

@Composable
private fun ExamDateBadge(exam: Exam, isPast: Boolean) {
    val color = if (isPast) StudioMuted else StudioAccent
    val (month, day) = examDateParts(exam)
    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = month,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
        Text(
            text = day,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ExamStatusPill(exam: Exam, isPast: Boolean) {
    val text = when {
        isPast -> "已结束"
        exam.examStartTimestamp <= 0L -> "待定"
        else -> "还有 ${countdownText(exam.examStartTimestamp)}"
    }
    val color = if (isPast) StudioMuted else StudioAccent
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun ExamInfoLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color.copy(alpha = 0.75f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun isPastExam(exam: Exam, now: Long): Boolean {
    val end = if (exam.examEndTimestamp > 0) exam.examEndTimestamp else exam.examStartTimestamp
    return end > 0L && end < now
}

private fun countdownText(startTs: Long): String {
    if (startTs <= 0L) return "待定"
    val days = ((startTs - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)).toInt()
    return when {
        days <= 0 -> "今天"
        days == 1 -> "明天"
        days < 30 -> "${days}天"
        else -> "${days / 30}个月"
    }
}

private fun examDateParts(exam: Exam): Pair<String, String> {
    val date = if (exam.examStartTimestamp > 0L) {
        Date(exam.examStartTimestamp)
    } else {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .parse(exam.examTimeRaw.substringBefore(" ").trim())
        }.getOrNull()
    }
    return if (date != null) {
        val month = SimpleDateFormat("M月", Locale.getDefault()).format(date)
        val day = SimpleDateFormat("d", Locale.getDefault()).format(date)
        month to day
    } else {
        "待定" to "--"
    }
}

private fun formatExamTime(raw: String, timestamp: Long): String {
    return try {
        if (timestamp > 0) {
            val date = Date(timestamp)
            val monthDay = SimpleDateFormat("M月d日", Locale.getDefault()).format(date)
            val timeRange = raw.substringAfter(" ", "")
            "$monthDay $timeRange".replace("~", "-")
        } else {
            raw
        }
    } catch (e: Exception) {
        raw
    }
}

/**
 * 添加 / 编辑考试对话框
 * @param exam null 表示添加，非空表示编辑（预填该考试数据）
 */
@Composable
private fun ExamEditDialog(
    exam: Exam?,
    onDismiss: () -> Unit,
    onConfirm: (Exam) -> Unit
) {
    // 用 exam?.id 作为 key，确保编辑不同考试时状态重置
    var courseName by remember(exam?.id) {
        mutableStateOf(exam?.courseName ?: "")
    }
    var date by remember(exam?.id) {
        mutableStateOf(
            exam?.examStartTimestamp?.takeIf { it > 0 }?.let { Date(it) } ?: Date()
        )
    }
    // 从 examTimeRaw "yyyy-MM-dd HH:mm~HH:mm" 提取开始/结束时间
    var startTime by remember(exam?.id) {
        mutableStateOf(exam?.examTimeRaw?.substringAfter(" ", "")?.substringBefore("~", "") ?: "")
    }
    var endTime by remember(exam?.id) {
        mutableStateOf(exam?.examTimeRaw?.substringAfter("~", "")?.trim() ?: "")
    }
    var examRoom by remember(exam?.id) { mutableStateOf(exam?.examRoom ?: "") }
    var seatNumber by remember(exam?.id) { mutableStateOf(exam?.seatNumber ?: "") }
    var teacher by remember(exam?.id) { mutableStateOf(exam?.teacher ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val timeRegex = Regex("^\\d{2}:\\d{2}$")
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    HyperOSAlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = if (exam == null) "添加考试" else "编辑考试",
        confirmText = if (exam == null) "添加" else "保存",
        onConfirm = {
            // 校验
            when {
                courseName.isBlank() -> {
                    errorMsg = "请输入课程名称"
                    return@HyperOSAlertDialog
                }
                !timeRegex.matches(startTime) -> {
                    errorMsg = "开始时间格式应为 HH:mm，如 08:30"
                    return@HyperOSAlertDialog
                }
                !timeRegex.matches(endTime) -> {
                    errorMsg = "结束时间格式应为 HH:mm，如 10:30"
                    return@HyperOSAlertDialog
                }
            }

            // 拼时间串并解析时间戳
            val dateStr = dateFmt.format(date)
            val timeRaw = "$dateStr $startTime~$endTime"
            val (startTs, endTs) = ExamParser.parseTime(timeRaw)

            if (startTs <= 0) {
                errorMsg = "时间解析失败，请检查输入"
                return@HyperOSAlertDialog
            }

            // 构造 Exam：添加时用空模板，编辑时保留原 id/scheduleId
            val base = exam ?: Exam(
                scheduleId = 0,
                courseName = "",
                courseCode = "",
                sessionName = "",
                campus = "",
                teacher = "",
                invigilator = "",
                examTimeRaw = "",
                examStartTimestamp = 0,
                examEndTimestamp = 0,
                examRoom = "",
                seatNumber = "",
                admissionTicket = "",
                remark = "",
                xnxqid = ""
            )
            val result = base.copy(
                courseName = courseName.trim(),
                examTimeRaw = timeRaw,
                examStartTimestamp = startTs,
                examEndTimestamp = endTs,
                examRoom = examRoom.trim(),
                seatNumber = seatNumber.trim(),
                teacher = teacher.trim()
            )
            errorMsg = null
            onConfirm(result)
        }
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            // 错误提示
            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // 课程名称
            DialogField(
                label = "课程名称",
                value = courseName,
                onValueChange = { courseName = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 考试日期（点击弹出日期选择器）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "考试日期",
                    modifier = Modifier.width(72.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioInkSoft
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, StudioLine, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = dateFmt.format(date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 开始 / 结束时间
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "开始时间",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioInkSoft,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    ExamField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "结束时间",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioInkSoft,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    ExamField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "格式：HH:mm，如 08:30",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 考场
            DialogField(
                label = "考场",
                value = examRoom,
                onValueChange = { examRoom = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 座位号
            DialogField(
                label = "座位号",
                value = seatNumber,
                onValueChange = { seatNumber = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 监考教师
            DialogField(
                label = "监考教师",
                value = teacher,
                onValueChange = { teacher = it }
            )
        }
    }

    // 日期选择器（同包 public 函数，可直接调用）
    HyperOSDatePickerDialog(
        visible = showDatePicker,
        onDateSelected = {
            date = it
            showDatePicker = false
        },
        onDismiss = { showDatePicker = false },
        initialDate = date
    )
}

@Composable
private fun ExamField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioInk,
            unfocusedTextColor = StudioInk,
            focusedBorderColor = StudioAccent,
            unfocusedBorderColor = StudioLine,
            cursorColor = StudioAccent,
            focusedContainerColor = Color.White.copy(alpha = 0.12f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
        )
    )
}

/**
 * 对话框内单行表单字段：标签 + 输入框
 */
@Composable
private fun DialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            modifier = Modifier.width(72.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = StudioInkSoft
        )
        ExamField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f)
        )
    }
}
