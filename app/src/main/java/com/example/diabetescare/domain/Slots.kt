package com.example.diabetescare.domain

import com.example.diabetescare.data.model.DoctorProfile
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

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

    /** The first day within [lookAheadDays] with a slot still to come, or null. */
    fun nextAvailableDay(doctor: DoctorProfile, now: LocalDateTime, lookAheadDays: Int = 14): LocalDate? =
        (0 until lookAheadDays).asSequence()
            .map { now.toLocalDate().plusDays(it.toLong()) }
            .firstOrNull { openTimes(doctor, it, now).isNotEmpty() }
}
