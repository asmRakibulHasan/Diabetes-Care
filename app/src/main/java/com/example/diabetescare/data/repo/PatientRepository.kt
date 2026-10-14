package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.data.model.DailyActivity
import com.example.diabetescare.data.model.DiabetesType
import com.example.diabetescare.data.model.Gender
import com.example.diabetescare.data.model.GlucoseReading
import com.example.diabetescare.data.model.Meal
import com.example.diabetescare.data.model.MealType
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.model.ReadingType
import com.example.diabetescare.data.model.Reminder
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date

class PatientRepository(private val db: FirebaseFirestore) {

    private fun patient(uid: String) = db.collection("patients").document(uid)

    fun observeName(uid: String): Flow<String> =
        db.collection("users").document(uid).snapshots().map { it.getString("name").orEmpty() }

    fun observeProfile(uid: String): Flow<PatientProfile> =
        patient(uid).snapshots().map { it.toPatientProfile() }

    fun observeLatestReading(uid: String): Flow<GlucoseReading?> =
        patient(uid).collection("readings")
            .orderBy("takenAt", Query.Direction.DESCENDING)
            .limit(1)
            .snapshots()
            .map { snap -> snap.documents.firstOrNull()?.toReading() }

    /** The [count] newest readings, newest first. */
    fun observeRecentReadings(uid: String, count: Long): Flow<List<GlucoseReading>> =
        patient(uid).collection("readings")
            .orderBy("takenAt", Query.Direction.DESCENDING)
            .limit(count)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toReading() } }

    /** The [count] newest meals, newest first. */
    fun observeRecentMeals(uid: String, count: Long): Flow<List<Meal>> =
        patient(uid).collection("meals")
            .orderBy("eatenAt", Query.Direction.DESCENDING)
            .limit(count)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { d ->
                    Meal(
                        id = d.id,
                        type = enumOr(d.getString("mealType"), MealType.SNACK),
                        description = d.getString("description").orEmpty(),
                        eatenAt = d.getTimestamp("eatenAt")?.toDate() ?: return@mapNotNull null,
                    )
                }
            }

    /** Readings taken at or after [since], newest first. Always date-bounded to keep reads low. */
    fun observeReadingsSince(uid: String, since: Date): Flow<List<GlucoseReading>> =
        patient(uid).collection("readings")
            .whereGreaterThanOrEqualTo("takenAt", Timestamp(since))
            .orderBy("takenAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toReading() } }

    /** One reading; emits null if it doesn't exist (or was deleted). */
    fun observeReading(uid: String, readingId: String): Flow<GlucoseReading?> =
        patient(uid).collection("readings").document(readingId).snapshots().map { it.toReading() }

    fun observeActivity(uid: String, date: LocalDate): Flow<DailyActivity> =
        patient(uid).collection("activity").document(dayKey(date)).snapshots().map {
            DailyActivity(
                water = it.getLong("water")?.toInt() ?: 0,
                steps = it.getLong("steps")?.toInt() ?: 0,
                activeMin = it.getLong("activeMin")?.toInt() ?: 0,
            )
        }

    fun observeReminders(uid: String): Flow<List<Reminder>> =
        patient(uid).collection("reminders").snapshots().map { snap ->
            snap.documents.mapNotNull { d ->
                Reminder(
                    id = d.id,
                    name = d.getString("name") ?: return@mapNotNull null,
                    hour = d.getLong("hour")?.toInt() ?: return@mapNotNull null,
                    minute = d.getLong("minute")?.toInt() ?: 0,
                    readingType = enumOr(d.getString("readingType"), ReadingType.FASTING),
                    enabled = d.getBoolean("enabled") ?: false,
                )
            }
        }

    /** Saves a reading and returns its id. */
    suspend fun addReading(uid: String, value: Int, type: ReadingType, takenAt: Date, note: String?): String {
        val doc = patient(uid).collection("readings").document()
        val data = buildMap {
            put("value", value)
            put("type", type.name)
            put("takenAt", Timestamp(takenAt))
            if (!note.isNullOrBlank()) put("note", note.trim())
        }
        doc.set(data).awaitBriefly()
        return doc.id
    }

    suspend fun addMeal(uid: String, type: MealType, description: String, eatenAt: Date) {
        patient(uid).collection("meals").document()
            .set(mapOf("mealType" to type.name, "description" to description.trim(), "eatenAt" to Timestamp(eatenAt)))
            .awaitBriefly()
    }

    /** Replaces the day's activity totals. */
    suspend fun setActivity(uid: String, date: LocalDate, activity: DailyActivity) {
        patient(uid).collection("activity").document(dayKey(date))
            .set(mapOf("water" to activity.water, "steps" to activity.steps, "activeMin" to activity.activeMin), SetOptions.merge())
            .awaitBriefly()
    }

    /**
     * Saves the Reminders & goals page in one batch: reminders (an empty id means new),
     * deleted reminders, the target range and the daily goals.
     */
    suspend fun saveRemindersAndGoals(
        uid: String,
        reminders: List<Reminder>,
        deletedIds: Collection<String>,
        targetLow: Int,
        targetHigh: Int,
        goalWater: Int,
        goalSteps: Int,
        goalActiveMin: Int,
    ) {
        val patient = patient(uid)
        val collection = patient.collection("reminders")
        db.batch().apply {
            reminders.forEach { r ->
                set(if (r.id.isEmpty()) collection.document() else collection.document(r.id), r.toMap())
            }
            deletedIds.forEach { delete(collection.document(it)) }
            set(
                patient,
                mapOf(
                    "targetLow" to targetLow, "targetHigh" to targetHigh,
                    "goalWater" to goalWater, "goalSteps" to goalSteps, "goalActiveMin" to goalActiveMin,
                ),
                SetOptions.merge(),
            )
        }.commit().awaitBriefly()
    }

    /** Saves the Profile tab's edit sheet in one batch: the name (on `users`) and the health profile. */
    suspend fun updateProfile(
        uid: String,
        name: String,
        age: Int,
        gender: Gender?,
        diabetesType: DiabetesType,
        medication: String?,
        hba1c: Double?,
    ) {
        db.batch()
            .update(db.collection("users").document(uid), "name", name)
            .set(
                patient(uid),
                mapOf(
                    "age" to age, "gender" to gender?.name, "diabetesType" to diabetesType.name,
                    "medication" to medication, "hba1c" to hba1c,
                ),
                SetOptions.merge(),
            )
            .commit().awaitBriefly()
    }

    /** Private (false) or shared with the doctors in `doctorIds` (true). The security rules check this flag. */
    suspend fun setSharing(uid: String, share: Boolean) {
        patient(uid).set(mapOf("shareWithDoctors" to share), SetOptions.merge()).awaitBriefly()
    }

    /** The patient's appointments (all statuses), soonest first. */
    fun observeAppointments(uid: String): Flow<List<Appointment>> =
        db.collection("appointments").whereEqualTo("patientId", uid).snapshots().map { snap ->
            snap.documents.mapNotNull { it.toAppointment() }.sortedBy { it.startAt }
        }

    companion object {
        private val DAY_KEY = DateTimeFormatter.ISO_LOCAL_DATE

        /** Document id for a day's activity, e.g. "2026-10-06". */
        fun dayKey(date: LocalDate): String = date.format(DAY_KEY)

        /** Reminders every new patient starts with (matches the Reminders design). */
        val DEFAULT_REMINDERS = listOf(
            Reminder("", "Morning check", 7, 0, ReadingType.FASTING, enabled = true),
            Reminder("", "Evening check", 20, 30, ReadingType.AFTER_MEAL, enabled = true),
            Reminder("", "Bedtime check", 22, 30, ReadingType.BEDTIME, enabled = false),
        ).map { it.toMap() }
    }
}

/**
 * Firestore applies a write to the local cache at once and, offline, syncs it later.
 * So wait only briefly for the server; errors such as a denied write still surface.
 */
internal suspend fun Task<Void>.awaitBriefly() {
    withTimeoutOrNull(3_000L) { await() }
}

private fun Reminder.toMap() =
    mapOf("name" to name, "hour" to hour, "minute" to minute, "readingType" to readingType.name, "enabled" to enabled)

internal inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
    name?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default

private fun DocumentSnapshot.toReading(): GlucoseReading? {
    val value = getLong("value")?.toInt() ?: return null
    val takenAt = getTimestamp("takenAt")?.toDate() ?: return null
    return GlucoseReading(id, value, enumOr(getString("type"), ReadingType.FASTING), takenAt, getString("note"))
}

private fun DocumentSnapshot.toPatientProfile(): PatientProfile {
    val defaults = PatientProfile()
    return PatientProfile(
        age = getLong("age")?.toInt() ?: defaults.age,
        gender = getString("gender"),
        diabetesType = getString("diabetesType") ?: defaults.diabetesType,
        hba1c = getDouble("hba1c"),
        medication = getString("medication"),
        targetLow = getLong("targetLow")?.toInt() ?: defaults.targetLow,
        targetHigh = getLong("targetHigh")?.toInt() ?: defaults.targetHigh,
        goalWater = getLong("goalWater")?.toInt() ?: defaults.goalWater,
        goalSteps = getLong("goalSteps")?.toInt() ?: defaults.goalSteps,
        goalActiveMin = getLong("goalActiveMin")?.toInt() ?: defaults.goalActiveMin,
        shareWithDoctors = getBoolean("shareWithDoctors") ?: false,
        doctorIds = (get("doctorIds") as? List<*>).orEmpty().filterIsInstance<String>(),
    )
}
