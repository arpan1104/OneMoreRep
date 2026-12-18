package com.jimmyjim.ironsync.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val ACTION_DAILY_PR_REMINDER = "com.jimmyjim.ironsync.ACTION_DAILY_PR_REMINDER"
    private const val SESSION_PREFS = "ironsync_session"
    private const val KEY_DAILY_7PM_REMINDER = "daily_7pm_reminder_enabled"
    private const val ALARM_REQUEST_CODE = 7190
    private const val UPDATE_WORK_NAME = "ironsync_periodic_update_check"

    /**
     * Returns the next trigger timestamp at 19:00:00.000 local time on Monday..Saturday (never Sunday).
     */
    fun computeNextReminderTimeMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun isDaily7PmReminderEnabled(context: Context): Boolean =
        context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DAILY_7PM_REMINDER, true)

    fun scheduleAll(context: Context) {
        AppNotifications.ensureChannels(context)
        schedulePeriodicUpdateChecks(context)
        scheduleNextDaily7PmReminder(context)
    }

    fun schedulePeriodicUpdateChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UPDATE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleNextDaily7PmReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyPrReminderReceiver::class.java).apply {
            action = ACTION_DAILY_PR_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!isDaily7PmReminderEnabled(context)) {
            alarmManager.cancel(pi)
            return
        }

        val triggerAt = computeNextReminderTimeMs()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    /**
     * Backup catch-up triggered from WorkManager in case OEM battery saver deferred AlarmManager past 7:00 PM.
     */
    fun checkAndFireDailyCatchUp(context: Context, nowMs: Long = System.currentTimeMillis()) {
        if (!isDaily7PmReminderEnabled(context)) return
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) return
        if (cal.get(Calendar.HOUR_OF_DAY) < 19) return
        if (AppNotifications.wasDailyReminderFiredToday(context, nowMs)) return

        val splitJson = context
            .getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
            .getString("workout_split_json", null)
        val split = WorkoutSplitCodec.decodeSplit(splitJson)
        val (_, todaysGroups) = WorkoutSplitCodec.todayMuscleGroups(split, nowMs)
        AppNotifications.notifyDailyPrReminder(context, todaysGroups, nowMs)
    }
}
