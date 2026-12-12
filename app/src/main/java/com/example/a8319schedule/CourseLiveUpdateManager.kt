package com.example.a8319schedule

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.data.CourseDatabase
import com.example.a8319schedule.data.CourseScheduleTimes
import com.example.a8319schedule.data.Exam
import com.example.a8319schedule.data.NotificationSettingsManager
import com.example.a8319schedule.data.WeekCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 上课实时通知（Android 16+ Live Updates）。
 *
 * 课程进行中时发布一条 ongoing 通知：通知栏置顶、锁屏展示、状态栏胶囊显示剩余时间。
 * 促销（promotion）由系统决定，HyperOS 等 OEM 在系统层适配，无需厂商专用代码。
 *
 * 内容为纯文字：课程名+倒计时 / 节次·地点·老师 / 时间段·上课中 / 第n周·距考试还有x天。
 */
object CourseLiveUpdateManager {

    private const val TAG = "CourseLiveUpdate"

    const val CHANNEL_ID = "course_live_channel"
    const val NOTIFICATION_ID = 600001

    private const val PREFS = "course_live_prefs"
    private const val KEY_DISMISSED = "dismissed_key"

    // 旧版本（带进度条）遗留的每分钟刷新闹钟，保留用于升级清理
    private const val REQ_TICK = 70001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "上课实时通知",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "上课期间在通知栏、锁屏与状态栏显示课程信息和倒计时"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    /** 根据当前课表刷新：有正在上的课就发布/更新，否则撤下 */
    fun refresh(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { refreshNow(context.applicationContext) }
                .onFailure { Log.w(TAG, "刷新实时通知失败：${it.message}") }
        }
    }

    private suspend fun refreshNow(context: Context) {
        val settings = NotificationSettingsManager(context).settings.first()
        if (!settings.courseLiveUpdateEnabled) {
            cancel(context)
            return
        }

        val db = CourseDatabase.getDatabase(context)
        val active = db.scheduleInfoDao().getActiveSchedule()
        val scheduleId = active?.id ?: 1L

        val now = Calendar.getInstance()
        val javaDay = now.get(Calendar.DAY_OF_WEEK)
        val ourDay = if (javaDay == Calendar.SUNDAY) 7 else javaDay - 1
        val week = WeekCalculator.calculateWeekForDateForSchedule(now.timeInMillis, active)

        val courses = db.courseDao().getCoursesByScheduleIdAndDay(scheduleId, ourDay).first()
            .filter { it.weekNumber == week }

        val nowMs = System.currentTimeMillis()
        val ongoing = courses.firstOrNull { c ->
            val (start, end) = courseWindow(c) ?: return@firstOrNull false
            nowMs in start until end
        }

        if (ongoing == null) {
            cancel(context)
            return
        }
        val (startMs, endMs) = courseWindow(ongoing) ?: return

        val exams = runCatching {
            db.examDao().getExamsListByScheduleId(scheduleId)
        }.getOrDefault(emptyList())

        post(
            context = context,
            course = ongoing,
            startMs = startMs,
            endMs = endMs,
            week = week,
            examText = examStatus(exams, ongoing.name)
        )
    }

    fun onDismissed(context: Context, key: String) {
        if (key.isNotBlank()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_DISMISSED, key).apply()
        }
        cancel(context)
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(NOTIFICATION_ID)
        cancelTicker(context)
    }

    /** 清理旧版本遗留的刷新闹钟 */
    fun cancelTicker(context: Context) {
        val alarmManager = context.getSystemService(android.app.AlarmManager::class.java) ?: return
        val intent = Intent(context, CourseAlarmReceiver::class.java).apply {
            action = CourseAlarmScheduler.ACTION_LIVE_TICK
        }
        val pending = PendingIntent.getBroadcast(
            context, REQ_TICK, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pending?.let { alarmManager.cancel(it) }
    }

    private fun post(
        context: Context,
        course: Course,
        startMs: Long,
        endMs: Long,
        week: Int,
        examText: String
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val key = courseKey(course)
        // 用户手动划掉的课程不再重复打扰，直到下一门课开始
        val dismissed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DISMISSED, null)
        if (dismissed == key) return

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = Intent(context, CourseAlarmReceiver::class.java).apply {
            action = CourseAlarmScheduler.ACTION_LIVE_DISMISSED
            putExtra(CourseAlarmScheduler.EXTRA_LIVE_KEY, key)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context, 1, dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val worksIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_WORKS, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val worksPending = PendingIntent.getActivity(
            context, 2, worksIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val worksAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(
                context, R.drawable.ic_notification_jxust
            ),
            "作业",
            worksPending
        ).build()

        // 第二行：节次 · 地点 · 老师
        val line2 = listOf(
            "第${course.startPeriod}-${course.endPeriod}节",
            course.classroom,
            course.teacher
        ).filter { it.isNotBlank() }.joinToString(" · ")

        // 第三行：上课时间段 · 上课中
        val timeRange = CourseScheduleTimes.getTimeRangeText(course.startPeriod, course.endPeriod)
        val line3 = "$timeRange · 上课中"

        // 第四行：第n周 · 距考试还有x天
        val line4 = "第${week}周" + if (examText.isNotBlank()) " · $examText" else ""

        val accent = readableCourseColor(course.color.toInt())
        val dot = colorDotEmoji(course.color.toInt())
        val displayName = "$dot ${course.name}"
        val title = SpannableString(displayName).apply {
            setSpan(
                ForegroundColorSpan(accent), dot.length + 1, length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        val bigText = SpannableString("$line2\n$line3\n$line4").apply {
            setSpan(
                ForegroundColorSpan(accent), 0, line2.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_jxust)
            .setContentTitle(title)
            .setContentText(
                SpannableString(line2).apply {
                    setSpan(
                        ForegroundColorSpan(accent), 0, length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            )
            .setStyle(Notification.BigTextStyle().bigText(bigText))
            .setContentIntent(openPending)
            .setDeleteIntent(dismissPending)
            .addAction(worksAction)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Notification.CATEGORY_PROGRESS
                else Notification.CATEGORY_STATUS
            )
            // 倒计时由系统渲染，App 不在前台也能持续走时
            .setWhen(endMs)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)

        if (Build.VERSION.SDK_INT >= 36 && manager.canPostPromotedNotifications()) {
            builder.setRequestPromotedOngoing(true)
        }

        manager.notify(NOTIFICATION_ID, builder.build())
        Log.i(TAG, "发布上课实时通知：${course.name}")
    }

    /** 第n周 + 与课程名匹配的最近一场考试 */
    private fun examStatus(exams: List<Exam>, courseName: String): String {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMs = today.timeInMillis
        val key = normalizeExamName(courseName)
        if (key.isEmpty()) return "暂无考试安排"

        fun matches(e: Exam): Boolean {
            val n = normalizeExamName(e.courseName)
            if (n.isEmpty()) return false
            if (n == key) return true
            return key.length >= 4 && (n.contains(key) || key.contains(n))
        }

        val upcoming = exams
            .filter { it.examStartTimestamp >= todayMs }
            .filter { matches(it) }
            .minByOrNull { it.examStartTimestamp }
            ?: return "暂无考试安排"

        val examDay = Calendar.getInstance().apply {
            timeInMillis = upcoming.examStartTimestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val days = ((examDay.timeInMillis - todayMs) / 86_400_000L).toInt()
        return when {
            days <= 0 -> "今天有考试"
            days == 1 -> "明天有考试"
            else -> "距考试还有${days}天"
        }
    }

    private fun normalizeExamName(name: String): String =
        name.replace(Regex("""[\s·（）()\[\]【】\-—_/\\]"""), "").lowercase()

    /** 用彩色圆点 emoji 体现课程颜色（系统通知不允许自定义文字颜色） */
    private fun colorDotEmoji(color: Int): String {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val palette = listOf(
            0xF44336 to "\uD83D\uDD34", // 红圆
            0xFF9800 to "\uD83D\uDFE0", // 橙圆
            0xFFC107 to "\uD83D\uDFE1", // 黄圆
            0x4CAF50 to "\uD83D\uDFE2", // 绿圆
            0x2196F3 to "\uD83D\uDD35", // 蓝圆
            0x9C27B0 to "\uD83D\uDFE3", // 紫圆
            0x795548 to "\uD83D\uDFE4", // 棕圆
            0x9E9E9E to "\u26AA",       // 白/灰圆
            0x212121 to "\u26AB"        // 黑圆
        )
        val nearest = palette.minByOrNull { (c, _) ->
            val pr = (c shr 16) and 0xFF
            val pg = (c shr 8) and 0xFF
            val pb = c and 0xFF
            (pr - r) * (pr - r) + (pg - g) * (pg - g) + (pb - b) * (pb - b)
        }
        return nearest?.second.orEmpty()
    }

    /** 课程颜色直接做正文颜色时，过亮/过暗会看不清，这里做一次对比度修正 */
    private fun readableCourseColor(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        return when {
            lum > 185f -> darken(color, 0.42f)
            lum < 55f -> lighten(color, 0.55f)
            else -> color or 0xFF000000.toInt()
        }
    }

    private fun darken(color: Int, ratio: Float): Int {
        val r = (((color shr 16) and 0xFF) * (1 - ratio)).toInt().coerceIn(0, 255)
        val g = (((color shr 8) and 0xFF) * (1 - ratio)).toInt().coerceIn(0, 255)
        val b = ((color and 0xFF) * (1 - ratio)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun lighten(color: Int, ratio: Float): Int {
        fun mix(c: Int): Int = (c + (255 - c) * ratio).toInt().coerceIn(0, 255)
        val r = mix((color shr 16) and 0xFF)
        val g = mix((color shr 8) and 0xFF)
        val b = mix(color and 0xFF)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun courseWindow(course: Course): Pair<Long, Long>? {
        val startSlot = CourseScheduleTimes.fullSchedule[course.startPeriod] ?: return null
        val endSlot = CourseScheduleTimes.fullSchedule[course.endPeriod] ?: return null
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startSlot.startHour)
            set(Calendar.MINUTE, startSlot.startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, endSlot.endHour)
            set(Calendar.MINUTE, endSlot.endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return start.timeInMillis to end.timeInMillis
    }

    private fun courseKey(course: Course): String {
        val base = if (course.courseInstanceId.isNotBlank()) course.courseInstanceId
        else "${course.name}|${course.dayOfWeek}|${course.startPeriod}|${course.endPeriod}"
        // 带上日期：用户划掉本周这节课，不影响下周同一门课
        val date = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
            .format(java.util.Date())
        return "$base@$date"
    }
}
