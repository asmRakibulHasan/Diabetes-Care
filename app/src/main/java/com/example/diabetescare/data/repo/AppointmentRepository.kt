package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.DoctorProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date

/** The slot was taken by someone else between showing it and requesting it. */
class SlotTakenException : Exception()

/** Couldn't reach the server in time; Firestore keeps the request and sends it when back online. */
class RequestQueuedException : Exception()

class AppointmentRepository(private val db: FirebaseFirestore) {

    /**
     * Requests [startAt] with [doctor] in one batch: the appointment, the doctor's public booked
     * slot, and the doctor in the patient's `doctorIds` (which lets the doctor see shared data).
     * Waits for the server, because only it can tell us whether the slot was still free.
     */
    suspend fun request(patientId: String, patientName: String, doctor: DoctorProfile, startAt: Date): String {
        val appointment = db.collection("appointments").document()
        val start = Timestamp(startAt)
        val slot = db.collection("doctors").document(doctor.id).collection("bookedSlots").document(startAt.time.toString())
        val commit = db.batch()
            .set(
                appointment,
                mapOf(
                    "patientId" to patientId,
                    "patientName" to patientName,
                    "doctorId" to doctor.id,
                    "doctorName" to doctor.name,
                    "specialization" to doctor.specialization,
                    "clinicName" to doctor.clinicName,
                    "startAt" to start,
                    "status" to AppointmentStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            .set(slot, mapOf("startAt" to start, "appointmentId" to appointment.id))
            .update(db.collection("patients").document(patientId), "doctorIds", FieldValue.arrayUnion(doctor.id))
            .commit()
        try {
            // await() on a write yields null, so return true to tell success apart from a timeout.
            withTimeoutOrNull(SERVER_WAIT_MS) { commit.await(); true } ?: throw RequestQueuedException()
        } catch (e: FirebaseFirestoreException) {
            // The rules refuse the batch when the slot already exists; any other refusal is a real error.
            val taken = e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                runCatching { slot.get(Source.SERVER).await().exists() }.getOrDefault(false)
            throw if (taken) SlotTakenException() else e
        }
        return appointment.id
    }

    private companion object {
        const val SERVER_WAIT_MS = 15_000L
    }
}
