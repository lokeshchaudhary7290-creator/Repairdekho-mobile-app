package com.example.auth

import android.util.Log
import com.example.data.repository.awaitTask
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

sealed interface AdminAccessState {
    data object Unauthenticated : AdminAccessState
    data object Verifying : AdminAccessState
    data class Authorized(
        val uid: String,
        val email: String,
        val roleSource: String
    ) : AdminAccessState

    data class Denied(
        val email: String,
        val reason: String
    ) : AdminAccessState
}

object AdminAccessChecker {
    private const val TAG = "AdminAccessChecker"
    const val PRIMARY_ADMIN_EMAIL = "NishantJaat58@gmail.com"
    private const val ADMINS_COLLECTION = "admins"

    fun isPrimaryVerifiedAdminEmail(user: FirebaseUser?, claimEmailVerified: Boolean = false): Boolean {
        if (user == null) return false
        val normalizedEmail = user.email?.trim().orEmpty()
        return normalizedEmail.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) &&
            (user.isEmailVerified || claimEmailVerified)
    }

    suspend fun verifyAdminAccess(
        user: FirebaseUser?,
        firestore: FirebaseFirestore? = null,
        checkRemoteAdminDoc: suspend (String) -> Boolean = { uid ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            fetchRemoteAdminDocExists(db, uid)
        }
    ): AdminAccessState {
        if (user == null) return AdminAccessState.Unauthenticated

        val email = user.email?.trim().orEmpty()
        val claimVerified = if (email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
            try {
                user.reload().awaitTask()
                val tokenResult = user.getIdToken(false).awaitTask()
                tokenResult.claims["email_verified"] as? Boolean == true
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }

        if (isPrimaryVerifiedAdminEmail(user, claimEmailVerified = claimVerified)) {
            return AdminAccessState.Authorized(
                uid = user.uid,
                email = email,
                roleSource = "Verified Primary Admin"
            )
        }

        return try {
            val isListedAdmin = checkRemoteAdminDoc(user.uid)
            if (isListedAdmin) {
                AdminAccessState.Authorized(
                    uid = user.uid,
                    email = email,
                    roleSource = "Firestore Admin Role"
                )
            } else {
                Log.w(TAG, "Admin access denied: account is not authorized")
                AdminAccessState.Denied(
                    email = email.ifBlank { user.uid },
                    reason = "This Google account does not have RepairDekho administrator permissions."
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Admin privilege verification failed (fail-closed): ${e.message}", e)
            AdminAccessState.Denied(
                email = email.ifBlank { user.uid },
                reason = "Unable to verify administrator privileges with the server. Check your connection or switch to an authorized admin account."
            )
        }
    }

    suspend fun fetchRemoteAdminDocExists(
        firestore: FirebaseFirestore,
        uid: String
    ): Boolean {
        val snapshot = firestore.collection(ADMINS_COLLECTION)
            .document(uid)
            .get(Source.SERVER)
            .awaitTask()
        if (!snapshot.exists()) return false
        val isActive = snapshot.getBoolean("isActive")
        return isActive != false
    }
}
