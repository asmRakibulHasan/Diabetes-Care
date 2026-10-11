package com.example.diabetescare.data.repo

import com.example.diabetescare.data.model.DoctorProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DoctorRepository(private val db: FirebaseFirestore) {

    /** Every doctor, by name. The list is small, so search and filters run in memory. */
    fun observeDoctors(): Flow<List<DoctorProfile>> =
        db.collection("doctors").snapshots().map { snap ->
            snap.toObjects(DoctorProfile::class.java).sortedBy { it.name.removePrefix("Dr. ").lowercase() }
        }
}
