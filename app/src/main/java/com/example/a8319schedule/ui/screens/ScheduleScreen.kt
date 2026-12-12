package com.example.a8319schedule.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.DailyQuote
import com.example.a8319schedule.data.PeriodTime
import com.example.a8319schedule.data.ScheduleSettingsManager
import com.example.a8319schedule.data.WeekCalculator
import com.example.a8319schedule.ui.components.CourseCard
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.viewmodel.CourseViewModel
import com.example.a8319schedule.viewmodel.ScheduleViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

fun calculateWeekDates(weekNumber: Int, semesterStartDate: Long? = null): List<String> {
    val dateFormat = SimpleDateFormat("M/d", Locale.getDefault())
    val weekDates = mutableListOf<String>()

    val semesterStart = Calendar.getInstance().apply {
        if (semesterStartDate != null) {
            timeInMillis = semesterStartDate
            while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                add(Calendar.DAY_OF_MONTH, -1)
            }
        } else {
            val currentCalendar = Calendar.getInstance()
            val currentYear = currentCalendar.get(Calendar.YEAR)
            val currentMonth = currentCalendar.get(Calendar.MONTH)

            val semesterYear = if (currentMonth < Calendar.SEPTEMBER) currentYear - 1 else currentYear

            set(Calendar.YEAR, semesterYear)
            set(Calendar.MONTH, Calendar.SEPTEMBER)
            set(Calendar.DAY_OF_MONTH, 1)

            while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                add(Calendar.DAY_OF_MONTH, -1)
            }
        }
    }

    val weekStart = Calendar.getInstance().apply {
        timeInMillis = semesterStart.timeInMillis
        add(Calendar.DAY_OF_MONTH, (weekNumber - 1) * 7)
    }

    for (i in 0..6) {
        val day = Calendar.getInstance().apply {
            timeInMillis = weekStart.timeInMillis
            add(Calendar.DAY_OF_MONTH, i)
        }
        weekDates.add(dateFormat.format(day.time))
    }

    return weekDates
}

fun getChineseNumber(num: Int): String {
    return when (num) {
        1 -> "一"
        2 -> "二"
        3 -> "三"
        4 -> "四"
        5 -> "五"
        6 -> "六"
        7 -> "七"
        8 -> "八"
        9 -> "九"
        10 -> "十"
        11 -> "十一"
        12 -> "十二"
        else -> num.toString()
    }
}

@Composable
fun ScheduleScreen(
    key: String = "schedule_screen",
    viewModel: CourseViewModel,
    scheduleViewModel: ScheduleViewModel,
    isColdStart: Boolean = true,
    onColdStartHandled: () -> Unit = {},
    onAddCourse: () -> Unit,
    onEditCourse: (Long, Int) -> Unit,
    onFullEditCourse: (Long) -> Unit = {}
) {
    val courses by viewModel.allCourses.collectAsState(initial = emptyList())
    val currentWeek by viewModel.currentWeek.collectAsState()
    val activeSchedule by scheduleViewModel.activeSchedule.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(100)
        viewModel.generateMissingCourseGroupIds()
    }

    val weekDays = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val periods = 5
    val periodTimes = ScheduleSettingsManager.DEFAULT_TIMES

    val calendar = remember { Calendar.getInstance() }
    val month = calendar.get(Calendar.MONTH) + 1
    val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    val todayIndex = when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }
    val todayLabel = weekDays[todayIndex]

    val realWeek = remember(activeSchedule) {
        WeekCalculator.calculateCurrentWeekForSchedule(activeSchedule)
    }

    var showWeekPicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val dailyQuote = remember { DailyQuote.getDailyQuote(context) }
    var showQuote by remember { mutableStateOf(true) }
    var quoteExpanded by remember { mutableStateOf(false) }

    // 诗句常驻，只有用户点关闭按钮才收起
    LaunchedEffect(Unit) {
        delay(320)
        quoteExpanded = true
    }

    val pagerState = rememberPagerState(
        initialPage = (currentWeek - 1).coerceIn(0, 19),
        pageCount = { 20 }
    )

    var hasInitialSet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (isColdStart) onColdStartHandled()
        hasInitialSet = true
    }

    LaunchedEffect(currentWeek) {
        if (currentWeek > 0 && hasInitialSet &&
            pagerState.currentPage != (currentWeek - 1).coerceIn(0, 19)
        ) {
            val targetPage = (currentWeek - 1).coerceIn(0, 19)
            scope.launch {
                if (!pagerState.isScrollInProgress) {
                    pagerState.scrollToPage(targetPage)
                }
            }
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (activeSchedule != null && !pagerState.isScrollInProgress && hasInitialSet) {
            delay(50)
            val newWeek = pagerState.currentPage + 1
            if (currentWeek != newWeek) viewModel.setCurrentWeek(newWeek)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        ) {
            ScheduleHeader(
                month = month,
                day = dayOfMonth,
                dayLabel = todayLabel,
                currentWeek = currentWeek,
                onWeekClick = { showWeekPicker = true },
                onAddCourse = onAddCourse
            )

            if (showQuote) {
                AnimatedVisibility(
                    visible = quoteExpanded,
                    enter = expandVertically(
                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top
                    ) + fadeIn(tween(220)),
                    exit = shrinkVertically(
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(tween(160))
                ) {
                    QuoteBanner(
                        quote = dailyQuote,
                        onClose = {
                            quoteExpanded = false
                            scope.launch {
                                delay(240)
                                showQuote = false
                            }
                        }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                beyondViewportPageCount = 1
            ) { page ->
                val weekNumber = page + 1
                val semesterStartDate = activeSchedule?.startDate?.takeIf { it > 0 }
                val weekDates = remember(weekNumber, semesterStartDate) {
                    calculateWeekDates(weekNumber, semesterStartDate)
                }
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = abs(pageOffset).coerceIn(0f, 1f)
                            alpha = 1f - p * 0.28f
                            scaleX = 1f - p * 0.02f
                            scaleY = 1f - p * 0.02f
                        }
                ) {
                    WeekStrip(
                        weekNumber = weekNumber,
                        realWeek = realWeek,
                        todayIndex = todayIndex,
                        weekDays = weekDays,
                        weekDates = weekDates
                    )

                    CourseGrid(
                        courses = courses,
                        weekNumber = weekNumber,
                        periodTimes = periodTimes,
                        weekDaysCount = weekDays.size,
                        periodsCount = periods,
                        onCourseClick = { courseId -> onEditCourse(courseId, weekNumber) },
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "左右滑动切换周次",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = StudioMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    )
                }
            }
        }
    }

    if (showWeekPicker) {
        WeekPickerDialog(
            currentWeek = currentWeek,
            realWeek = realWeek,
            onWeekSelected = { week ->
                viewModel.setCurrentWeek(week)
                scope.launch { pagerState.scrollToPage(week - 1) }
                showWeekPicker = false
            },
            onDismiss = { showWeekPicker = false }
        )
    }
}

@Composable
private fun ScheduleHeader(
    month: Int,
    day: Int,
    dayLabel: String,
    currentWeek: Int,
    onWeekClick: () -> Unit,
    onAddCourse: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${month}月${day}日 · ${dayLabel}",
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, StudioLineStrong, RoundedCornerShape(50))
                    .clickable { onWeekClick() }
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "第 $currentWeek 周",
                    fontSize = 11.sp,
                    letterSpacing = 0.4.sp,
                    color = StudioInkSoft
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = "选择周次",
                    tint = StudioMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, StudioLineStrong, RoundedCornerShape(50))
                .clickable { onAddCourse() }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "添加课程",
                tint = StudioInkSoft,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "添加",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = StudioInkSoft
            )
        }
    }
}

@Composable
private fun QuoteBanner(quote: String, onClose: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(StudioAccent)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = quote,
                style = MaterialTheme.typography.bodySmall,
                color = StudioInkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "关闭",
                tint = StudioMuted,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onClose() }
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun WeekStrip(
    weekNumber: Int,
    realWeek: Int,
    todayIndex: Int,
    weekDays: List<String>,
    weekDates: List<String>
) {
    val accent = StudioAccent
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
        ) {
            // 与课程网格左侧时间列同宽，保证周几表头和下方格子对齐
            Spacer(Modifier.width(36.dp))
            weekDays.forEachIndexed { index, day ->
                val isToday = weekNumber == realWeek && index == todayIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(0.dp))
                        .background(
                            if (isToday) accent.copy(alpha = 0.10f) else Color.Transparent
                        )
                        .then(
                            if (isToday) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = accent.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(0.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isToday) accent else StudioMuted
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = weekDates.getOrNull(index).orEmpty(),
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isToday) accent else StudioInkSoft
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = StudioLine)
    }
}

@Composable
fun CourseGrid(
    courses: List<Course>,
    weekNumber: Int,
    periodTimes: List<PeriodTime>,
    weekDaysCount: Int,
    periodsCount: Int,
    onCourseClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxSize()) {
        TimeColumn(periodTimes = periodTimes, periodsCount = periodsCount)

        repeat(weekDaysCount) { dayIndex ->
            DayColumn(
                dayIndex = dayIndex,
                courses = courses,
                weekNumber = weekNumber,
                onCourseClick = onCourseClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TimeColumn(
    periodTimes: List<PeriodTime>,
    periodsCount: Int
) {
    val lineColor = StudioLine
    Column(
        modifier = Modifier
            .width(36.dp)
            .fillMaxHeight()
            .drawBehind {
                val step = size.height / periodsCount
                for (i in 0..periodsCount) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, i * step),
                        end = Offset(size.width, i * step),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // 时间列与周一之间的分隔线
                drawLine(
                    color = lineColor,
                    start = Offset(size.width - 0.5f, 0f),
                    end = Offset(size.width - 0.5f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        for (bigPeriod in 0 until periodsCount) {
            val periodTime = periodTimes.getOrNull(bigPeriod)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${bigPeriod + 1}",
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioInk
                    )
                    if (periodTime != null) {
                        Text(
                            text = periodTime.startTime,
                            fontSize = 8.sp,
                            lineHeight = 10.sp,
                            color = StudioMuted
                        )
                        Text(
                            text = periodTime.endTime,
                            fontSize = 8.sp,
                            lineHeight = 10.sp,
                            color = StudioMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayColumn(
    dayIndex: Int,
    courses: List<Course>,
    weekNumber: Int,
    onCourseClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val dayCourses = remember(dayIndex, weekNumber, courses) {
        courses.filter { course ->
            course.dayOfWeek == dayIndex + 1 && weekNumber == course.weekNumber
        }.sortedBy { it.startPeriod }
    }

    val lineColor = StudioLine
    Box(
        modifier = modifier
            .fillMaxHeight()
            .drawBehind {
                val step = size.height / 5f
                for (i in 0..5) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, i * step),
                        end = Offset(size.width, i * step),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                drawLine(
                    color = lineColor,
                    start = Offset(size.width - 0.5f, 0f),
                    end = Offset(size.width - 0.5f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        dayCourses.forEachIndexed { index, course ->
            CourseLayoutItem(
                course = course,
                periodsCount = 5,
                appearDelayMs = index * 35,
                onClick = { onCourseClick(course.id) }
            )
        }
    }
}

@Composable
fun CourseLayoutItem(
    course: Course,
    periodsCount: Int,
    appearDelayMs: Int = 0,
    onClick: () -> Unit
) {
    val startBigPeriod = ((course.startPeriod - 1) / 2)
    val endBigPeriod = ((course.endPeriod - 1) / 2)

    val startOffset = if (course.startPeriod % 2 == 1) 0f else 0.5f
    val endOffset = if (course.endPeriod % 2 == 0) 0f else 0.5f

    var appeared by remember(course.id) { mutableStateOf(false) }
    LaunchedEffect(course.id) {
        delay(appearDelayMs.toLong())
        appeared = true
    }
    val appear by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "courseAppear"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (startBigPeriod > 0) {
            Box(modifier = Modifier.weight(startBigPeriod.toFloat()))
        }

        if (startOffset > 0) {
            Box(modifier = Modifier.weight(startOffset))
        }

        Box(
            modifier = Modifier
                .weight(endBigPeriod - startBigPeriod + 1 - startOffset - endOffset)
                .graphicsLayer {
                    alpha = appear
                    translationY = (1f - appear) * 10.dp.toPx()
                }
        ) {
            CourseCard(
                course = course,
                onClick = { onClick() }
            )
        }

        if (endOffset > 0) {
            Box(modifier = Modifier.weight(endOffset))
        }

        if (endBigPeriod < periodsCount - 1) {
            Box(modifier = Modifier.weight((periodsCount - 1 - endBigPeriod).toFloat()))
        }
    }
}

@Composable
fun WeekPickerDialog(
    currentWeek: Int,
    realWeek: Int,
    onWeekSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(0.dp),
        backgroundColor = StudioCard.copy(alpha = 0.90f),
        overlayColor = StudioAccent.copy(alpha = 0.10f),
        borderColor = StudioAccent.copy(alpha = 0.55f)
    ) { closeWith ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "选择周次",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioInk
                )
                Text(
                    text = "当前第 $currentWeek 周",
                    fontSize = 11.sp,
                    color = StudioMuted,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Row(
                modifier = Modifier
                    .border(1.dp, StudioAccent, RoundedCornerShape(0.dp))
                    .clickable { closeWith { onWeekSelected(realWeek) } }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "本周",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = StudioAccent
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        val rows = 4
        val cols = 5
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (col in 0 until cols) {
                    val week = row * cols + col + 1
                    val isCurrent = week == currentWeek
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.45f)
                            .clip(RoundedCornerShape(0.dp))
                            .background(
                                if (isCurrent) StudioAccent else Color.Transparent
                            )
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) StudioAccent else StudioLine,
                                shape = RoundedCornerShape(0.dp)
                            )
                            .clickable { closeWith { onWeekSelected(week) } },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$week",
                            fontSize = 14.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isCurrent) StudioCard else StudioInk
                        )
                    }
                }
            }
            if (row < rows - 1) Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "点击周次直接切换，左右滑动课表也可以翻周",
            fontSize = 10.sp,
            color = StudioMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}
