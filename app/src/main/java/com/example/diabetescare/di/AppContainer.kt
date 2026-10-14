package com.example.diabetescare.di

import android.content.Context
import com.example.diabetescare.BuildConfig
import com.example.diabetescare.data.repo.AppointmentRepository
import com.example.diabetescare.data.repo.AssistantRepository
import com.example.diabetescare.data.repo.AuthRepository
import com.example.diabetescare.data.repo.DemoDataSeeder
import com.example.diabetescare.data.repo.DoctorRepository
import com.example.diabetescare.data.repo.PatientRepository
import com.example.diabetescare.reminders.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/** Creates shared dependencies once for the whole app. */
class AppContainer(context: Context) {
    val authRepository by lazy { AuthRepository(Firebase.auth, Firebase.firestore) }
    val patientRepository by lazy { PatientRepository(Firebase.firestore) }
    val doctorRepository by lazy { DoctorRepository(Firebase.firestore) }
    val appointmentRepository by lazy { AppointmentRepository(Firebase.firestore) }
    val demoDataSeeder by lazy { DemoDataSeeder(Firebase.firestore) }
    val assistantRepository by lazy {
        AssistantRepository(BuildConfig.CHAT_BASE_URL, BuildConfig.CHAT_MODEL, BuildConfig.CHAT_API_KEY)
    }
    val reminderScheduler by lazy { ReminderScheduler(context.applicationContext) }
}
