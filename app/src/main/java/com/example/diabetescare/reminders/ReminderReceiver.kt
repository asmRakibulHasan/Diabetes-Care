package com.example.diabetescare.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.example.diabetescare.MainActivity
import com.example.diabetescare.R

/**
 * Shows a glucose-check notification when an alarm from [ReminderScheduler] fires, and queues
 * a daily reminder's next alarm. Tapping the notification opens Log glucose.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(EXTRA_DAILY)?.let(ReminderScheduler::decode)?.let { ReminderScheduler(context).scheduleNext(it) }

        val id = intent.getIntExtra(EXTRA_ID, 0)
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_LOG, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(intent.getStringExtra(EXTRA_TITLE))
            .setContentText(intent.getStringExtra(EXTRA_TEXT))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked after the check; nothing to show.
        }
    }

    companion object {
        const val CHANNEL_ID = "glucose_checks"
        const val EXTRA_ID = "id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
        const val EXTRA_DAILY = "daily"

        /** Creates the notification channel; safe to call on every app start. */
        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val channel = NotificationChannel(CHANNEL_ID, "Glucose checks", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Reminders to check your blood glucose." }
            context.getSystemService<NotificationManager>()!!.createNotificationChannel(channel)
        }
    }
}
