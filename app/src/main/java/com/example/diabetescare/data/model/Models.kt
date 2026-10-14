package com.example.diabetescare.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.time.LocalTime
import java.util.Date

enum class UserRole(val label: String) { PATIENT("patient"), DOCTOR("doctor") }

enum class Gender(val label: String) {
    FEMALE("Female"), MALE("Male"), UNSPECIFIED("Prefer not to say")
}

enum class DiabetesType(val label: String) {
    TYPE_1("Type 1"), TYPE_2("Type 2"), GESTATIONAL("Gestational")
}

/** Filter groups on "Find a doctor". */
enum class DoctorCategory(val label: String) {
    DIABETES_SPECIALIST("Diabetes specialist"),
    GENERAL_PHYSICIAN("General physician"),
    NUTRITIONIST("Nutritionist"),
}

enum class Specialization(val label: String, val category: DoctorCategory) {
    ENDOCRINOLOGIST("Endocrinologist", DoctorCategory.DIABETES_SPECIALIST),
    DIABETOLOGIST("Diabetologist", DoctorCategory.DIABETES_SPECIALIST),
    GENERAL_PHYSICIAN("General physician", DoctorCategory.GENERAL_PHYSICIAN),
    NUTRITIONIST("Nutritionist", DoctorCategory.NUTRITIONIST),
}

enum class Weekday(val label: String) {
    MONDAY("Monday"), TUESDAY("Tuesday"), WEDNESDAY("Wednesday"), THURSDAY("Thursday"),
    FRIDAY("Friday"), SATURDAY("Saturday"), SUNDAY("Sunday"),
}

/** `users/{uid}` — every account. */
data class UserDoc(
    val role: String = UserRole.PATIENT.name,
    val name: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Date? = null,
)

/** `patients/{uid}` — private health profile. */
data class PatientProfile(
    val age: Int = 0,
    val gender: String? = null,
    val diabetesType: String = DiabetesType.TYPE_2.name,
    val hba1c: Double? = null,
    val medication: String? = null,
    val targetLow: Int = 70,
    val targetHigh: Int = 180,
    val goalWater: Int = 8,
    val goalSteps: Int = 7000,
    val goalActiveMin: Int = 30,
    val shareWithDoctors: Boolean = false,
    val doctorIds: List<String> = emptyList(),
)

/** `doctors/{uid}` — public profile shown on "Find a doctor". [id] is the document id (not stored as a field). */
data class DoctorProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String? = null,
    val specialization: String = "",
    val category: String = DoctorCategory.DIABETES_SPECIALIST.name,
    val licenseNo: String = "",
    val clinicName: String = "",
    val clinicAddress: String = "",
    val yearsExperience: Int = 0,
    val rating: Double = 0.0,
    val workingDays: Map<String, Boolean> = emptyMap(),
    val startHour: Int = 9,
    val endHour: Int = 17,
    val slotMinutes: Int = 90,
)

enum class ReadingType(val label: String) {
    FASTING("Fasting"), BEFORE_MEAL("Before meal"), AFTER_MEAL("After meal"), BEDTIME("Bedtime")
}

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACK("Snack");

    companion object {
        /** A sensible default for "now": the meal people usually eat at this time. */
        fun at(time: LocalTime): MealType = when (time.hour) {
            in 4..10 -> BREAKFAST
            in 11..15 -> LUNCH
            in 18..22 -> DINNER
            else -> SNACK
        }
    }
}

enum class AppointmentStatus(val label: String) {
    PENDING("Pending"), APPROVED("Confirmed"), DECLINED("Declined"), CANCELLED("Cancelled")
}

// The models below are read from Firestore by hand (see PatientRepository) so they can stay immutable.

data class GlucoseReading(
    val id: String,
    val value: Int,
    val type: ReadingType,
    val takenAt: Date,
    val note: String? = null,
)

/** `patients/{uid}/meals/{id}`. */
data class Meal(val id: String, val type: MealType, val description: String, val eatenAt: Date)

/** `patients/{uid}/activity/{yyyy-MM-dd}` — one document per day. */
data class DailyActivity(val water: Int = 0, val steps: Int = 0, val activeMin: Int = 0)

/** `patients/{uid}/reminders/{id}` — a daily glucose check. */
data class Reminder(
    val id: String,
    val name: String,
    val hour: Int,
    val minute: Int,
    val readingType: ReadingType,
    val enabled: Boolean,
)

/** `appointments/{id}`. Doctor details are copied in at booking so lists need no extra reads. */
data class Appointment(
    val id: String,
    val doctorId: String,
    val doctorName: String,
    val startAt: Date,
    val status: AppointmentStatus,
    val specialization: String = "",
    val clinicName: String = "",
    val patientId: String = "",
    val patientName: String = "",
    /** Saved on this phone but not yet on the server (offline). Not stored in Firestore. */
    val waitingToSend: Boolean = false,
) {
    /** Still worth showing as "coming up": in the future and not declined or cancelled. */
    fun isUpcoming(now: Date = Date()): Boolean =
        startAt.after(now) && (status == AppointmentStatus.PENDING || status == AppointmentStatus.APPROVED)
}
