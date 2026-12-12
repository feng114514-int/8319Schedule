package com.example.a8319schedule.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.PeriodTime
import com.example.a8319schedule.data.ScheduleSettingsManager
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.AppPageHeader
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.components.AppTextTone
import com.example.a8319schedule.ui.components.HyperOSAlertDialog
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.viewmodel.ScheduleViewModel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.TextField
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TimeField {
    Start,
    End
}

@Composable
fun ScheduleSettingsScreen(
    settingsManager: ScheduleSettingsManager,
    scheduleViewModel: ScheduleViewModel,
    onNavigateBack: () -> Unit,
    onSaveComplete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by settingsManager.settings.collectAsState(initial = null)
    val activeSchedule by scheduleViewModel.activeSchedule.collectAsState()

    val bigDateFormat = remember { SimpleDateFormat("M月d日", Locale.CHINA) }
    val yearWeekdayFormat = remember {
        SimpleDateFormat("yyyy年 · EEEE", Locale.CHINA)
    }

    var startDate by remember { mutableStateOf(Date()) }
    var startDateLoaded by remember { mutableStateOf(false) }
    var periodTimes by remember {
        mutableStateOf(ScheduleSettingsManager.DEFAULT_TIMES)
    }
    var periodTimesLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(activeSchedule, settings) {
        if (!startDateLoaded) {
            val millis = activeSchedule?.startDate?.takeIf { it > 0 }
                ?: settings?.startDate?.takeIf { it > 0 }
            if (millis != null) {
                startDate = Date(millis)
                startDateLoaded = true
            }
        }
    }
    LaunchedEffect(settings) {
        val saved = settings ?: return@LaunchedEffect
        if (!periodTimesLoaded) {
            periodTimes = saved.periodTimes
            periodTimesLoaded = true
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var editingPeriod by remember { mutableStateOf<Int?>(null) }
    var editingField by remember { mutableStateOf(TimeField.Start) }

    fun refreshFromSchedule() {
        val schedule = scheduleViewModel.activeSchedule.value
        if (schedule != null && schedule.startDate > 0) {
            startDate = Date(schedule.startDate)
            startDateLoaded = true
            Toast.makeText(context, "已跟随当前课表日期", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "当前课表没有设置开学日期", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveAll() {
        scope.launch {
            val schedule = scheduleViewModel.activeSchedule.value
            if (schedule != null) {
                scheduleViewModel.updateStartDateAndWait(schedule.id, startDate.time)
                settingsManager.saveDates(startDate.time)
            }
            settingsManager.saveAllPeriodTimes(periodTimes)
            val message = if (schedule != null) {
                "课表设置已保存"
            } else {
                "上课时间已保存，但当前没有激活课表"
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onSaveComplete()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(modifier = Modifier.fillMaxSize()) {
            AppPageHeader(
                title = "课表设置",
                subtitle = "开学日期与每节课的上课时间",
                onClose = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CourseEditorSection(
                    index = "01",
                    title = "学期日期",
                    trailing = {
                        AppText(
                            text = "共 20 周",
                            fontSize = 10.sp,
                            tone = AppTextTone.Muted
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "开学日期",
                                fontSize = 11.sp,
                                tone = AppTextTone.Secondary
                            )
                            Spacer(Modifier.height(5.dp))
                            AppText(
                                text = bigDateFormat.format(startDate),
                                fontSize = 25.sp,
                                fontWeight = FontWeight.SemiBold,
                                tone = AppTextTone.Primary
                            )
                            Spacer(Modifier.height(4.dp))
                            AppText(
                                text = yearWeekdayFormat.format(startDate),
                                fontSize = 11.sp,
                                tone = AppTextTone.Muted
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(StudioAccent.copy(alpha = 0.12f))
                                .border(
                                    1.dp,
                                    StudioAccent.copy(alpha = 0.24f),
                                    RoundedCornerShape(50)
                                )
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            AppText(
                                text = "修改",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                tone = AppTextTone.Accent
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    SettingsDivider()
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { refreshFromSchedule() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = StudioMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "跟随当前课表日期",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                tone = AppTextTone.Primary
                            )
                            AppText(
                                text = if (activeSchedule == null) {
                                    "当前没有激活的课表"
                                } else {
                                    "重新读取这门课表的开学日期"
                                },
                                fontSize = 9.5.sp,
                                tone = AppTextTone.Muted,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = StudioMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    AppText(
                        text = "修改后，课表周次和上课提醒会按新日期重新计算。",
                        fontSize = 9.5.sp,
                        tone = AppTextTone.Muted
                    )
                }

                CourseEditorSection(
                    index = "02",
                    title = "上课时间",
                    trailing = {
                        AppText(
                            text = "点击时间修改",
                            fontSize = 9.5.sp,
                            tone = AppTextTone.Muted
                        )
                    }
                ) {
                    periodTimes.forEachIndexed { index, periodTime ->
                        if (index > 0) {
                            SettingsDivider(Modifier.padding(vertical = 4.dp))
                        }
                        PeriodTimeRow(
                            periodTime = periodTime,
                            onEditStart = {
                                editingPeriod = periodTime.period
                                editingField = TimeField.Start
                            },
                            onEditEnd = {
                                editingPeriod = periodTime.period
                                editingField = TimeField.End
                            }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    AppText(
                        text = "这些时间会同步到课表左侧时间列、上课提醒和桌面小部件。",
                        fontSize = 9.5.sp,
                        tone = AppTextTone.Muted
                    )
                }

                Spacer(Modifier.height(6.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame(26.dp)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CourseEditorDialogPill(
                        text = "取消",
                        filled = false,
                        modifier = Modifier.weight(0.36f),
                        onClick = onNavigateBack
                    )
                    CourseEditorDialogPill(
                        text = "保存设置",
                        filled = true,
                        modifier = Modifier.weight(0.64f),
                        onClick = { saveAll() }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        ScheduleDatePickerDialog(
            initialDate = startDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = { date ->
                startDate = date
                startDateLoaded = true
                showDatePicker = false
            }
        )
    }

    val period = editingPeriod
    if (period != null) {
        val current = periodTimes.firstOrNull { it.period == period }
        ScheduleTimePickerDialog(
            period = period,
            field = editingField,
            currentTime = if (editingField == TimeField.Start) {
                current?.startTime.orEmpty()
            } else {
                current?.endTime.orEmpty()
            },
            onDismiss = { editingPeriod = null },
            onConfirm = { newTime ->
                periodTimes = periodTimes.map {
                    if (it.period == period) {
                        if (editingField == TimeField.Start) {
                            it.copy(startTime = newTime)
                        } else {
                            it.copy(endTime = newTime)
                        }
                    } else {
                        it
                    }
                }
                editingPeriod = null
            }
        )
    }
}

@Composable
private fun PeriodTimeRow(
    periodTime: PeriodTime,
    onEditStart: () -> Unit,
    onEditEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(29.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioAccent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = "${periodTime.period}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Accent
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = "第 ${periodTime.period} 节",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                tone = AppTextTone.Primary
            )
            val duration = durationMinutes(periodTime.startTime, periodTime.endTime)
            AppText(
                text = when {
                    duration == null -> "时间未完整"
                    duration <= 0 -> "时间顺序待调整"
                    else -> "共 $duration 分钟"
                },
                fontSize = 9.5.sp,
                tone = AppTextTone.Muted,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
        TimeChip(text = periodTime.startTime, onClick = onEditStart)
        AppText(
            text = "–",
            fontSize = 10.sp,
            tone = AppTextTone.Muted,
            modifier = Modifier.padding(horizontal = 5.dp)
        )
        TimeChip(text = periodTime.endTime, onClick = onEditEnd)
    }
}

@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.28f),
                RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        AppText(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            tone = AppTextTone.Accent
        )
    }
}

@Composable
private fun SettingsDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.26f))
    )
}

private fun durationMinutes(start: String, end: String): Int? {
    fun minutes(value: String): Int? {
        val hour = value.substringBefore(":").toIntOrNull() ?: return null
        val minute = value.substringAfter(":", "").toIntOrNull() ?: return null
        return hour * 60 + minute
    }
    val startMinutes = minutes(start) ?: return null
    val endMinutes = minutes(end) ?: return null
    return endMinutes - startMinutes
}

@Composable
private fun ScheduleDatePickerDialog(
    initialDate: Date,
    onDismiss: () -> Unit,
    onDateSelected: (Date) -> Unit
) {
    val initialLocal = remember(initialDate) {
        initialDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
    }
    var selectedDate by remember { mutableStateOf(initialLocal) }
    var displayMonth by remember { mutableStateOf(YearMonth.from(initialLocal)) }
    val today = remember { LocalDate.now() }

    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = StudioPaper.copy(alpha = 0.97f),
        overlayColor = StudioAccent.copy(alpha = 0.04f),
        borderColor = StudioInk.copy(alpha = 0.12f)
    ) { closeWith ->
        AppText(
            text = "选择开学日期",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            tone = AppTextTone.Primary
        )
        AppText(
            text = "课表周次会从这一天开始计算",
            fontSize = 11.sp,
            tone = AppTextTone.Muted,
            modifier = Modifier.padding(top = 3.dp)
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonthNavButton(
                icon = Icons.Default.KeyboardArrowLeft,
                contentDescription = "上个月",
                onClick = { displayMonth = displayMonth.minusMonths(1) }
            )
            AppText(
                text = "${displayMonth.year}年${displayMonth.monthValue}月",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            MonthNavButton(
                icon = Icons.Default.KeyboardArrowRight,
                contentDescription = "下个月",
                onClick = { displayMonth = displayMonth.plusMonths(1) }
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("日", "一", "二", "三", "四", "五", "六").forEach { label ->
                AppText(
                    text = label,
                    fontSize = 10.sp,
                    tone = AppTextTone.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val firstDay = displayMonth.atDay(1)
        val leading = firstDay.dayOfWeek.value % 7
        val daysInMonth = displayMonth.lengthOfMonth()
        val cells = ((leading + daysInMonth + 6) / 7) * 7

        for (row in 0 until cells / 7) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (column in 0 until 7) {
                    val index = row * 7 + column
                    val day = index - leading + 1
                    if (day in 1..daysInMonth) {
                        val date = displayMonth.atDay(day)
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) StudioAccent else Color.Transparent
                                )
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(
                                            1.dp,
                                            StudioAccent.copy(alpha = 0.45f),
                                            CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedDate = date },
                            contentAlignment = Alignment.Center
                        ) {
                            AppText(
                                text = "$day",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Medium
                                },
                                tone = if (isSelected) {
                                    AppTextTone.OnAccent
                                } else {
                                    AppTextTone.Primary
                                }
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CourseEditorDialogPill(
                text = "取消",
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = { closeWith { onDismiss() } }
            )
            CourseEditorDialogPill(
                text = "确定",
                filled = true,
                modifier = Modifier.weight(1f),
                onClick = {
                    closeWith {
                        onDateSelected(
                            Date.from(
                                selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant()
                            )
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun MonthNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = StudioInkSoft,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ScheduleTimePickerDialog(
    period: Int,
    field: TimeField,
    currentTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var hour by remember(currentTime) {
        mutableIntStateOf(currentTime.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: 8)
    }
    var minute by remember(currentTime) {
        mutableIntStateOf(currentTime.substringAfter(":", "").toIntOrNull()?.coerceIn(0, 59) ?: 0)
    }

    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = StudioPaper.copy(alpha = 0.97f),
        overlayColor = StudioAccent.copy(alpha = 0.04f),
        borderColor = StudioInk.copy(alpha = 0.12f)
    ) { closeWith ->
        AppText(
            text = "第 $period 节 · ${if (field == TimeField.Start) "开始时间" else "结束时间"}",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            tone = AppTextTone.Primary
        )
        AppText(
            text = "用加减按钮调整小时和分钟",
            fontSize = 11.sp,
            tone = AppTextTone.Muted,
            modifier = Modifier.padding(top = 3.dp)
        )

        Spacer(Modifier.height(14.dp))

        AppText(
            text = "%02d:%02d".format(hour, minute),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            tone = AppTextTone.Accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimeUnitStepper(
                label = "时",
                value = hour,
                min = 0,
                max = 23,
                step = 1,
                modifier = Modifier.weight(1f),
                onValueChange = { hour = it }
            )
            TimeUnitStepper(
                label = "分",
                value = minute,
                min = 0,
                max = 59,
                step = 5,
                modifier = Modifier.weight(1f),
                onValueChange = { minute = it }
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CourseEditorDialogPill(
                text = "取消",
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = { closeWith { onDismiss() } }
            )
            CourseEditorDialogPill(
                text = "确定",
                filled = true,
                modifier = Modifier.weight(1f),
                onClick = {
                    closeWith {
                        onConfirm("%02d:%02d".format(hour, minute))
                    }
                }
            )
        }
    }
}

@Composable
private fun TimeUnitStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = modifier) {
        AppText(
            text = label,
            fontSize = 10.sp,
            tone = AppTextTone.Muted
        )
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.10f))
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.28f),
                    RoundedCornerShape(50)
                )
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperButton(
                icon = Icons.Default.Remove,
                contentDescription = "减少$label",
                onClick = {
                    onValueChange((value - step).coerceIn(min, max))
                }
            )
            AppText(
                text = value.toString().padStart(2, '0'),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            StepperButton(
                icon = Icons.Default.Add,
                contentDescription = "增加$label",
                onClick = {
                    onValueChange((value + step).coerceIn(min, max))
                }
            )
        }
    }
}

@Composable
private fun StepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = StudioInkSoft,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun HyperOSDatePickerDialog(
    visible: Boolean,
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    initialDate: Date = Date()
) {
    val calendar = Calendar.getInstance().apply {
        time = initialDate
    }
    var year by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var day by remember { mutableStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }
    var showError by remember { mutableStateOf(false) }

    HyperOSAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "选择日期",
        onConfirm = {
            if (year <= 0 || month < 0 || month > 11 || day <= 0) {
                showError = true
            } else {
                try {
                    val cal = Calendar.getInstance()
                    cal.set(year, month, 1)
                    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    if (day > maxDay) {
                        showError = true
                        return@HyperOSAlertDialog
                    }
                    cal.set(year, month, day)
                    onDateSelected(cal.time)
                } catch (e: Exception) {
                    showError = true
                }
            }
        }
    ) {
        if (showError) {
            AppText(
                text = "请完整填写日期信息",
                color = MaterialTheme.colorScheme.error,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText("年: ", modifier = Modifier.width(60.dp))
            TextField(
                value = if (year > 0) year.toString() else "",
                onValueChange = { year = if (it.isEmpty()) 0 else it.toIntOrNull() ?: year },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(100.dp),
                singleLine = true,
                cornerRadius = 8.dp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText("月: ", modifier = Modifier.width(60.dp))
            TextField(
                value = if (month >= 0 && month < 12) (month + 1).toString() else "",
                onValueChange = { month = if (it.isEmpty()) -1 else (it.toIntOrNull()?.minus(1) ?: month).coerceIn(0, 11) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(100.dp),
                singleLine = true,
                cornerRadius = 8.dp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText("日: ", modifier = Modifier.width(60.dp))
            TextField(
                value = if (day > 0) day.toString() else "",
                onValueChange = { day = if (it.isEmpty()) 0 else it.toIntOrNull() ?: day },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(100.dp),
                singleLine = true,
                cornerRadius = 8.dp
            )
        }
    }
}
