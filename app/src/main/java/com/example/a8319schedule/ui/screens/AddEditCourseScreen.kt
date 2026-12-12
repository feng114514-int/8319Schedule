package com.example.a8319schedule.ui.screens

import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.CourseColors
import com.example.a8319schedule.data.CourseConflictDetector
import com.example.a8319schedule.data.ScheduleSettingsManager
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.ColorPalette
import com.example.a8319schedule.ui.components.CourseCard
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.components.StudioRangeSlider
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.viewmodel.CourseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun AddEditCourseScreen(
    viewModel: CourseViewModel,
    courseId: Long?,
    onNavigateBack: () -> Unit,
    showControls: Boolean = true,
    onEditThisWeek: ((Long, String, Int) -> Unit)? = null,
    settingsManager: ScheduleSettingsManager? = null
) {
    val scope = rememberCoroutineScope()

    suspend fun getCurrentWeek(): Int {
        return try {
            settingsManager?.let { manager ->
                val settings = manager.settings.first()
                manager.getCurrentWeek(settings)
            } ?: run {
                val calendar = Calendar.getInstance()
                val currentYear = calendar.get(Calendar.YEAR)
                val currentMonth = calendar.get(Calendar.MONTH)

                val semesterStartYear = if (currentMonth >= Calendar.FEBRUARY &&
                    currentMonth <= Calendar.JULY
                ) currentYear - 1 else currentYear

                val startOfMonth = Calendar.getInstance().apply {
                    set(Calendar.YEAR, semesterStartYear)
                    set(Calendar.MONTH, Calendar.SEPTEMBER)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val diffInDays =
                    (calendar.timeInMillis - startOfMonth.timeInMillis) / (1000 * 60 * 60 * 24)
                ((diffInDays / 7).toInt() + 1).coerceIn(1, 20)
            }
        } catch (e: Exception) {
            1
        }
    }

    var name by remember { mutableStateOf(TextFieldValue("")) }
    var teacher by remember { mutableStateOf(TextFieldValue("")) }
    var classroom by remember { mutableStateOf(TextFieldValue("")) }
    var dayOfWeek by remember { mutableStateOf(1) }
    var startWeek by remember { mutableStateOf(1) }
    var endWeek by remember { mutableStateOf(16) }
    var startPeriod by remember { mutableStateOf(1) }
    var endPeriod by remember { mutableStateOf(2) }
    var selectedColor by remember { mutableStateOf(0xFF4CAF50) }
    val pickerHsv = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(selectedColor.toInt(), it) }
    }
    var pickerHue by remember { mutableFloatStateOf(pickerHsv[0]) }
    var pickerSat by remember { mutableFloatStateOf(pickerHsv[1]) }
    var pickerValue by remember { mutableFloatStateOf(pickerHsv[2]) }

    var conflictDialogVisible by remember { mutableStateOf(false) }
    var conflictMessage by remember { mutableStateOf("") }
    var pendingSave by remember { mutableStateOf(false) }
    var deleteDialogVisible by remember { mutableStateOf(false) }

    var currentCourseInstanceId by remember { mutableStateOf("") }

    LaunchedEffect(courseId) {
        if (courseId != null) {
            val course = viewModel.getCourseById(courseId)
            if (course != null) {
                name = TextFieldValue(course.name)
                teacher = TextFieldValue(course.teacher)
                classroom = TextFieldValue(course.classroom)
                dayOfWeek = course.dayOfWeek
                startWeek = course.weekNumber
                endWeek = course.weekNumber
                startPeriod = course.startPeriod
                endPeriod = course.endPeriod
                selectedColor = course.color
                android.graphics.Color.colorToHSV(course.color.toInt(), pickerHsv)
                pickerHue = pickerHsv[0]
                pickerSat = pickerHsv[1]
                pickerValue = pickerHsv[2]
                currentCourseInstanceId = course.courseInstanceId
            }
        }
    }

    val courseColors = CourseColors.PALETTE
    val weekDayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val weekDayShort = listOf("一", "二", "三", "四", "五", "六", "日")

    fun saveCourse() {
        if (name.text.isBlank()) return

        scope.launch {
            val activeScheduleId = viewModel.activeScheduleId.value
            val existingCourses = viewModel.allCourses.value

            if (courseId != null) {
                val updatedCourse = viewModel.getCourseById(courseId) ?: return@launch
                val conflicts = CourseConflictDetector.detectConflictsForWeekRange(
                    name = name.text,
                    dayOfWeek = dayOfWeek,
                    startPeriod = startPeriod,
                    endPeriod = endPeriod,
                    startWeek = updatedCourse.weekNumber,
                    endWeek = updatedCourse.weekNumber,
                    scheduleId = activeScheduleId,
                    existingCourses = existingCourses,
                    excludeCourseId = courseId
                )

                if (conflicts.isNotEmpty() && !pendingSave) {
                    conflictMessage = CourseConflictDetector.formatConflicts(conflicts)
                    conflictDialogVisible = true
                    pendingSave = true
                    return@launch
                }

                pendingSave = false

                val course = viewModel.getCourseById(courseId)
                if (course != null) {
                    val effectiveGroupId = if (course.courseGroupId.isNotEmpty()) {
                        course.courseGroupId
                    } else {
                        "${course.name}_${course.teacher}_${course.classroom}_${course.startPeriod}"
                    }

                    val updated = course.copy(
                        name = name.text,
                        teacher = teacher.text,
                        classroom = classroom.text,
                        dayOfWeek = dayOfWeek,
                        weekNumber = course.weekNumber,
                        startPeriod = startPeriod,
                        endPeriod = endPeriod,
                        color = selectedColor,
                        courseGroupId = effectiveGroupId
                    )
                    viewModel.updateCourse(updated)
                }
            } else {
                val conflicts = CourseConflictDetector.detectConflictsForWeekRange(
                    name = name.text,
                    dayOfWeek = dayOfWeek,
                    startPeriod = startPeriod,
                    endPeriod = endPeriod,
                    startWeek = startWeek,
                    endWeek = endWeek,
                    scheduleId = activeScheduleId,
                    existingCourses = existingCourses
                )

                if (conflicts.isNotEmpty() && !pendingSave) {
                    conflictMessage = CourseConflictDetector.formatConflicts(conflicts)
                    conflictDialogVisible = true
                    pendingSave = true
                    return@launch
                }

                pendingSave = false

                val courseGroupId = "${name.text}_${teacher.text}_${classroom}_${startPeriod}"
                for (week in startWeek..endWeek) {
                    val newCourse = Course(
                        name = name.text,
                        teacher = teacher.text,
                        classroom = classroom.text,
                        dayOfWeek = dayOfWeek,
                        weekNumber = week,
                        startPeriod = startPeriod,
                        endPeriod = endPeriod,
                        color = selectedColor,
                        courseGroupId = courseGroupId,
                        courseInstanceId = "${courseGroupId}_${week}",
                        scheduleId = activeScheduleId
                    )
                    viewModel.addCourse(newCourse)
                }
                Log.d("AddEditCourse", "已添加${endWeek - startWeek + 1}个课程实例")
            }
            onNavigateBack()
        }
    }

    fun deleteCourse() {
        if (courseId != null) {
            scope.launch {
                viewModel.deleteCourseById(courseId)
                onNavigateBack()
            }
        }
    }

    val periodFootnote = run {
        val startBig = ((startPeriod - 1) / 2) + 1
        val endBig = ((endPeriod - 1) / 2) + 1
        if (startBig == endBig) "对应大节 第 $startBig 节" else "对应大节 第 $startBig - $endBig 节"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (courseId == null) "添加课程" else "编辑课程",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioInk,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = if (courseId == null) {
                                "填写信息，让课表更完整"
                            } else {
                                "调整这门课程的信息与配色"
                            },
                            fontSize = 11.5.sp,
                            color = StudioMuted,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape)
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = StudioInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CourseEditorPreviewHero(
                    name = name.text,
                    teacher = teacher.text,
                    classroom = classroom.text,
                    dayOfWeek = dayOfWeek,
                    startWeek = startWeek,
                    endWeek = endWeek,
                    startPeriod = startPeriod,
                    endPeriod = endPeriod,
                    selectedColor = selectedColor,
                    weekDayNames = weekDayNames
                )

                CourseEditorSection(index = "01", title = "基本信息") {
                    CourseEditorField(
                        value = name,
                        onValueChange = { name = it },
                        label = "课程名称",
                        placeholder = "例如：高等数学",
                        required = true
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CourseEditorField(
                            value = teacher,
                            onValueChange = { teacher = it },
                            label = "授课教师",
                            placeholder = "教师姓名",
                            modifier = Modifier.weight(1f)
                        )
                        CourseEditorField(
                            value = classroom,
                            onValueChange = { classroom = it },
                            label = "上课地点",
                            placeholder = "教学楼 101",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                CourseEditorSection(index = "02", title = "时间安排") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "上课星期",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInk
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = weekDayNames.getOrNull(dayOfWeek - 1).orEmpty(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioAccent
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    CourseEditorDaySelector(
                        selected = dayOfWeek,
                        onSelect = { dayOfWeek = it },
                        labels = weekDayShort
                    )

                    Spacer(Modifier.height(16.dp))
                    CourseEditorDivider()
                    Spacer(Modifier.height(14.dp))

                    if (courseId == null) {
                        CourseEditorRangeBlock(
                            title = "上课周次",
                            valueText = "第 $startWeek - $endWeek 周",
                            startCaption = "1 周",
                            endCaption = "20 周",
                            value = startWeek.toFloat()..endWeek.toFloat(),
                            onValueChange = { range ->
                                startWeek = range.start.toInt()
                                endWeek = range.endInclusive.toInt()
                            },
                            valueRange = 1f..20f,
                            steps = 18
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "上课周次",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = StudioInk
                            )
                            Spacer(Modifier.weight(1f))
                            CourseEditorValuePill("第 $startWeek 周")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "当前课程位于第 $startWeek 周",
                            fontSize = 10.sp,
                            color = StudioMuted
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    CourseEditorDivider()
                    Spacer(Modifier.height(14.dp))

                    CourseEditorRangeBlock(
                        title = "上课节次",
                        valueText = "第 $startPeriod - $endPeriod 节",
                        startCaption = "1 节",
                        endCaption = "10 节",
                        value = startPeriod.toFloat()..endPeriod.toFloat(),
                        onValueChange = { range ->
                            startPeriod = range.start.toInt()
                            endPeriod = range.endInclusive.toInt()
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        footnote = periodFootnote
                    )
                }

                CourseEditorSection(
                    index = "03",
                    title = "课程颜色",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedColor))
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.7f),
                                        CircleShape
                                    )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = courseEditorColorHex(selectedColor),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp,
                                color = StudioMuted
                            )
                        }
                    }
                ) {
                    ColorPalette(
                        colors = courseColors,
                        selected = selectedColor,
                        onSelect = { color ->
                            selectedColor = color
                            android.graphics.Color.colorToHSV(color.toInt(), pickerHsv)
                            pickerHue = pickerHsv[0]
                            pickerSat = pickerHsv[1]
                            pickerValue = pickerHsv[2]
                        }
                    )

                    Spacer(Modifier.height(16.dp))
                    CourseEditorDivider()
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "自定义调色",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInk
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "拖动取色",
                            fontSize = 10.sp,
                            color = StudioMuted
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HsvColorPicker(
                        hue = pickerHue,
                        saturation = pickerSat,
                        brightness = pickerValue,
                        onHueChange = { h ->
                            pickerHue = h
                            selectedColor = (Color.hsv(h, pickerSat, pickerValue)
                                .toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        onSatValChange = { s, v ->
                            pickerSat = s
                            pickerValue = v
                            selectedColor = (Color.hsv(pickerHue, s, v)
                                .toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        onFinished = {
                            selectedColor = (Color.hsv(
                                pickerHue, pickerSat, pickerValue
                            ).toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        hint = "在方块或色相条上拖动，颜色会实时应用到课程"
                    )
                }

                if (courseId != null && showControls) {
                    CourseEditorSection(index = "04", title = "课程操作") {
                        CourseEditorActionRow(
                            icon = Icons.Default.CalendarMonth,
                            title = "仅本周修改",
                            subtitle = "只调整当前周的这一节课",
                            onClick = {
                                scope.launch {
                                    val week = getCurrentWeek()
                                    onEditThisWeek?.invoke(
                                        courseId,
                                        currentCourseInstanceId,
                                        week
                                    )
                                }
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        CourseEditorActionRow(
                            icon = Icons.Default.Delete,
                            title = "删除课程",
                            subtitle = "从课表中移除这门课程",
                            danger = true,
                            onClick = { deleteDialogVisible = true }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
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
                    Box(
                        modifier = Modifier
                            .weight(0.36f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.38f),
                                RoundedCornerShape(50)
                            )
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "取消",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInkSoft
                        )
                    }

                    val canSave = name.text.isNotBlank()
                    Row(
                        modifier = Modifier
                            .weight(0.64f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (canSave) StudioAccent
                                else StudioAccent.copy(alpha = 0.35f)
                            )
                            .clickable(enabled = canSave) { saveCourse() }
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (courseId == null) "添加课程" else "保存修改",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (conflictDialogVisible) {
        StudioDialog(
            onDismiss = {
                conflictDialogVisible = false
                pendingSave = false
            },
            shape = RoundedCornerShape(26.dp),
            backgroundColor = StudioPaper.copy(alpha = 0.97f),
            overlayColor = StudioAccent.copy(alpha = 0.05f),
            borderColor = StudioInk.copy(alpha = 0.12f)
        ) { closeWith ->
            Text(
                text = "课程时间冲突",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Text(
                text = "与已有课程存在时间重叠",
                fontSize = 11.sp,
                color = StudioMuted,
                modifier = Modifier.padding(top = 3.dp)
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "以下时间与新课程有重叠，是否仍要保存？",
                fontSize = 12.sp,
                color = StudioInkSoft
            )

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioAccent.copy(alpha = 0.07f))
                    .border(
                        1.dp,
                        StudioInk.copy(alpha = 0.12f),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = conflictMessage,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = StudioInk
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
                    onClick = {
                        closeWith {
                            conflictDialogVisible = false
                            pendingSave = false
                        }
                    }
                )
                CourseEditorDialogPill(
                    text = "仍然保存",
                    filled = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        closeWith {
                            conflictDialogVisible = false
                            saveCourse()
                        }
                    }
                )
            }
        }
    }

    if (deleteDialogVisible) {
        StudioDialog(
            onDismiss = { deleteDialogVisible = false },
            shape = RoundedCornerShape(26.dp),
            backgroundColor = StudioPaper.copy(alpha = 0.97f),
            overlayColor = MaterialTheme.colorScheme.error.copy(alpha = 0.05f),
            borderColor = StudioInk.copy(alpha = 0.12f)
        ) { closeWith ->
            Text(
                text = "删除课程",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "确定要删除「${name.text.ifBlank { "该课程" }}」吗？此操作不可撤销。",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = StudioInkSoft
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CourseEditorDialogPill(
                    text = "取消",
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        closeWith { deleteDialogVisible = false }
                    }
                )
                CourseEditorDialogPill(
                    text = "删除",
                    filled = true,
                    danger = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        closeWith {
                            deleteDialogVisible = false
                            deleteCourse()
                        }
                    }
                )
            }
        }
    }
}

