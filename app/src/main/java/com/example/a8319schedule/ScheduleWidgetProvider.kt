package com.example.a8319schedule

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.CourseDatabase
import com.example.a8319schedule.data.CourseScheduleTimes
import com.example.a8319schedule.data.WeekCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WidgetSize {
    SMALL,
    MEDIUM,
    LARGE
}

private data class TodayWidgetData(
    val courses: List<Course>,
    val weekNumber: Int
)

private data class CourseRowIds(
    val root: Int,
    val accent: Int,
    val name: Int,
    val time: Int,
    val location: Int,
    val status: Int
)

open class ScheduleWidgetProvider : AppWidgetProvider() {

    companion object {
        const val TODAY_COURSES_WIDGET = 1

        private const val ACTION_MIUI_WIDGET_REFRESH = "miui.widget.action.MIUI_WIDGET_REFRESH"
        private const val THEME_PREFS = "app_theme_settings"
        private const val KEY_ACCENT = "accent"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var lastUpdateTime = 0L

        open fun getWidgetSize(): WidgetSize = WidgetSize.MEDIUM

        fun forceUpdateAllWidgets(context: Context) {
            lastUpdateTime = 0L
            performUpdateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastUpdateTime < 1000) return
            lastUpdateTime = currentTime
            performUpdateAllWidgets(context)
        }

        private fun performUpdateAllWidgets(context: Context) {
            widgetScope.launch {
                runCatching {
                    withContext(Dispatchers.Main) {
                        val manager = AppWidgetManager.getInstance(context)
                        updateWidgetsForProvider(
                            context, manager, ScheduleWidgetProvider::class.java, WidgetSize.MEDIUM
                        )
                        updateWidgetsForProvider(
                            context, manager, ScheduleWidgetProviderSmall::class.java, WidgetSize.SMALL
                        )
                        updateWidgetsForProvider(
                            context, manager, ScheduleWidgetProviderLarge::class.java, WidgetSize.LARGE
                        )
                    }
                }.onFailure {
                    Log.e("ScheduleWidget", "performUpdateAllWidgets failed", it)
                }
            }
        }

        private suspend fun updateWidgetsForProvider(
            context: Context,
            appWidgetManager: AppWidgetManager,
            providerClass: Class<*>,
            size: WidgetSize
        ) {
            runCatching {
                val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, providerClass))
                ids.forEach { updateAppWidgetForSize(context, appWidgetManager, it, size) }
            }.onFailure {
                Log.e("ScheduleWidget", "updateWidgetsForProvider failed for $providerClass", it)
            }
        }

        suspend fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            fallbackSize: WidgetSize = WidgetSize.MEDIUM
        ) = withContext(Dispatchers.IO) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            updateAppWidgetForSize(
                context, appWidgetManager, appWidgetId,
                determineWidgetSize(options, fallbackSize)
            )
        }

        private fun determineWidgetSize(options: Bundle?, fallback: WidgetSize): WidgetSize {
            val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
            if (minWidth > 0 && minHeight > 0) {
                return when {
                    minWidth <= 150 -> WidgetSize.SMALL
                    minHeight >= 200 -> WidgetSize.LARGE
                    else -> WidgetSize.MEDIUM
                }
            }
            return fallback
        }

        private suspend fun updateAppWidgetForSize(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            size: WidgetSize
        ) = withContext(Dispatchers.IO) {
            runCatching {
                val views = createBaseWidgetView(context, appWidgetId, size)
                val now = Calendar.getInstance()
                val accent = themeAccent(context)
                val dateLabel = SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date())

                views.setInt(R.id.widget_accent, "setBackgroundColor", accent)
                views.setTextViewText(
                    R.id.widget_title,
                    if (size == WidgetSize.SMALL) "今天" else "今日课程"
                )
                views.setTextViewText(R.id.day_of_week, dateLabel)
                views.setTextViewText(R.id.no_courses_text, "正在加载…")
                views.setViewVisibility(R.id.no_courses_text, View.VISIBLE)
                if (size == WidgetSize.SMALL) {
                    views.setViewVisibility(R.id.course_info_layout, View.GONE)
                } else {
                    views.setViewVisibility(R.id.courses_list, View.GONE)
                    hideAllRows(views, if (size == WidgetSize.LARGE) 5 else 3)
                }

                withContext(Dispatchers.Main) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }

                val data = getTodayData(context)
                if (size == WidgetSize.LARGE) {
                    views.setTextViewText(R.id.widget_week, "第${data.weekNumber}周")
                }

                when (size) {
                    WidgetSize.SMALL -> updateSmall(views, data.courses, now, accent)
                    WidgetSize.MEDIUM -> updateTimeline(views, data.courses, now, accent, 3)
                    WidgetSize.LARGE -> updateTimeline(views, data.courses, now, accent, 5)
                }

                withContext(Dispatchers.Main) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }.onFailure {
                Log.e("ScheduleWidget", "updateAppWidgetForSize failed", it)
                showErrorView(context, appWidgetManager, appWidgetId, size)
            }
        }

        private fun createBaseWidgetView(
            context: Context,
            appWidgetId: Int,
            size: WidgetSize
        ): RemoteViews {
            val layoutId = when (size) {
                WidgetSize.SMALL -> R.layout.widget_small
                WidgetSize.MEDIUM -> R.layout.widget_today_courses
                WidgetSize.LARGE -> R.layout.widget_large
            }
            val views = RemoteViews(context.packageName, layoutId)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("from_widget", true)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getActivity(context, appWidgetId, intent, flags)
            views.setOnClickPendingIntent(android.R.id.background, pendingIntent)
            return views
        }

        private suspend fun getTodayData(context: Context): TodayWidgetData = withContext(Dispatchers.IO) {
            runCatching {
                val database = CourseDatabase.getDatabase(context)
                val courseDao = database.courseDao()
                val scheduleInfoDao = database.scheduleInfoDao()

                val calendar = Calendar.getInstance()
                val rawDay = calendar.get(Calendar.DAY_OF_WEEK)
                val dayOfWeek = if (rawDay == Calendar.SUNDAY) 7 else rawDay - 1
                val activeSchedule = scheduleInfoDao.getActiveSchedule()
                val scheduleId = activeSchedule?.id ?: 1L
                val weekNumber = runCatching {
                    WeekCalculator.calculateCurrentWeekForSchedule(activeSchedule)
                }.getOrDefault(1)

                val todayCourses = courseDao
                    .getCoursesByScheduleIdAndDay(scheduleId, dayOfWeek)
                    .first()
                    .filter { it.weekNumber == weekNumber }
                    .sortedBy { CourseScheduleTimes.getStartMinuteOfDay(it.startPeriod) }

                TodayWidgetData(todayCourses, weekNumber)
            }.getOrElse {
                Log.e("ScheduleWidget", "getTodayData failed", it)
                TodayWidgetData(emptyList(), 1)
            }
        }

        private fun updateSmall(
            views: RemoteViews,
            courses: List<Course>,
            now: Calendar,
            accent: Int
        ) {
            if (courses.isEmpty()) {
                views.setTextViewText(R.id.no_courses_text, "今天没有课")
                views.setViewVisibility(R.id.no_courses_text, View.VISIBLE)
                views.setViewVisibility(R.id.course_info_layout, View.GONE)
                return
            }

            val hour = now.get(Calendar.HOUR_OF_DAY)
            val minute = now.get(Calendar.MINUTE)
            val current = courses.firstOrNull {
                CourseScheduleTimes.isCourseStarted(it.startPeriod, hour, minute) &&
                    !CourseScheduleTimes.isCourseEnded(it.endPeriod, hour, minute)
            }
            val next = courses.firstOrNull {
                !CourseScheduleTimes.isCourseStarted(it.startPeriod, hour, minute)
            }

            val focus = current ?: next
            if (focus == null) {
                views.setTextViewText(R.id.no_courses_text, "今天的课已结束")
                views.setViewVisibility(R.id.no_courses_text, View.VISIBLE)
                views.setViewVisibility(R.id.course_info_layout, View.GONE)
                return
            }

            views.setViewVisibility(R.id.no_courses_text, View.GONE)
            views.setViewVisibility(R.id.course_info_layout, View.VISIBLE)
            views.setInt(
                R.id.widget_accent, "setBackgroundColor",
                focus.color.toInt().takeIf { it != 0 } ?: accent
            )
            views.setTextViewText(R.id.course_name_small, focus.name)
            val time = CourseScheduleTimes.getCourseTimeString(focus.startPeriod, focus.endPeriod)
            views.setTextViewText(
                R.id.course_status_small,
                if (current != null) "正在上课 · $time" else "下一节 · $time"
            )
            views.setTextViewText(
                R.id.course_location_small,
                locationText(focus).ifBlank { "地点待定" }
            )
        }

        private fun updateTimeline(
            views: RemoteViews,
            courses: List<Course>,
            now: Calendar,
            accent: Int,
            maxRows: Int
        ) {
            if (courses.isEmpty()) {
                hideAllRows(views, maxRows)
                views.setTextViewText(R.id.no_courses_text, "今天没有课")
                views.setViewVisibility(R.id.no_courses_text, View.VISIBLE)
                views.setViewVisibility(R.id.courses_list, View.GONE)
                return
            }

            views.setViewVisibility(R.id.no_courses_text, View.GONE)
            views.setViewVisibility(R.id.courses_list, View.VISIBLE)

            val hour = now.get(Calendar.HOUR_OF_DAY)
            val minute = now.get(Calendar.MINUTE)
            val current = courses.firstOrNull {
                CourseScheduleTimes.isCourseStarted(it.startPeriod, hour, minute) &&
                    !CourseScheduleTimes.isCourseEnded(it.endPeriod, hour, minute)
            }
            val next = courses.firstOrNull {
                !CourseScheduleTimes.isCourseStarted(it.startPeriod, hour, minute)
            }
            val secondary = 0xFF776B62.toInt()

            courses.take(maxRows).forEachIndexed { index, course ->
                val ids = rowIds(index + 1) ?: return@forEachIndexed
                val started = CourseScheduleTimes.isCourseStarted(course.startPeriod, hour, minute)
                val ended = CourseScheduleTimes.isCourseEnded(course.endPeriod, hour, minute)
                val isCurrent = course.id == current?.id
                val isNext = course.id == next?.id

                views.setViewVisibility(ids.root, View.VISIBLE)
                views.setInt(
                    ids.accent, "setBackgroundColor",
                    course.color.toInt().takeIf { it != 0 } ?: accent
                )
                views.setTextViewText(ids.name, course.name)
                views.setTextViewText(
                    ids.time,
                    CourseScheduleTimes.getCourseTimeString(course.startPeriod, course.endPeriod)
                )
                views.setTextViewText(ids.location, locationText(course).ifBlank { "地点待定" })
                views.setTextViewText(
                    ids.status,
                    when {
                        ended -> "已结束"
                        isCurrent -> "进行中"
                        isNext -> "下一节"
                        started -> "进行中"
                        else -> "未开始"
                    }
                )
                views.setTextColor(
                    ids.status,
                    if (isCurrent || isNext) accent else secondary
                )
            }

            for (index in courses.size until maxRows) {
                rowIds(index + 1)?.let { views.setViewVisibility(it.root, View.GONE) }
            }
        }

        private fun locationText(course: Course): String {
            return buildString {
                append(course.classroom.ifBlank { "地点待定" })
                if (course.teacher.isNotBlank()) {
                    append(" · ")
                    append(course.teacher)
                }
            }
        }

        private fun hideAllRows(views: RemoteViews, count: Int) {
            for (index in 1..count) {
                rowIds(index)?.let { views.setViewVisibility(it.root, View.GONE) }
            }
        }

        private fun rowIds(index: Int): CourseRowIds? {
            return when (index) {
                1 -> CourseRowIds(
                    R.id.course_1, R.id.course_accent_1, R.id.course_name_1,
                    R.id.course_time_range_1, R.id.course_location_1, R.id.course_period_1
                )
                2 -> CourseRowIds(
                    R.id.course_2, R.id.course_accent_2, R.id.course_name_2,
                    R.id.course_time_range_2, R.id.course_location_2, R.id.course_period_2
                )
                3 -> CourseRowIds(
                    R.id.course_3, R.id.course_accent_3, R.id.course_name_3,
                    R.id.course_time_range_3, R.id.course_location_3, R.id.course_period_3
                )
                4 -> CourseRowIds(
                    R.id.course_4, R.id.course_accent_4, R.id.course_name_4,
                    R.id.course_time_range_4, R.id.course_location_4, R.id.course_period_4
                )
                5 -> CourseRowIds(
                    R.id.course_5, R.id.course_accent_5, R.id.course_name_5,
                    R.id.course_time_range_5, R.id.course_location_5, R.id.course_period_5
                )
                else -> null
            }
        }

        private fun themeAccent(context: Context): Int {
            return context
                .getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS)
                .getInt(KEY_ACCENT, 0xFFE54728.toInt())
        }

        private suspend fun showErrorView(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            size: WidgetSize
        ) {
            runCatching {
                val views = createBaseWidgetView(context, appWidgetId, size)
                views.setTextViewText(R.id.widget_title, "今日课程")
                views.setTextViewText(R.id.no_courses_text, "课程加载失败\n打开应用刷新课表")
                views.setViewVisibility(R.id.no_courses_text, View.VISIBLE)
                if (size == WidgetSize.SMALL) {
                    views.setViewVisibility(R.id.course_info_layout, View.GONE)
                } else {
                    views.setViewVisibility(R.id.courses_list, View.GONE)
                }
                withContext(Dispatchers.Main) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }.onFailure {
                Log.e("ScheduleWidget", "showErrorView failed", it)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val fallbackSize = when (this) {
            is ScheduleWidgetProviderSmall -> WidgetSize.SMALL
            is ScheduleWidgetProviderLarge -> WidgetSize.LARGE
            else -> WidgetSize.MEDIUM
        }
        appWidgetIds.forEach { appWidgetId ->
            widgetScope.launch {
                runCatching {
                    updateAppWidget(context, appWidgetManager, appWidgetId, fallbackSize)
                }.onFailure {
                    Log.e("ScheduleWidget", "onUpdate failed for widget $appWidgetId", it)
                }
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        runCatching {
            SimpleWidgetUpdater.startPeriodicUpdate(context.applicationContext)
        }.onFailure {
            Log.e("ScheduleWidget", "Failed to start periodic update", it)
        }
        updateAllWidgets(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        runCatching {
            SimpleWidgetUpdater.stopPeriodicUpdate(context.applicationContext)
        }.onFailure {
            Log.e("ScheduleWidget", "Failed to stop periodic update", it)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        if (newOptions?.containsKey("miuiIdChanged") == true) {
            lastUpdateTime = 0L
        }
        onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        super.onRestored(context, oldWidgetIds, newWidgetIds)
        lastUpdateTime = 0L
        updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_MIUI_WIDGET_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            onUpdate(
                context,
                manager,
                manager.getAppWidgetIds(ComponentName(context, this::class.java))
            )
        }
    }
}

class ScheduleWidgetProviderSmall : ScheduleWidgetProvider()

class ScheduleWidgetProviderLarge : ScheduleWidgetProvider()
