package com.example.diabetescare.domain

import com.example.diabetescare.data.model.DoctorProfile
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/** Appointment slots from a doctor's working days and hours. */
object Slots {
    /** Start times from [DoctorProfile.startHour] every [DoctorProfile.slotMinutes], each ending by [DoctorProfile.endHour]. */
    fun times(doctor: DoctorProfile): List<LocalTime> {
        if (doctor.slotMinutes <= 0) return emptyList()
        val end = doctor.endHour * 60
        return generateSequence(doctor.startHour * 60) { it + doctor.slotMinutes }
            .takeWhile { it + doctor.slotMinutes <= end }
            .map { LocalTime.of(it / 60, it % 60) }
            .toList()
    }

    fun isWorkingDay(doctor: DoctorProfile, date: LocalDate): Boolean = doctor.workingDays[date.dayOfWeek.name] == true

    /** Slots on [date] that haven't started yet at [now]. */
    fun openTimes(doctor: DoctorProfile, date: LocalDate, now: LocalDateTime): List<LocalTime> {
        if (!isWorkingDay(doctor, date)) return emptyList()
        return times(doctor).filter { date.atTime(it).isAfter(now) }
    }

    /** The next [count] days with a slot still to come (ignoring bookings), within [lookAheadDays]. */
    fun upcomingDays(doctor: DoctorProfile, now: LocalDateTime, count: Int = 5, lookAheadDays: Int = 21): List<LocalDate> =
        (0 until lookAheadDays).asSequence()
            .map { now.toLocalDate().plusDays(it.toLong()) }
            .filter { openTimes(doctor, it, now).isNotEmpty() }
            .take(count)
            .toList()

    /** "Mon–Fri, 9 AM – 5 PM": runs of 3+ days as a range, shorter runs listed. */
    fun workingHours(doctor: DoctorProfile): String {
        val days = DayOfWeek.entries.filter { doctor.workingDays[it.name] == true }
        if (days.isEmpty()) return "No working days set"
        val runs = mutableListOf<MutableList<DayOfWeek>>()
        days.forEach { d -> if (runs.lastOrNull()?.last()?.plus(1) == d && d != DayOfWeek.MONDAY) runs.last().add(d) else runs.add(mutableListOf(d)) }
        fun short(d: DayOfWeek) = d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val dayText = runs.joinToString(", ") { r -> if (r.size >= 3) "${short(r.first())}–${short(r.last())}" else r.joinToString(", ") { short(it) } }
        return "$dayText, ${hour(doctor.startHour)} – ${hour(doctor.endHour)}"
    }

    /** "9 AM", "12 PM", "5 PM". */
    fun hour(h: Int): String = when {
        h == 0 || h == 24 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }

    /** The first day within [lookAheadDays] with a slot still to come, or null. */
    fun nextAvailableDay(doctor: DoctorProfile, now: LocalDateTime, lookAheadDays: Int = 14): LocalDate? =
        (0 until lookAheadDays).asSequence()
            .map { now.toLocalDate().plusDays(it.toLong()) }
            .firstOrNull { openTimes(doctor, it, now).isNotEmpty() }
}
