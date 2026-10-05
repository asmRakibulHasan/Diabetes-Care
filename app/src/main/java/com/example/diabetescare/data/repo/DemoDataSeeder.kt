package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.ReadingType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date

/**
 * Debug-only helper: fills the signed-in patient's account with the design's sample data
 * so screens can be checked before every logging screen exists.
 */
class DemoDataSeeder(private val db: FirebaseFirestore) {

    suspend fun seed(uid: String) {
        val patient = db.collection("patients").document(uid)
        val today = LocalDate.now()
        val batch = db.batch()

        fun reading(day: LocalDate, hour: Int, minute: Int, value: Int, type: ReadingType) {
            val at = day.atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant()
            batch.set(
                patient.collection("readings").document(),
                mapOf("value" to value, "type" to type.name, "takenAt" to Timestamp(Date.from(at))),
            )
        }
        val yesterday = today.minusDays(1)
        reading(yesterday, 7, 10, 98, ReadingType.FASTING)
        reading(yesterday, 20, 40, 212, ReadingType.AFTER_MEAL)
        reading(yesterday, 22, 30, 132, ReadingType.BEDTIME)
        reading(today, 7, 5, 104, ReadingType.FASTING)
        reading(today, 9, 30, 126, ReadingType.AFTER_MEAL)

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
