package com.example.diabetescare.domain

import com.example.diabetescare.data.model.Reminder
import java.time.LocalTime

data class NextCheck(val reminder: Reminder, val time: LocalTime, val isTomorrow: Boolean)

/** The next enabled reminder after [now]; wraps to tomorrow's first one. */
fun nextCheck(reminders: List<Reminder>, now: LocalTime): NextCheck? {
    val enabled = reminders.filter { it.enabled }
        .map { it to LocalTime.of(it.hour, it.minute) }
        .sortedBy { it.second }
    val later = enabled.firstOrNull { it.second.isAfter(now) }
    return when {
        later != null -> NextCheck(later.first, later.second, isTomorrow = false)
        enabled.isNotEmpty() -> NextCheck(enabled.first().first, enabled.first().second, isTomorrow = true)
        else -> null
    }
}
