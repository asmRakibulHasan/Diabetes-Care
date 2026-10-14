package com.example.diabetescare.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/** Date and time text in the style the design uses ("Today, 9:30 AM", "Tue, 6 Oct"). */
object TimeFormat {
    private val time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val shortDate = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun time(t: LocalTime): String = t.format(time)

    fun relativeDateTime(date: Date, zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zone)): String {
        val dt = Instant.ofEpochMilli(date.time).atZone(zone)
        val day = when (dt.toLocalDate()) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> dt.format(shortDate)
        }
        return "$day, ${dt.format(time)}"
    }

    /** "Today, 4 Oct", "Yesterday, 3 Oct" or "Fri, 2 Oct". */
    fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today, ${date.format(dayMonth)}"
        today.minusDays(1) -> "Yesterday, ${date.format(dayMonth)}"
        else -> date.format(shortDate)
    }

    /** Section heading for a day's readings: "Today", "Yesterday" or "Fri, 2 Oct". */
    fun dayHeading(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(shortDate)
    }

    /** A coming day: "Today", "Tomorrow" or "Tue, 6 Oct". */
    fun upcomingDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> date.format(shortDate)
    }

    /** A short "when" for narrow lists: "7:00 AM" today, "Yest. 2:00 PM", or "6 Oct". */
    fun compact(date: Date, zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zone)): String {
        val dt = Instant.ofEpochMilli(date.time).atZone(zone)
        return when (dt.toLocalDate()) {
            today -> dt.format(time)
            today.minusDays(1) -> "Yest. ${dt.format(time)}"
            else -> dt.format(dayMonth)
        }
    }

    fun shortDateTime(date: Date, zone: ZoneId = ZoneId.systemDefault()): String {
        val dt = Instant.ofEpochMilli(date.time).atZone(zone)
        return "${dt.format(shortDate)} · ${dt.format(time)}"
    }

    /** "Good morning / afternoon / evening"; a plain "Hello" from midnight to 5 AM. */
    fun greeting(now: LocalTime = LocalTime.now()): String = when (now.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..23 -> "Good evening"
        else -> "Hello"
    }
}
