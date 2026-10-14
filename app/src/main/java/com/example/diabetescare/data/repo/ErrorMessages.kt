package com.example.diabetescare.data.repo

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Turns Firebase exceptions into short messages a user can act on. Firestore's `snapshots()` flows
 * fail with a CancellationException wrapping the real error, so that is unwrapped first.
 */
fun Throwable.toUserMessage(): String {
    val cause = cause
    return if (this is CancellationException && cause != null) cause.messageFor() else messageFor()
}

/** The security rules refused the read or write (e.g. a doctor reading a patient who doesn't share). */
fun Throwable.isPermissionDenied(): Boolean {
    val cause = cause
    val e = if (this is CancellationException && cause != null) cause else this
    return e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
}

private fun Throwable.messageFor(): String = when (this) {
    is WrongRoleException ->
        "This account is registered as a ${actualRole.label}. Switch to ${actualRole.label.replaceFirstChar { it.uppercase() }} to sign in."
    is IncompleteAccountException -> "This account isn't fully set up. Please create the account again."
    is SlotTakenException -> "Someone just booked that time. Please choose another."
    is AssistantException -> message ?: "The assistant couldn’t answer. Please try again."
    is RequestQueuedException -> "You seem to be offline. Your request will be sent when you're back online; check Home later."
    is FirebaseAuthUserCollisionException -> "This email is already registered. Try signing in."
    is FirebaseAuthWeakPasswordException -> "Password is too weak. Use at least 6 characters."
    is FirebaseAuthInvalidUserException,
    is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
    is FirebaseNetworkException -> "No internet connection. Check your connection and try again."
    is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a moment and try again."
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "The database refused access. If this keeps happening, the app's security rules may need updating."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "No internet connection. Check your connection and try again."
        else -> "Couldn't reach the database. Please try again."
    }
    else -> "Something went wrong. Please try again."
}
