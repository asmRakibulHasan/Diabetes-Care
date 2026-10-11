package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.AppointmentStatus
import com.example.diabetescare.data.model.DoctorProfile
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
            commit.awaitServer()
        } catch (e: FirebaseFirestoreException) {
            // The rules refuse the batch when the slot already exists; any other refusal is a real error.
            val taken = e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                runCatching { slot.get(Source.SERVER).await().exists() }.getOrDefault(false)
            throw if (taken) SlotTakenException() else e
        }
        return appointment.id
    }

    /** One appointment, live (the doctor's reply shows up as it happens); null if it's gone. */
    fun observe(appointmentId: String): Flow<Appointment?> =
        db.collection("appointments").document(appointmentId).snapshots().map { it.toAppointment() }

    /** Cancels the appointment and frees its slot for other patients. */
    suspend fun cancel(appointment: Appointment) {
        db.batch()
            .update(db.collection("appointments").document(appointment.id), "status", AppointmentStatus.CANCELLED.name)
            .delete(db.collection("doctors").document(appointment.doctorId).collection("bookedSlots").document(appointment.startAt.time.toString()))
            .commit()
            .awaitServer()
    }

    /** All of a doctor's appointments, soonest first. */
    fun observeForDoctor(doctorId: String): Flow<List<Appointment>> =
        db.collection("appointments").whereEqualTo("doctorId", doctorId).snapshots().map { snap ->
            snap.documents.mapNotNull { it.toAppointment() }.sortedBy { it.startAt }
        }

    suspend fun approve(appointment: Appointment) {
        db.collection("appointments").document(appointment.id)
            .update("status", AppointmentStatus.APPROVED.name)
            .awaitServer()
    }

    /** Declines the request and frees the slot for other patients. */
    suspend fun decline(appointment: Appointment) {
        db.batch()
            .update(db.collection("appointments").document(appointment.id), "status", AppointmentStatus.DECLINED.name)
            .delete(db.collection("doctors").document(appointment.doctorId).collection("bookedSlots").document(appointment.startAt.time.toString()))
            .commit()
            .awaitServer()
    }

    /** Waits for the server to confirm a write; await() yields null, so true marks success vs. timeout. */
    private suspend fun Task<Void>.awaitServer() {
        withTimeoutOrNull(SERVER_WAIT_MS) { await(); true } ?: throw RequestQueuedException()
    }

    private companion object {
        const val SERVER_WAIT_MS = 15_000L
    }
}

internal fun DocumentSnapshot.toAppointment(): Appointment? {
    return Appointment(
        id = id,
        doctorId = getString("doctorId") ?: return null,
        doctorName = getString("doctorName").orEmpty(),
        startAt = getTimestamp("startAt")?.toDate() ?: return null,
        status = enumOr(getString("status"), AppointmentStatus.PENDING),
        specialization = getString("specialization").orEmpty(),
        clinicName = getString("clinicName").orEmpty(),
        patientId = getString("patientId").orEmpty(),
        patientName = getString("patientName").orEmpty(),
    )
}
