package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.DoctorProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class DoctorRepository(private val db: FirebaseFirestore) {

    /** Every doctor, by name. The list is small, so search and filters run in memory. */
    fun observeDoctors(): Flow<List<DoctorProfile>> =
        db.collection("doctors").snapshots().map { snap ->
            snap.toObjects(DoctorProfile::class.java).sortedBy { it.name.removePrefix("Dr. ").lowercase() }
        }

    /** One doctor; null if the account no longer exists. */
    fun observeDoctor(doctorId: String): Flow<DoctorProfile?> =
        db.collection("doctors").document(doctorId).snapshots().map { it.toObject(DoctorProfile::class.java) }

    /**
     * Whether this doctor may read the patient's health data: the rules allow it only when the
     * patient shares with doctors they've booked. A refusal means "Private".
     */
    suspend fun canSeePatient(patientId: String): Boolean = try {
        db.collection("patients").document(patientId).get().await()
        true
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else throw e
    }

    /** Start times (epoch millis) already taken with this doctor from [since] on. */
    fun observeBookedSlots(doctorId: String, since: Date): Flow<Set<Long>> =
        db.collection("doctors").document(doctorId).collection("bookedSlots")
            .whereGreaterThanOrEqualTo("startAt", Timestamp(since))
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.getTimestamp("startAt")?.toDate()?.time }.toSet() }
}
