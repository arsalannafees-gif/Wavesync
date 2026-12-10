package com.example.auth

import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await

object EmailAuthHelper {

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    suspend fun signInWithEmail(
        email: String,
        password: String
    ): Result<FirebaseUser> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your password."))
        }
        return try {
            val authResult = Firebase.auth
                .signInWithEmailAndPassword(cleanEmail, password)
                .await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Unable to sign in. Please try again."))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseAuthError(e)))
        }
    }

    suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<FirebaseUser> {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        return try {
            val authResult = Firebase.auth
                .createUserWithEmailAndPassword(cleanEmail, password)
                .await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Account creation failed. Please try again."))
            if (cleanName.isNotEmpty()) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName.take(80))
                    .build()
                runCatching { user.updateProfile(profileUpdates).await() }
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseAuthError(e)))
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address to reset your password."))
        }
        return try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirebaseAuthError(e)))
        }
    }

    private fun mapFirebaseAuthError(e: Exception): String {
        val code = (e as? FirebaseAuthException)?.errorCode
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
            "ERROR_USER_NOT_FOUND" -> "No account found with that email address."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Try signing in instead."
            "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection."
            else -> e.localizedMessage ?: "Authentication failed. Please try again."
        }
    }
}
