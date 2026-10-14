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
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date

/** The slot was taken by someone else between showing it and requesting it. */
class SlotTakenException : Exception()

/** Couldn't reach the server in time; Firestore keeps request [appointmentId] and sends it when back online. */
class RequestQueuedException(val appointmentId: String) : Exception()

/** Pending or confirmed: the appointments that let a doctor see a sharing patient's data. */
fun Appointment.grantsAccess(): Boolean = status == AppointmentStatus.PENDING || status == AppointmentStatus.APPROVED

/** Doctors in [doctorIds] the patient no longer has a pending or confirmed appointment with. */
fun staleDoctorIds(doctorIds: List<String>, appointments: List<Appointment>): Set<String> =
    doctorIds.toSet() - appointments.filter { it.grantsAccess() }.map { it.doctorId }.toSet()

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
            if (!commit.awaitServer()) throw RequestQueuedException(appointment.id)
        } catch (e: FirebaseFirestoreException) {
            // The rules refuse the batch when the slot already exists; any other refusal is a real error.
            val taken = e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                runCatching { slot.get(Source.SERVER).await().exists() }.getOrDefault(false)
            throw if (taken) SlotTakenException() else e
        }
        return appointment.id
    }

    /**
     * One appointment, live (the doctor's reply shows up as it happens); null if it's gone. Also
     * re-emits when an offline request reaches the server, so [Appointment.waitingToSend] clears.
     * After a request made offline, the listener can reach the server just before the request does;
     * the rules then see no document and refuse, so a refusal is retried a few times.
     */
    fun observe(appointmentId: String): Flow<Appointment?> =
        db.collection("appointments").document(appointmentId).snapshots(MetadataChanges.INCLUDE)
            .map { it.toAppointment() }
            .retryWhen { cause, attempt ->
                (cause.isPermissionDenied() && attempt < LISTEN_RETRIES).also { if (it) delay(LISTEN_RETRY_MS) }
            }

    // Status changes below are local-first like the app's other writes: offline, Firestore shows
    // them at once and sends them later, so they don't wait for the server.

    /**
     * Cancels the appointment and frees its slot for other patients. Then, if that was the
     * patient's last pending or confirmed appointment with this doctor, the doctor loses access.
     */
    suspend fun cancel(appointment: Appointment) {
        db.batch()
            .update(db.collection("appointments").document(appointment.id), "status", AppointmentStatus.CANCELLED.name)
            .delete(db.collection("doctors").document(appointment.doctorId).collection("bookedSlots").document(appointment.startAt.time.toString()))
            .commit()
            .awaitBriefly()
        runCatching { removeStaleDoctors(appointment.patientId) }
    }

    /**
     * Takes doctors off the patient's `doctorIds` when no pending or confirmed appointment with them
     * remains, so a cancelled or declined booking no longer lets them see shared data. Runs on the
     * patient's side (after cancelling, and when the app opens, which also catches declines). Reads
     * from the server only: offline it fails and removes nothing, rather than trusting stale data.
     */
    suspend fun removeStaleDoctors(patientId: String) {
        val patient = db.collection("patients").document(patientId)
        val doctorIds = (patient.get(Source.SERVER).await().get("doctorIds") as? List<*>).orEmpty().filterIsInstance<String>()
        if (doctorIds.isEmpty()) return
        val mine = db.collection("appointments").whereEqualTo("patientId", patientId).get(Source.SERVER).await()
        val stale = staleDoctorIds(doctorIds, mine.documents.mapNotNull { it.toAppointment() })
        if (stale.isNotEmpty()) patient.update("doctorIds", FieldValue.arrayRemove(*stale.toTypedArray())).awaitBriefly()
    }

    /** All of a doctor's appointments, soonest first. */
    fun observeForDoctor(doctorId: String): Flow<List<Appointment>> =
        db.collection("appointments").whereEqualTo("doctorId", doctorId).snapshots().map { snap ->
            snap.documents.mapNotNull { it.toAppointment() }.sortedBy { it.startAt }
        }

    suspend fun approve(appointment: Appointment) {
        db.collection("appointments").document(appointment.id)
            .update("status", AppointmentStatus.APPROVED.name)
            .awaitBriefly()
    }

    /**
     * Declines the request and frees the slot for other patients. Then, if the patient has no other
     * pending or confirmed appointment with this doctor, the doctor gives up access to their data.
     */
    suspend fun decline(appointment: Appointment) {
        db.batch()
            .update(db.collection("appointments").document(appointment.id), "status", AppointmentStatus.DECLINED.name)
            .delete(db.collection("doctors").document(appointment.doctorId).collection("bookedSlots").document(appointment.startAt.time.toString()))
            .commit()
            .awaitBriefly()
        // Best effort: if it fails (offline, or rules not yet published) the patient's app removes it later.
        runCatching { leavePatientIfDone(appointment) }
    }

    /** The doctor takes themselves off the patient's `doctorIds` unless another pending or confirmed appointment remains. */
    private suspend fun leavePatientIfDone(appointment: Appointment) {
        val withPatient = db.collection("appointments")
            .whereEqualTo("doctorId", appointment.doctorId)
            .whereEqualTo("patientId", appointment.patientId)
            .get(Source.SERVER).await()
            .documents.mapNotNull { it.toAppointment() }
        if (withPatient.none { it.id != appointment.id && it.grantsAccess() }) {
            db.collection("patients").document(appointment.patientId)
                .update("doctorIds", FieldValue.arrayRemove(appointment.doctorId))
                .awaitBriefly()
        }
    }

    /** Waits for the server to confirm a write: true when it did, false on timeout (still queued). */
    private suspend fun Task<Void>.awaitServer(): Boolean =
        withTimeoutOrNull(SERVER_WAIT_MS) { await(); true } ?: false

    private companion object {
        const val SERVER_WAIT_MS = 15_000L
        const val LISTEN_RETRIES = 3L
        const val LISTEN_RETRY_MS = 2_000L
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
        waitingToSend = metadata.hasPendingWrites(),
    )
}
