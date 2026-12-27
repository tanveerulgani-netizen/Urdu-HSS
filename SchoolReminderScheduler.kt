package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.data.CourseEntity
import com.example.data.DateTimeUtils
import com.example.data.ScheduleEntryEntity
import com.example.data.SchoolBellSchedule
import com.example.data.resolvePeriodRoman
import com.example.data.resolveScheduleRoom
import com.example.data.resolveScheduleSubject
import java.util.Calendar
import java.util.TimeZone

data class LocalAlertStatus(
    val dailyRemindersEnabled: Boolean,
    val periodAlertsEnabled: Boolean,
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val statusMessage: String,
    val needsNotificationSettings: Boolean,
    val needsExactAlarmSettings: Boolean,
)

object SchoolReminderScheduler {
    private const val TAG = "SchoolReminderSched"
    val IST_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    const val ACTION_DAILY_REMINDER = "com.example.notifications.ACTION_DAILY_REMINDER"
    const val ACTION_PERIOD_CHANGE = "com.example.notifications.ACTION_PERIOD_CHANGE"

    const val EXTRA_ALERT_ID = "extra_alert_id"
    const val EXTRA_ALERT_TITLE = "extra_alert_title"
    const val EXTRA_ALERT_BODY = "extra_alert_body"
    const val EXTRA_START_MINUTES = "extra_start_minutes"
    const val EXTRA_PERIOD_ROMAN = "extra_period_roman"
    const val EXTRA_IS_DAILY_REMINDER = "extra_is_daily_reminder"

    private const val REQ_DAILY_MORNING = 41020
    private const val REQ_DAILY_AFTERNOON = 41620
    private const val REQ_PERIOD_BASE = 42000

    private const val MORNING_MINUTES = 10 * 60 + 20   // 10:20 AM IST
    private const val AFTERNOON_MINUTES = 16 * 60 + 20 // 04:20 PM IST

    private const val DAILY_MORNING_ID = "daily_1020"
    private const val DAILY_AFTERNOON_ID = "daily_1620"
    private const val REMINDER_CATCHUP_WINDOW_MIN = 30
    private const val PERIOD_CATCHUP_WINDOW_MIN = 20

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun getStatus(context: Context): LocalAlertStatus {
        val appContext = context.applicationContext
        val dailyOn = NotificationPreferences.isDailyRemindersEnabled(appContext)
        val periodOn = NotificationPreferences.isPeriodAlertsEnabled(appContext)
        val notifGranted = NotificationHelper.hasNotificationPermission(appContext)
        val exactAllowed = canScheduleExactAlarms(appContext)

        val isSunday = isSundayIst()
        val message = when {
            !notifGranted -> "Notifications are disabled. Enable them in Settings to receive daily reminders and period alerts."
            !dailyOn && !periodOn -> "Local reminders and period alerts are turned off."
            !exactAllowed && isSunday && periodOn -> "Using battery-safe schedule (10:20 AM & 4:20 PM IST). Period alerts paused on Sunday holiday."
            !exactAllowed -> "Using battery-safe schedule. Enable Exact Alarms in Settings for on-the-minute bell alerts."
            isSunday && periodOn -> "Exact local alerts active (10:20 AM & 4:20 PM IST). Period alerts paused on Sunday holiday."
            else -> "Exact local alerts active (10:20 AM & 4:20 PM IST + Periods I–VI)."
        }

        return LocalAlertStatus(
            dailyRemindersEnabled = dailyOn,
            periodAlertsEnabled = periodOn,
            notificationsGranted = notifGranted,
            exactAlarmsAllowed = exactAllowed,
            statusMessage = message,
            needsNotificationSettings = !notifGranted,
            needsExactAlarmSettings = notifGranted && (dailyOn || periodOn) && !exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
                .onFailure { openAppNotificationSettings(context) }
        } else {
            openAppNotificationSettings(context)
        }
    }

    /**
     * Builds the ordered list of Period I–VI transition specs from the official bell schedule,
     * enriched with any matching classes/custom start times from active `schedule_entries`.
     */
    fun buildPeriodTransitions(
        scheduleEntries: List<ScheduleEntryEntity>,
        coursesById: Map<String, CourseEntity>,
        dayOfWeek: Int = currentIstDayOfWeek(),
    ): List<PeriodTransitionSpec> {
        if (DateTimeUtils.isSunday(dayOfWeek) || dayOfWeek !in 1..6) {
            return emptyList()
        }
        val dayEntries = scheduleEntries.filter {
            it.dayOfWeek == dayOfWeek && !DateTimeUtils.isSunday(it.dayOfWeek)
        }
        val specsByMinutes = linkedMapOf<Int, PeriodTransitionSpec>()

        SchoolBellSchedule.dailySlots
            .filter { it.romanNumeral != null }
            .forEach { slot ->
                val roman = slot.romanNumeral.orEmpty()
                val matching = dayEntries.filter { entry ->
                    val entryRoman = resolvePeriodRoman(
                        explicitPeriod = entry.period,
                        courseCode = coursesById[entry.courseId]?.code,
                        startMinutes = entry.startMinutes,
                        endMinutes = entry.endMinutes,
                    )
                    entryRoman.equals(roman, ignoreCase = true) ||
                        (entry.startMinutes <= slot.endMinutes && entry.endMinutes >= slot.startMinutes)
                }
                val summary = if (matching.isNotEmpty()) {
                    val sample = matching.take(2).joinToString(", ") { entry ->
                        val course = coursesById[entry.courseId]
                        val cls = resolveScheduleRoom(entry, course).ifBlank { "Class" }
                        val sub = resolveScheduleSubject(entry, course)
                        if (sub.isNotBlank()) "$cls ($sub)" else cls
                    }
                    val extra = (matching.size - 2).coerceAtLeast(0)
                    if (extra > 0) "$sample +$extra more" else sample
                } else {
                    "${slot.timeRangeLabel}"
                }

                specsByMinutes[slot.startMinutes] = PeriodTransitionSpec(
                    id = slot.id,
                    romanNumeral = roman,
                    label = slot.label,
                    startMinutes = slot.startMinutes,
                    summary = summary,
                )
            }

        // Also include any custom timetable start minutes not matching the standard bell slot start.
        dayEntries.groupBy { it.startMinutes }.forEach { (startMin, entries) ->
            if (startMin !in specsByMinutes && startMin in 0..1439) {
                val first = entries.first()
                val course = coursesById[first.courseId]
                val roman = resolvePeriodRoman(
                    explicitPeriod = first.period,
                    courseCode = course?.code,
                    startMinutes = first.startMinutes,
                    endMinutes = first.endMinutes,
                ).ifBlank { "Period" }
                val sample = entries.take(2).joinToString(", ") { e ->
                    val c = coursesById[e.courseId]
                    resolveScheduleRoom(e, c).ifBlank { resolveScheduleSubject(e, c).ifBlank { "Scheduled class" } }
                }
                specsByMinutes[startMin] = PeriodTransitionSpec(
                    id = "custom_$startMin",
                    romanNumeral = roman,
                    label = if (roman != "Period") "Period $roman" else "Scheduled Class",
                    startMinutes = startMin,
                    summary = sample,
                )
            }
        }

        return specsByMinutes.values.sortedBy { it.startMinutes }
    }

    fun syncTimetableAndReschedule(
        context: Context,
        scheduleEntries: List<ScheduleEntryEntity>,
        coursesById: Map<String, CourseEntity>,
    ) {
        val appContext = context.applicationContext
        val previousSpecs = NotificationPreferences.loadPeriodTransitions(appContext)
        val todayDow = currentIstDayOfWeek()
        if (!DateTimeUtils.isSunday(todayDow)) {
            val specs = buildPeriodTransitions(scheduleEntries, coursesById, todayDow)
            NotificationPreferences.savePeriodTransitions(appContext, specs)
            val newReqCodes = specs.map { REQ_PERIOD_BASE + it.startMinutes }.toSet()
            previousSpecs.forEach { oldSpec ->
                val oldReqCode = REQ_PERIOD_BASE + oldSpec.startMinutes
                if (oldReqCode !in newReqCodes) {
                    cancelAlarm(appContext, oldReqCode, ACTION_PERIOD_CHANGE)
                }
            }
        } else if (previousSpecs.isEmpty()) {
            // Preserve Mon–Sat transition metadata without scheduling anything on Sunday.
            val mondaySpecs = buildPeriodTransitions(scheduleEntries, coursesById, dayOfWeek = 1)
            NotificationPreferences.savePeriodTransitions(appContext, mondaySpecs)
        }
        rescheduleAll(appContext)
    }

    fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        NotificationHelper.ensureNotificationChannel(appContext)

        if (NotificationPreferences.isDailyRemindersEnabled(appContext)) {
            scheduleDailyReminder(
                context = appContext,
                requestCode = REQ_DAILY_MORNING,
                alertId = DAILY_MORNING_ID,
                title = "Morning Reminder · Govt Urdu HSS",
                body = "Morning assembly begins at 10:25 AM IST. Check today's timetable and proxy notices.",
                targetMinutes = MORNING_MINUTES,
            )
            scheduleDailyReminder(
                context = appContext,
                requestCode = REQ_DAILY_AFTERNOON,
                alertId = DAILY_AFTERNOON_ID,
                title = "Closing Reminder · Govt Urdu HSS",
                body = "Period VI ends at 4:25 PM IST, followed by closing assembly at 4:26 PM.",
                targetMinutes = AFTERNOON_MINUTES,
            )
        } else {
            cancelAlarm(appContext, REQ_DAILY_MORNING, ACTION_DAILY_REMINDER)
            cancelAlarm(appContext, REQ_DAILY_AFTERNOON, ACTION_DAILY_REMINDER)
        }

        // Sunday holiday guard: cancel any pending period-change alarms and skip scheduling on Sunday.
        if (isSundayIst()) {
            cancelAllPeriodAlarms(appContext)
            return
        }

        val cachedSpecs = NotificationPreferences.loadPeriodTransitions(appContext)
            .ifEmpty { buildPeriodTransitions(emptyList(), emptyMap(), dayOfWeek = currentIstDayOfWeek()) }

        // Clear any previously scheduled bell alarms within standard range before scheduling current list
        val activeRequestCodes = mutableSetOf<Int>()
        if (NotificationPreferences.isPeriodAlertsEnabled(appContext)) {
            cachedSpecs.forEach { spec ->
                val reqCode = REQ_PERIOD_BASE + spec.startMinutes
                activeRequestCodes.add(reqCode)
                schedulePeriodAlarm(appContext, spec, reqCode)
            }
        }
        // Cancel default bell slot alarms if disabled or removed
        SchoolBellSchedule.dailySlots
            .filter { it.romanNumeral != null }
            .forEach { slot ->
                val reqCode = REQ_PERIOD_BASE + slot.startMinutes
                if (reqCode !in activeRequestCodes) {
                    cancelAlarm(appContext, reqCode, ACTION_PERIOD_CHANGE)
                }
            }
    }

    fun cancelAllPeriodAlarms(context: Context, extraStartMinutes: Int? = null) {
        val appContext = context.applicationContext
        val cachedSpecs = NotificationPreferences.loadPeriodTransitions(appContext)
        cachedSpecs.forEach { spec ->
            cancelAlarm(appContext, REQ_PERIOD_BASE + spec.startMinutes, ACTION_PERIOD_CHANGE)
        }
        SchoolBellSchedule.dailySlots
            .filter { it.romanNumeral != null }
            .forEach { slot ->
                cancelAlarm(appContext, REQ_PERIOD_BASE + slot.startMinutes, ACTION_PERIOD_CHANGE)
            }
        if (extraStartMinutes != null && extraStartMinutes in 0..1439) {
            cancelAlarm(appContext, REQ_PERIOD_BASE + extraStartMinutes, ACTION_PERIOD_CHANGE)
        }
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        cancelAlarm(appContext, REQ_DAILY_MORNING, ACTION_DAILY_REMINDER)
        cancelAlarm(appContext, REQ_DAILY_AFTERNOON, ACTION_DAILY_REMINDER)
        cancelAllPeriodAlarms(appContext)
    }

    fun scheduleDailyReminder(
        context: Context,
        requestCode: Int,
        alertId: String,
        title: String,
        body: String,
        targetMinutes: Int,
        forceTomorrow: Boolean = false,
    ) {
        val triggerAt = nextTriggerMillisIst(
            targetMinutes = targetMinutes,
            schoolDaysOnly = false,
            forceNextDay = forceTomorrow,
        )
        val intent = Intent(context, SchoolAlarmReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_ALERT_TITLE, title)
            putExtra(EXTRA_ALERT_BODY, body)
            putExtra(EXTRA_START_MINUTES, targetMinutes)
            putExtra(EXTRA_IS_DAILY_REMINDER, true)
        }
        scheduleCompat(context, requestCode, triggerAt, intent)
    }

    fun schedulePeriodAlarm(
        context: Context,
        spec: PeriodTransitionSpec,
        requestCode: Int = REQ_PERIOD_BASE + spec.startMinutes,
        forceNextSchoolDay: Boolean = false,
    ) {
        // Hard Sunday holiday guard: never schedule period-change alarms on Sunday.
        if (isSundayIst()) {
            cancelAlarm(context, requestCode, ACTION_PERIOD_CHANGE)
            return
        }
        val triggerAt = nextTriggerMillisIst(
            targetMinutes = spec.startMinutes,
            schoolDaysOnly = true,
            forceNextDay = forceNextSchoolDay,
        )
        val triggerCal = Calendar.getInstance(IST_TIME_ZONE).apply { timeInMillis = triggerAt }
        if (DateTimeUtils.isSunday(triggerCal)) {
            cancelAlarm(context, requestCode, ACTION_PERIOD_CHANGE)
            return
        }
        val title = "Period ${spec.romanNumeral} Starting · ${DateTimeUtils.formatMinutes(spec.startMinutes)}"
        val body = spec.summary.ifBlank { "${spec.label} is starting now." }
        val intent = Intent(context, SchoolAlarmReceiver::class.java).apply {
            action = ACTION_PERIOD_CHANGE
            putExtra(EXTRA_ALERT_ID, spec.id)
            putExtra(EXTRA_ALERT_TITLE, title)
            putExtra(EXTRA_ALERT_BODY, body)
            putExtra(EXTRA_START_MINUTES, spec.startMinutes)
            putExtra(EXTRA_PERIOD_ROMAN, spec.romanNumeral)
            putExtra(EXTRA_IS_DAILY_REMINDER, false)
        }
        scheduleCompat(context, requestCode, triggerAt, intent)
    }

    /**
     * Foreground/resume catch-up check so users opening the app shortly after a reminder
     * or period transition don't miss it even if the OS delayed or suppressed a background alarm.
     */
    fun checkMissedTransitionsOnResume(
        context: Context,
        scheduleEntries: List<ScheduleEntryEntity>,
        coursesById: Map<String, CourseEntity>,
    ) {
        val appContext = context.applicationContext
        if (!NotificationHelper.hasNotificationPermission(appContext)) return

        val nowCal = Calendar.getInstance(IST_TIME_ZONE)
        val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val dateKey = "${nowCal.get(Calendar.YEAR)}-${nowCal.get(Calendar.DAY_OF_YEAR)}"
        val dayOfWeek = calendarDayToMonSun(nowCal.get(Calendar.DAY_OF_WEEK))

        if (NotificationPreferences.isDailyRemindersEnabled(appContext)) {
            maybeFireMissedAlert(
                context = appContext,
                handledKey = "$dateKey|$DAILY_MORNING_ID",
                nowMinutes = nowMinutes,
                targetMinutes = MORNING_MINUTES,
                windowMinutes = REMINDER_CATCHUP_WINDOW_MIN,
                title = "Morning Reminder · Govt Urdu HSS",
                body = "Morning assembly begins at 10:25 AM IST. Check today's timetable and proxy notices.",
            )
            maybeFireMissedAlert(
                context = appContext,
                handledKey = "$dateKey|$DAILY_AFTERNOON_ID",
                nowMinutes = nowMinutes,
                targetMinutes = AFTERNOON_MINUTES,
                windowMinutes = REMINDER_CATCHUP_WINDOW_MIN,
                title = "Closing Reminder · Govt Urdu HSS",
                body = "Period VI ends at 4:25 PM IST, followed by closing assembly at 4:26 PM.",
            )
        }

        if (DateTimeUtils.isSunday(dayOfWeek)) {
            cancelAllPeriodAlarms(appContext)
            return
        }

        if (NotificationPreferences.isPeriodAlertsEnabled(appContext) && dayOfWeek in 1..6) {
            val specs = buildPeriodTransitions(scheduleEntries, coursesById, dayOfWeek)
            specs.forEach { spec ->
                maybeFireMissedAlert(
                    context = appContext,
                    handledKey = "$dateKey|${spec.id}",
                    nowMinutes = nowMinutes,
                    targetMinutes = spec.startMinutes,
                    windowMinutes = PERIOD_CATCHUP_WINDOW_MIN,
                    title = "Period ${spec.romanNumeral} Starting · ${DateTimeUtils.formatMinutes(spec.startMinutes)}",
                    body = spec.summary.ifBlank { "${spec.label} is starting now." },
                )
            }
        }
    }

    private fun maybeFireMissedAlert(
        context: Context,
        handledKey: String,
        nowMinutes: Int,
        targetMinutes: Int,
        windowMinutes: Int,
        title: String,
        body: String,
    ) {
        if (nowMinutes < targetMinutes || nowMinutes > targetMinutes + windowMinutes) return
        if (NotificationPreferences.wasAlertHandled(context, handledKey)) return
        NotificationPreferences.markAlertHandled(context, handledKey)
        NotificationHelper.showLocalNotification(
            context = context,
            notificationKey = handledKey,
            title = title,
            body = body,
            channelId = NotificationHelper.REMINDERS_CHANNEL_ID,
        )
    }

    private fun scheduleCompat(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm denied; falling back to inexact alarm: ${se.message}")
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to schedule alarm ($requestCode): ${e.message}")
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int, action: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, SchoolAlarmReceiver::class.java).apply { this.action = action }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun currentIstDateKey(): String {
        val cal = Calendar.getInstance(IST_TIME_ZONE)
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    fun currentIstDayOfWeek(): Int =
        calendarDayToMonSun(Calendar.getInstance(IST_TIME_ZONE).get(Calendar.DAY_OF_WEEK))

    fun isSundayIst(): Boolean = DateTimeUtils.isSunday(currentIstDayOfWeek())

    private fun calendarDayToMonSun(calendarDay: Int): Int = when (calendarDay) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> DateTimeUtils.SUNDAY_DAY_OF_WEEK
    }

    private fun nextTriggerMillisIst(
        targetMinutes: Int,
        schoolDaysOnly: Boolean,
        forceNextDay: Boolean,
    ): Long {
        val now = Calendar.getInstance(IST_TIME_ZONE)
        val cal = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, targetMinutes / 60)
            set(Calendar.MINUTE, targetMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceNextDay || cal.timeInMillis <= now.timeInMillis + 1_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        if (schoolDaysOnly) {
            while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }
}
