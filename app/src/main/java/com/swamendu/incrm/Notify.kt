package com.swamendu.incrm

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Calendar

/**
 * One daily reminder, delivered by AlarmManager. Inexact on purpose: an exact
 * alarm would need SCHEDULE_EXACT_ALARM and a settings detour, and "around
 * 9:30" is all a calling list needs.
 */
object Notify {

    private const val CHANNEL_ID = "incrm_daily"
    private const val REQUEST_CODE = 4711

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily follow-up reminder",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "A nudge when customers are due for a call today"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    /** True when Android will let us fire to the exact minute. */
    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(android.net.Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        }
    }

    fun canPost(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun schedule(ctx: Context) {
        val hour = Prefs.reminderHour(ctx)
        if (hour < 0) {
            cancel(ctx)
            return
        }
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(ctx, ReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getBroadcast(ctx, REQUEST_CODE, intent, flags)

        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, Prefs.reminderMinute(ctx))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        runCatching {
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
            } else {
                // falls back to a window of a few minutes rather than not firing at all
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
            }
        }
    }

    /** Fires once, [minutes] from now, without touching tomorrow's schedule. */
    fun snooze(ctx: Context, minutes: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(ctx, ReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getBroadcast(ctx, REQUEST_CODE + 1, intent, flags)
        val when_ = System.currentTimeMillis() + minutes * 60_000L
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when_, pending) }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(ctx, ReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getBroadcast(ctx, REQUEST_CODE, intent, flags)
        runCatching { am.cancel(pending) }
    }

    fun showNow(ctx: Context) {
        ensureChannel(ctx)
        if (!canPost(ctx)) return
        val due = Prefs.dueCount(ctx)
        val target = Prefs.dailyTarget(ctx)
        val done = Prefs.callsToday(ctx, Dates.formatDay(System.currentTimeMillis()))

        val title = if (due > 0) "$due follow-up${if (due == 1) "" else "s"} due today" else "Time to call"
        val body = if (due > 0)
            "You have logged $done of $target calls today. Open INC CRM to continue."
        else
            "$done of $target calls logged today. Open INC CRM to keep going."

        val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val content = open?.let { PendingIntent.getActivity(ctx, 0, it, flags) }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(ctx, CHANNEL_ID) else @Suppress("DEPRECATION") Notification.Builder(ctx)

        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
        if (content != null) builder.setContentIntent(content)

        runCatching {
            ctx.getSystemService(NotificationManager::class.java)
                ?.notify(REQUEST_CODE, builder.build())
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        runCatching {
            Notify.showNow(context)
            Prefs.setLastReminderDay(
                context,
                java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date())
            )
        }
        // chain the next day, since setAndAllowWhileIdle is one-shot
        runCatching { Notify.schedule(context) }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            runCatching { Notify.schedule(context) }
        }
    }
}

/** Shows today's reminder if its time has passed and it has not been shown yet. */
fun catchUpReminder(ctx: Context) {
    if (!Prefs.reminderEnabled(ctx)) return
    val cal = java.util.Calendar.getInstance()
    val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
    val dueMin = Prefs.reminderHour(ctx) * 60 + Prefs.reminderMinute(ctx)
    if (nowMin < dueMin) return
    val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date())
    if (Prefs.lastReminderDay(ctx) == today) return
    runCatching {
        Notify.showNow(ctx)
        Prefs.setLastReminderDay(ctx, today)
    }
}

/** After 7 pm, if the day is short of target, say so once. */
fun eveningNudge(ctx: Context, done: Int, target: Int) {
    if (target <= 0 || done >= target) return
    if (!Prefs.reminderEnabled(ctx)) return
    val cal = java.util.Calendar.getInstance()
    if (cal.get(java.util.Calendar.HOUR_OF_DAY) < 19) return
    val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT).format(java.util.Date())
    if (Prefs.nudgeDay(ctx) == today) return
    runCatching {
        Notify.showNow(ctx)
        Prefs.setNudgeDay(ctx, today)
    }
}
