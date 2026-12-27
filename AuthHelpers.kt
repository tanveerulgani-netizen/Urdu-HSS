package com.example.auth

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val TEACHER_ID_MIN_LENGTH = 4
const val TEACHER_ID_MAX_LENGTH = 20
private const val TEACHER_EMAIL_DOMAIN = "@urduhss.local"
private val TEACHER_ID_REGEX = Regex("^[a-zA-Z0-9]{$TEACHER_ID_MIN_LENGTH,$TEACHER_ID_MAX_LENGTH}$")
private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Formats an authenticated Firebase email back into a clean Teacher ID for UI display.
 */
fun formatTeacherIdForDisplay(rawEmail: String): String {
    val trimmed = rawEmail.trim()
    return if (trimmed.endsWith(TEACHER_EMAIL_DOMAIN, ignoreCase = true)) {
        trimmed.substringBefore("@").uppercase()
    } else {
        trimmed
    }
}

/**
 * Extracts the trimmed, lowercased User ID used to look up `teacher_profiles/{userId}`
 * in Firestore (e.g. `tanveerulgani@urduhss.local` -> `tanveerulgani`).
 */
fun extractNormalizedUserId(rawEmail: String): String {
    val trimmed = rawEmail.trim().lowercase()
    return if (trimmed.contains("@")) {
        trimmed.substringBefore("@").trim()
    } else {
        trimmed
    }
}

/**
 * Signs in using either a Teacher ID (4–20 alphanumeric chars, e.g., 6-digit or 8-digit)
 * or a full email address. Teacher IDs are normalized (trimmed + lowercase) and mapped to
 * <id>@urduhss.local for Firebase Email/Password authentication.
 * No Firestore lookup is performed before sign-in, and public sign-up is disabled.
 */
suspend fun signInWithTeacherId(
    rawTeacherId: String,
    password: String,
): Result<FirebaseUser> {
    val normalized = rawTeacherId.trim().lowercase()
    val internalEmail = if (normalized.contains("@")) {
        if (!EMAIL_REGEX.matches(normalized)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address or Teacher ID."))
        }
        normalized
    } else {
        if (!TEACHER_ID_REGEX.matches(normalized)) {
            return Result.failure(
                IllegalArgumentException(
                    "Enter a valid Teacher ID ($TEACHER_ID_MIN_LENGTH–$TEACHER_ID_MAX_LENGTH letters/numbers) or a full email address."
                )
            )
        }
        "$normalized$TEACHER_EMAIL_DOMAIN"
    }

    if (password.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your password."))
    }

    return try {
        val result = Firebase.auth.signInWithEmailAndPassword(internalEmail, password).await()
        val user = result.user
            ?: return Result.failure(IllegalStateException("Sign-in succeeded without a user session."))
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthInvalidUserException) {
        Log.w("Auth", "Sign-in rejected (${e.errorCode}) for $internalEmail", e)
        Result.failure(Exception("Invalid Teacher ID/email or password. Contact your school administrator if you need access."))
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        Log.w("Auth", "Sign-in rejected (${e.errorCode}) for $internalEmail", e)
        Result.failure(Exception("Invalid Teacher ID/email or password. Contact your school administrator if you need access."))
    } catch (e: FirebaseNetworkException) {
        Log.w("Auth", "Sign-in failed: network error", e)
        Result.failure(Exception("Network error. Please check your internet connection and try again."))
    } catch (e: Exception) {
        Log.w("Auth", "Sign-in failed for $internalEmail: ${e.message}", e)
        Result.failure(Exception(e.localizedMessage ?: "Unable to sign in right now. Please try again."))
    }
}

/**
 * Signs out inside NonCancellable so auth listener teardown completes cleanly.
 */
fun signOutUser(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
            } finally {
                onSignOutComplete()
            }
        }
    }
}
