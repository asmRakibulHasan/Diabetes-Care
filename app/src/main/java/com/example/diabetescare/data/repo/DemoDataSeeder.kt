package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.ReadingType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import kotlin.random.Random

/**
 * Debug-only helper: fills the signed-in patient's account with 30 days of sample readings
 * and today's activity, so History and Home can be checked with realistic data.
 */
class DemoDataSeeder(private val db: FirebaseFirestore) {

    suspend fun seed(uid: String) {
        val patient = db.collection("patients").document(uid)
        val today = LocalDate.now()
        val batch = db.batch()

        // Fixed ids, so seeding again overwrites the demo readings instead of duplicating them.
        fun reading(day: LocalDate, hour: Int, minute: Int, value: Int, type: ReadingType) {
            val at = day.atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant()
            if (at.isAfter(Instant.now())) return
            batch.set(
                patient.collection("readings").document("demo-$day-$hour"),
                mapOf("value" to value, "type" to type.name, "takenAt" to Timestamp(Date.from(at))),
            )
        }
        // 30 days of fasting, after-dinner and bedtime readings, mostly in range with a few highs and lows.
        for (daysAgo in 29 downTo 0) {
            val day = today.minusDays(daysAgo.toLong())
            val random = Random(day.toEpochDay())
            reading(day, 7, random.nextInt(0, 30), random.nextInt(78, 135), ReadingType.FASTING)
            reading(day, 20, random.nextInt(0, 50), if (daysAgo % 6 == 1) 212 else random.nextInt(120, 195), ReadingType.AFTER_MEAL)
            reading(day, 22, 30, if (daysAgo == 12) 64 else random.nextInt(95, 160), ReadingType.BEDTIME)
        }

        batch.set(
            patient.collection("activity").document(PatientRepository.dayKey(today)),
            mapOf("water" to 5, "steps" to 4200, "activeMin" to 24),
            SetOptions.merge(),
        )

        // Accounts created before reminders existed get the defaults too.
        if (patient.collection("reminders").limit(1).get().await().isEmpty) {
            PatientRepository.DEFAULT_REMINDERS.forEach { batch.set(patient.collection("reminders").document(), it) }
        }
        batch.commit().await()
    }
}
