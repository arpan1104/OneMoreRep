package com.jimmyjim.ironsync.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jimmyjim.ironsync.MainActivity
import com.jimmyjim.ironsync.R
import com.jimmyjim.ironsync.data.remote.AppNotificationDto
import com.jimmyjim.ironsync.data.remote.AppReleaseDto
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import java.util.Calendar

object AppNotifications {
    const val CHANNEL_UPDATES = "app_updates_v2"
    const val CHANNEL_ANNOUNCEMENTS = "app_announcements_v1"
    const val CHANNEL_DAILY_REMINDER = "daily_pr_reminder_v2"

    private const val PREFS_NAME = "ironsync_notifications"
    private const val KEY_NOTIFIED_UPDATE_VERSION = "notified_update_version"
    private const val KEY_LAST_DAILY_DATE = "last_daily_reminder_date"
    private const val KEY_SEEN_ANNOUNCEMENTS = "seen_announcement_ids"

    private const val NOTIF_ID_UPDATE = 4101
    private const val NOTIF_ID_DAILY_REMINDER = 4102
    private const val NOTIF_ID_ANNOUNCEMENT_BASE = 4200

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val updateChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "App Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifies immediately when a new version of One More Rep is released"
            enableVibration(true)
        }

        val announcementChannel = NotificationChannel(
            CHANNEL_ANNOUNCEMENTS,
            "One More Rep Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Important alerts and updates from One More Rep"
            enableVibration(true)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_DAILY_REMINDER,
            "Daily 7 PM PR Reminder",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily 7:00 PM reminder to log PRs (Monday through Saturday)"
            enableVibration(true)
        }

        nm.createNotificationChannel(updateChannel)
        nm.createNotificationChannel(announcementChannel)
        nm.createNotificationChannel(reminderChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyUpdateAvailable(context: Context, release: AppReleaseDto) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getInt(KEY_NOTIFIED_UPDATE_VERSION, -1) == release.versionCode) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_UPDATE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = release.releaseNotes.ifBlank {
            "Tap to download and install One More Rep v${release.versionName}."
        }
        val notif = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle("Update v${release.versionName} Available")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_UPDATE, notif)
            prefs.edit().putInt(KEY_NOTIFIED_UPDATE_VERSION, release.versionCode).apply()
        }
    }

    fun notifyAnnouncement(context: Context, item: AppNotificationDto, currentUserId: String? = null) {
        if (item.id.isBlank() || item.title.isBlank() || item.body.isBlank()) return
        val target = item.targetUserId
        if (!target.isNullOrBlank() && target != currentUserId) return
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_ANNOUNCEMENTS, emptySet()).orEmpty().toMutableSet()
        if (!seen.add(item.id)) return
        if (seen.size > 40) {
            val trimmed = seen.toList().takeLast(30).toSet()
            seen.clear()
            seen.addAll(trimmed)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notifId = NOTIF_ID_ANNOUNCEMENT_BASE + (item.id.hashCode() and 0x3FF)
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ANNOUNCEMENTS)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle(item.title)
            .setContentText(item.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notif)
            prefs.edit().putStringSet(KEY_SEEN_ANNOUNCEMENTS, seen).apply()
        }
    }

    fun wasDailyReminderFiredToday(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_DAILY_DATE, null) == WorkoutSplitCodec.dateKeyFor(nowMs)
    }

    fun notifyDailyPrReminder(
        context: Context,
        splitMuscles: List<SplitMuscleGroup>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (!hasNotificationPermission(context)) return
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayKey = WorkoutSplitCodec.dateKeyFor(nowMs)
        if (prefs.getString(KEY_LAST_DAILY_DATE, null) == todayKey) return

        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIF_ID_DAILY_REMINDER,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (splitMuscles.isNotEmpty()) {
            "Today is ${splitMuscles.joinToString(" & ") { it.label }} day — log today's PRs!"
        } else {
            "7:00 PM check-in: log today's PRs or body weight in One More Rep."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.drawable.ic_notification_dumbbell)
            .setContentTitle("Log Today's PRs")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DAILY_REMINDER, notif)
            prefs.edit().putString(KEY_LAST_DAILY_DATE, todayKey).apply()
        }
    }
}
