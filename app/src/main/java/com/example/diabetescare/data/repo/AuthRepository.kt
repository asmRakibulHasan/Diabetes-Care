package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.DoctorProfile
import com.example.diabetescare.data.model.PatientProfile
import com.example.diabetescare.data.model.UserDoc
import com.example.diabetescare.data.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await

/** Signed in, but the account belongs to the other role. */
class WrongRoleException(val actualRole: UserRole) : Exception()

/** Auth account exists but its `users/{uid}` document is missing. */
class IncompleteAccountException : Exception()

class AuthRepository(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val currentUserId: String? get() = auth.currentUser?.uid
    val currentEmail: String? get() = auth.currentUser?.email

    suspend fun fetchRole(uid: String): UserRole? =
        db.collection(USERS).document(uid).get().await()
            .getString("role")
            ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }

    /** Signs in and checks the account matches [expectedRole]; signs back out if it doesn't. */
    suspend fun signIn(email: String, password: String, expectedRole: UserRole): UserRole {
        val uid = auth.signInWithEmailAndPassword(email, password).await().user!!.uid
        val role = try {
            fetchRole(uid)
        } catch (e: Exception) {
            auth.signOut()
            throw e
        }
        when {
            role == null -> { auth.signOut(); throw IncompleteAccountException() }
            role != expectedRole -> { auth.signOut(); throw WrongRoleException(role) }
        }
        return role
    }

    suspend fun registerPatient(name: String, email: String, password: String, profile: PatientProfile) =
        register(name, email, password, UserRole.PATIENT) { uid ->
            val patient = db.collection(PATIENTS).document(uid)
            set(patient, profile)
            PatientRepository.DEFAULT_REMINDERS.forEach { set(patient.collection("reminders").document(), it) }
        }

    suspend fun registerDoctor(email: String, password: String, profile: DoctorProfile) =
        register(profile.name, email, password, UserRole.DOCTOR) { uid -> set(db.collection(DOCTORS).document(uid), profile) }

    /**
     * Creates the Auth account, then writes `users/{uid}` and the role profile in one batch.
     * If the write fails the new Auth account is deleted, so the user can simply try again.
     */
    private suspend fun register(
        name: String,
        email: String,
        password: String,
        role: UserRole,
        addProfile: WriteBatch.(uid: String) -> Unit,
    ) {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user!!
        try {
            db.batch().apply {
                set(db.collection(USERS).document(user.uid), UserDoc(role = role.name, name = name, email = email))
                addProfile(user.uid)
            }.commit().await()
        } catch (e: Exception) {
            runCatching { user.delete().await() }
            auth.signOut()
            throw e
        }
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun signOut() = auth.signOut()

    private companion object {
        const val USERS = "users"
        const val PATIENTS = "patients"
        const val DOCTORS = "doctors"
    }
}
