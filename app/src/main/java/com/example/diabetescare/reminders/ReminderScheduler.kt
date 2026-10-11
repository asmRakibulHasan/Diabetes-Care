package com.example.diabetescare.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import androidx.core.content.getSystemService
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Schedules glucose-check notifications with AlarmManager. They use exact alarms: Android may
 * delay an inexact alarm by up to an hour, too late for "check again in 15 minutes" after a low.
 * If exact alarms aren't allowed, it falls back to an inexact one rather than not reminding at all.
 *
 * Daily reminders are also kept in local preferences, so they can be rescheduled after a reboot
 * without a network or a signed-in Firestore session.
 */
class ReminderScheduler(private val context: Context) {
    private val prefs = context.getSharedPreferences("daily_reminders", Context.MODE_PRIVATE)

    /** One notification at [atMillis]. Scheduling again with the same [requestCode] replaces it. */
    fun scheduleOnce(atMillis: Long, requestCode: Int, title: String, text: String) {
        set(atMillis, pendingIntent(requestCode, title, text, daily = null))
    }

    /** Makes the scheduled daily alarms match [reminders]: enabled ones on, everything else off. */
    fun syncDaily(reminders: List<Reminder>) {
        val enabled = reminders.filter { it.enabled }
        val keep = enabled.map { it.id }.toSet()
        stored().filter { it.id !in keep }.forEach { cancel(it) }
        enabled.forEach { scheduleNext(it) }
        prefs.edit { putStringSet(KEY, enabled.map(::encode).toSet()) }
    }

    /** Re-creates the stored daily alarms, e.g. after a reboot. */
    fun rescheduleStored() = stored().forEach { scheduleNext(it) }

    /** Called when a daily alarm fires: queue the same reminder for its next time. */
    fun scheduleNext(reminder: Reminder) {
        set(nextAt(reminder.hour, reminder.minute), pendingIntent(requestCodeFor(reminder.id), TITLE, describe(reminder), daily = reminder))
    }

    /** Stops every daily reminder, e.g. on log out. */
    fun cancelAll() {
        stored().forEach { cancel(it) }
        prefs.edit { remove(KEY) }
    }

    private fun cancel(reminder: Reminder) {
        context.getSystemService<AlarmManager>()!!.cancel(pendingIntent(requestCodeFor(reminder.id), TITLE, "", daily = reminder))
    }

    private fun set(atMillis: Long, pending: PendingIntent) {
        val alarms = context.getSystemService<AlarmManager>()!!
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }

    private fun pendingIntent(requestCode: Int, title: String, text: String, daily: Reminder?): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_ID, requestCode)
            .putExtra(ReminderReceiver.EXTRA_TITLE, title)
            .putExtra(ReminderReceiver.EXTRA_TEXT, text)
        if (daily != null) intent.putExtra(ReminderReceiver.EXTRA_DAILY, encode(daily))
        return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun stored(): List<Reminder> = prefs.getStringSet(KEY, emptySet()).orEmpty().mapNotNull(::decode)

    companion object {
        private const val KEY = "reminders"
        private const val TITLE = "Time to check your glucose"

        // Daily alarms use their own request-code range so they never clash with one-off ones.
        private fun requestCodeFor(reminderId: String) = ("daily:$reminderId").hashCode()

        fun describe(r: Reminder) = "${r.name} · ${r.readingType.label}"

        /** Next time [hour]:[minute] comes round: later today, or tomorrow. */
        fun nextAt(hour: Int, minute: Int, now: LocalDateTime = LocalDateTime.now(), zone: ZoneId = ZoneId.systemDefault()): Long {
            var at = now.toLocalDate().atTime(LocalTime.of(hour, minute))
            if (!at.isAfter(now)) at = at.plusDays(1)
            return at.atZone(zone).toInstant().toEpochMilli()
        }

        fun encode(r: Reminder) = listOf(r.id, r.hour, r.minute, r.readingType.name, r.name).joinToString("|")

        fun decode(s: String): Reminder? {
            val p = s.split("|", limit = 5)
            if (p.size < 5) return null
            return Reminder(
                id = p[0],
                name = p[4],
                hour = p[1].toIntOrNull() ?: return null,
                minute = p[2].toIntOrNull() ?: return null,
                readingType = runCatching { ReadingType.valueOf(p[3]) }.getOrDefault(ReadingType.FASTING),
                enabled = true,
            )
        }
    }
}
