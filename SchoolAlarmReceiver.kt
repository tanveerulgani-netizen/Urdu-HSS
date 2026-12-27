package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SchoolAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> {
                SchoolReminderScheduler.rescheduleAll(appContext)
            }

            SchoolReminderScheduler.ACTION_DAILY_REMINDER,
            SchoolReminderScheduler.ACTION_PERIOD_CHANGE,
            -> {
                val isDaily = intent.getBooleanExtra(SchoolReminderScheduler.EXTRA_IS_DAILY_REMINDER, false)
                val alertId = intent.getStringExtra(SchoolReminderScheduler.EXTRA_ALERT_ID).orEmpty()
                val title = intent.getStringExtra(SchoolReminderScheduler.EXTRA_ALERT_TITLE).orEmpty()
                val body = intent.getStringExtra(SchoolReminderScheduler.EXTRA_ALERT_BODY).orEmpty()
                val startMinutes = intent.getIntExtra(SchoolReminderScheduler.EXTRA_START_MINUTES, -1)
                val roman = intent.getStringExtra(SchoolReminderScheduler.EXTRA_PERIOD_ROMAN).orEmpty()

                val isPeriodChange = !isDaily || intent.action == SchoolReminderScheduler.ACTION_PERIOD_CHANGE
                if (isPeriodChange && SchoolReminderScheduler.isSundayIst()) {
                    SchoolReminderScheduler.cancelAllPeriodAlarms(
                        appContext,
                        extraStartMinutes = startMinutes.takeIf { it in 0..1439 },
                    )
                    return
                }

                val enabled = if (isDaily) {
                    NotificationPreferences.isDailyRemindersEnabled(appContext)
                } else {
                    NotificationPreferences.isPeriodAlertsEnabled(appContext)
                }

                if (enabled && alertId.isNotBlank()) {
                    val handledKey = "${SchoolReminderScheduler.currentIstDateKey()}|$alertId"
                    val isSchoolDay = !SchoolReminderScheduler.isSundayIst()
                    if ((isDaily || isSchoolDay) && !NotificationPreferences.wasAlertHandled(appContext, handledKey)) {
                        NotificationPreferences.markAlertHandled(appContext, handledKey)
                        NotificationHelper.showLocalNotification(
                            context = appContext,
                            notificationKey = handledKey,
                            title = title,
                            body = body,
                            channelId = NotificationHelper.REMINDERS_CHANNEL_ID,
                        )
                    }
                }

                // Always chain the next day's / next school day's alarm when enabled.
                if (enabled && startMinutes in 0..1439 && alertId.isNotBlank()) {
                    if (isDaily) {
                        val reqCode = if (alertId == "daily_1020") 41020 else 41620
                        SchoolReminderScheduler.scheduleDailyReminder(
                            context = appContext,
                            requestCode = reqCode,
                            alertId = alertId,
                            title = title,
                            body = body,
                            targetMinutes = startMinutes,
                            forceTomorrow = true,
                        )
                    } else if (!SchoolReminderScheduler.isSundayIst()) {
                        SchoolReminderScheduler.schedulePeriodAlarm(
                            context = appContext,
                            spec = PeriodTransitionSpec(
                                id = alertId,
                                romanNumeral = roman,
                                label = "Period $roman",
                                startMinutes = startMinutes,
                                summary = body,
                            ),
                            forceNextSchoolDay = true,
                        )
                    }
                }
            }
        }
    }
}
