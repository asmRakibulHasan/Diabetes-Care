package com.example.diabetescare.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService

/**
 * Schedules glucose-check notifications with AlarmManager. They use exact alarms: Android may
 * delay an inexact alarm by up to an hour, too late for "check again in 15 minutes" after a low.
 * If exact alarms aren't allowed, it falls back to an inexact one rather than not reminding at all.
 */
class ReminderScheduler(private val context: Context) {

    /** One notification at [atMillis]. Scheduling again with the same [requestCode] replaces it. */
    fun scheduleOnce(atMillis: Long, requestCode: Int, title: String, text: String) {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_ID, requestCode)
            .putExtra(ReminderReceiver.EXTRA_TITLE, title)
            .putExtra(ReminderReceiver.EXTRA_TEXT, text)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarms = context.getSystemService<AlarmManager>()!!
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }
}
