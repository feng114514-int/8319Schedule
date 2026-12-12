package com.example.a8319schedule.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.CourseColors
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.ColorPalette
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.viewmodel.CourseViewModel
import kotlinx.coroutines.launch

@Composable
fun EditThisWeekCourseScreen(
    viewModel: CourseViewModel,
    courseId: Long,
    courseInstanceId: String,
    weekNumber: Int,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var course by remember { mutableStateOf<Course?>(null) }

    var selectedDayOfWeek by remember { mutableStateOf(1) }
    var startPeriod by remember { mutableStateOf(1f) }
    var endPeriod by remember { mutableStateOf(2f) }
    var courseName by remember { mutableStateOf(TextFieldValue("")) }
    var teacher by remember { mutableStateOf(TextFieldValue("")) }
    var classroom by remember { mutableStateOf(TextFieldValue("")) }

    var isEditingThisWeekOnly by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf(0xFF4CAF50L) }
    val pickerHsv = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(selectedColor.toInt(), it) }
    }
    var pickerHue by remember { mutableFloatStateOf(pickerHsv[0]) }
    var pickerSat by remember { mutableFloatStateOf(pickerHsv[1]) }
    var pickerValue by remember { mutableFloatStateOf(pickerHsv[2]) }

    var deleteDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(courseInstanceId) {
        val currentCourse = viewModel.getCourseByInstanceId(courseInstanceId)
        course = currentCourse ?: if (courseId > 0) viewModel.getCourseById(courseId) else null

        course?.let {
            selectedDayOfWeek = it.dayOfWeek
            startPeriod = it.startPeriod.toFloat()
            endPeriod = it.endPeriod.toFloat()
            courseName = TextFieldValue(it.name)
            teacher = TextFieldValue(it.teacher)
            classroom = TextFieldValue(it.classroom)
            isEditingThisWeekOnly = true
            selectedColor = it.color
            android.graphics.Color.colorToHSV(it.color.toInt(), pickerHsv)
            pickerHue = pickerHsv[0]
            pickerSat = pickerHsv[1]
            pickerValue = pickerHsv[2]
        }
    }

    val weekDayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val weekDayShort = listOf("一", "二", "三", "四", "五", "六", "日")
    val currentDayName = weekDayNames.getOrNull(selectedDayOfWeek - 1).orEmpty()

    val periodFootnote = run {
        val startBig = ((startPeriod.toInt() - 1) / 2) + 1
        val endBig = ((endPeriod.toInt() - 1) / 2) + 1
        if (startBig == endBig) "对应大节 第 $startBig 节" else "对应大节 第 $startBig - $endBig 节"
    }

    fun saveCourse() {
        scope.launch {
            course?.let { original ->
                if (isEditingThisWeekOnly) {
                    updateSingleWeekCourse(
                        viewModel, original, courseName.text, selectedDayOfWeek,
                        startPeriod, endPeriod, classroom.text, teacher.text,
                        weekNumber, selectedColor
                    )
                } else {
                    updateAllWeeksCourses(
                        viewModel, original, courseName.text,
                        startPeriod, endPeriod, classroom.text, teacher.text,
                        selectedColor
                    )
                }
            }
            onNavigateBack()
        }
    }

    fun deleteCourse() {
        scope.launch {
            course?.let { original ->
                if (isEditingThisWeekOnly) {
                    viewModel.deleteCourse(original)
                } else {
                    deleteAllWeeksCourses(viewModel, original)
                }
                onNavigateBack()
            }
        }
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
                            text = "编辑课程",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioInk,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = if (isEditingThisWeekOnly) {
                                "第 $weekNumber 周 · $currentDayName · 仅影响本周"
                            } else {
                                "所有周次 · 将同步修改这门课"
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 62.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CourseEditorPreviewHero(
                        name = courseName.text,
                        teacher = teacher.text,
                        classroom = classroom.text,
                        dayOfWeek = selectedDayOfWeek,
                        startWeek = if (isEditingThisWeekOnly) weekNumber else 1,
                        endWeek = if (isEditingThisWeekOnly) weekNumber else 20,
                        startPeriod = startPeriod.toInt(),
                        endPeriod = endPeriod.toInt(),
                        selectedColor = selectedColor,
                        weekDayNames = weekDayNames
                    )

                    CourseEditorSection(index = "01", title = "基本信息") {
                        CourseEditorField(
                            value = courseName,
                            onValueChange = { courseName = it },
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
                            if (isEditingThisWeekOnly) {
                                Text(
                                    text = currentDayName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StudioAccent
                                )
                            } else {
                                CourseEditorValuePill(currentDayName)
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        if (isEditingThisWeekOnly) {
                            CourseEditorDaySelector(
                                selected = selectedDayOfWeek,
                                onSelect = { selectedDayOfWeek = it },
                                labels = weekDayShort
                            )
                        } else {
                            Text(
                                text = "所有周次模式下每节课保持各自的星期不变",
                                fontSize = 10.sp,
                                color = StudioMuted
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        CourseEditorDivider()
                        Spacer(Modifier.height(14.dp))

                        CourseEditorRangeBlock(
                            title = "上课节次",
                            valueText = "第 ${startPeriod.toInt()} - ${endPeriod.toInt()} 节",
                            startCaption = "1 节",
                            endCaption = "10 节",
                            value = startPeriod..endPeriod,
                            onValueChange = { range ->
                                startPeriod = range.start
                                endPeriod = range.endInclusive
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
                            colors = CourseColors.PALETTE,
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
                            onSatValChange = { sat, value ->
                                pickerSat = sat
                                pickerValue = value
                                selectedColor = (Color.hsv(pickerHue, sat, value)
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

                    CourseEditorSection(index = "04", title = "课程操作") {
                        CourseEditorActionRow(
                            icon = Icons.Default.Delete,
                            title = if (isEditingThisWeekOnly) {
                                "删除本周的这门课"
                            } else {
                                "删除所有周次的这门课"
                            },
                            subtitle = if (isEditingThisWeekOnly) {
                                "只移除第 $weekNumber 周的这节课"
                            } else {
                                "移除这门课在所有周次的安排"
                            },
                            danger = true,
                            onClick = { deleteDialogVisible = true }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp)
                ) {
                    EditScopeSelector(
                        thisWeekOnly = isEditingThisWeekOnly,
                        onSelect = { isEditingThisWeekOnly = it }
                    )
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

                    val canSave = courseName.text.isNotBlank() && course != null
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
                            text = "保存修改",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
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
                text = if (isEditingThisWeekOnly) {
                    "确定要删除「${courseName.text.ifBlank { "该课程" }}」在第 $weekNumber 周的安排吗？此操作不可撤销。"
                } else {
                    "确定要删除「${courseName.text.ifBlank { "该课程" }}」在所有周次的安排吗？此操作不可撤销。"
                },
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

@Composable
private fun EditScopeSelector(
    thisWeekOnly: Boolean,
    onSelect: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.26f),
                RoundedCornerShape(50)
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        EditScopeOption(
            text = "仅本周",
            selected = thisWeekOnly,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(true) }
        )
        EditScopeOption(
            text = "所有周次",
            selected = !thisWeekOnly,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(false) }
        )
    }
}

@Composable
private fun EditScopeOption(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (selected) StudioAccent else Color.Transparent,
        animationSpec = tween(200),
        label = "editScopeBackground"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) Color.White else StudioInkSoft,
        animationSpec = tween(200),
        label = "editScopeForeground"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = foreground
        )
    }
}

private suspend fun updateSingleWeekCourse(
    viewModel: CourseViewModel,
    original: Course,
    name: String,
    dayOfWeek: Int,
    startPeriod: Float,
    endPeriod: Float,
    classroom: String,
    teacher: String,
    weekNumber: Int,
    color: Long
) {
    val effectiveInstanceId = if (original.courseInstanceId.isNotEmpty()) {
        original.courseInstanceId
    } else {
        java.util.UUID.randomUUID().toString()
    }

    val effectiveGroupId = if (original.courseGroupId.isNotEmpty()) {
        original.courseGroupId
    } else {
        "${original.name}_${original.teacher}_${original.classroom}_${original.startPeriod}"
    }

    val updatedCourse = original.copy(
        name = name,
        dayOfWeek = dayOfWeek,
        startPeriod = startPeriod.toInt(),
        endPeriod = endPeriod.toInt(),
        weekNumber = weekNumber,
        classroom = classroom,
        teacher = teacher,
        color = color,
        courseGroupId = effectiveGroupId,
        courseInstanceId = effectiveInstanceId
    )

    viewModel.updateCourse(updatedCourse)
}

private suspend fun updateAllWeeksCourses(
    viewModel: CourseViewModel,
    original: Course,
    name: String,
    startPeriod: Float,
    endPeriod: Float,
    classroom: String,
    teacher: String,
    color: Long
) {
    val effectiveGroupId = if (original.courseGroupId.isNotEmpty()) {
        original.courseGroupId
    } else {
        val newGroupId = "${original.name}_${original.teacher}_${original.classroom}_${original.startPeriod}"
        val updatedOriginal = original.copy(courseGroupId = newGroupId)
        viewModel.updateCourse(updatedOriginal)
        newGroupId
    }

    var groupCourses = viewModel.getCoursesByGroupId(effectiveGroupId)

    if (groupCourses.isEmpty()) {
        groupCourses = viewModel.getSimilarCourses(original)

        if (groupCourses.isNotEmpty()) {
            val updatedSimilarCourses = groupCourses.map { course ->
                course.copy(courseGroupId = effectiveGroupId)
            }
            viewModel.updateCourses(updatedSimilarCourses)
        }
    }

    groupCourses = viewModel.getCoursesByGroupId(effectiveGroupId)

    if (groupCourses.isNotEmpty()) {
        val updatedCourses = groupCourses.map { similar ->
            similar.copy(
                name = name,
                dayOfWeek = similar.dayOfWeek,
                startPeriod = startPeriod.toInt(),
                endPeriod = endPeriod.toInt(),
                classroom = classroom,
                teacher = teacher,
                weekNumber = similar.weekNumber,
                color = color
            )
        }
        viewModel.updateCourses(updatedCourses)

        kotlinx.coroutines.delay(300)
    }
}

private suspend fun deleteAllWeeksCourses(viewModel: CourseViewModel, original: Course) {
    val effectiveGroupId = if (original.courseGroupId.isNotEmpty()) {
        original.courseGroupId
    } else {
        "${original.name}_${original.teacher}_${original.classroom}_${original.startPeriod}"
    }

    val groupCourses = viewModel.getCoursesByGroupId(effectiveGroupId)
    viewModel.deleteCourses(groupCourses)
}
