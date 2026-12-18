package com.jimmyjim.ironsync.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import java.util.Calendar

class DailyPrReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                ReminderScheduler.scheduleAll(context)
            }
            ReminderScheduler.ACTION_DAILY_PR_REMINDER -> {
                val now = System.currentTimeMillis()
                val cal = Calendar.getInstance().apply { timeInMillis = now }
                if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY &&
                    ReminderScheduler.isDaily7PmReminderEnabled(context)
                ) {
                    val splitJson = context
                        .getSharedPreferences("ironsync_session", Context.MODE_PRIVATE)
                        .getString("workout_split_json", null)
                    val split = WorkoutSplitCodec.decodeSplit(splitJson)
                    val (_, todaysGroups) = WorkoutSplitCodec.todayMuscleGroups(split, now)
                    AppNotifications.notifyDailyPrReminder(context, todaysGroups, now)
                }
                ReminderScheduler.scheduleNextDaily7PmReminder(context)
            }
        }
    }
}
