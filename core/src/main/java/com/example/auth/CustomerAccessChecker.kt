package com.example.auth

import android.util.Log
import com.example.data.remote.FirestoreTechnician
import com.example.data.remote.FirestoreTechnicianInvite
import com.example.data.repository.awaitTask
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

sealed interface CustomerAccessState {
    data object Unauthenticated : CustomerAccessState
    data object Verifying : CustomerAccessState
    data class Authorized(
        val uid: String,
        val email: String
    ) : CustomerAccessState

    data class Denied(
        val email: String,
        val conflictingRole: String,
        val reason: String
    ) : CustomerAccessState
}

/**
 * Enforces strict Gmail isolation on RepairDekho Customer app:
 * Administrator and Technician Gmail accounts cannot sign in to the Customer APK.
 */
object CustomerAccessChecker {
    private const val TAG = "CustomerAccessChecker"

    suspend fun verifyCustomerAccess(
        user: FirebaseUser?,
        firestore: FirebaseFirestore? = null,
        checkRemoteAdminDoc: suspend (String) -> Boolean = { uid ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            AdminAccessChecker.fetchRemoteAdminDocExists(db, uid)
        },
        fetchRemoteTechnician: suspend (String) -> FirestoreTechnician? = { uid ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            TechnicianAccessChecker.fetchRemoteTechnicianProfile(db, uid)
        },
        fetchRemoteInviteByEmail: suspend (String) -> FirestoreTechnicianInvite? = { emailLower ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            TechnicianAccessChecker.fetchRemoteTechnicianInviteByEmail(db, emailLower)
        },
        isEmailVerifiedProvider: suspend (FirebaseUser) -> Boolean = { firebaseUser ->
            checkEmailVerified(firebaseUser)
        }
    ): CustomerAccessState {
        if (user == null) return CustomerAccessState.Unauthenticated
        val email = user.email?.trim().orEmpty()
        val emailLower = email.lowercase()
        val emailVerified = if (emailLower.isNotBlank()) isEmailVerifiedProvider(user) else false
        return verifyCustomerAccessByIdentity(
            uid = user.uid,
            email = email,
            emailVerified = emailVerified,
            checkRemoteAdminDoc = checkRemoteAdminDoc,
            fetchRemoteTechnician = fetchRemoteTechnician,
            fetchRemoteInviteByEmail = fetchRemoteInviteByEmail
        )
    }

    suspend fun verifyCustomerAccessByIdentity(
        uid: String,
        email: String,
        emailVerified: Boolean,
        checkRemoteAdminDoc: suspend (String) -> Boolean,
        fetchRemoteTechnician: suspend (String) -> FirestoreTechnician?,
        fetchRemoteInviteByEmail: suspend (String) -> FirestoreTechnicianInvite?
    ): CustomerAccessState {
        val cleanEmail = email.trim()
        val emailLower = cleanEmail.lowercase()

        // 1. Block Admin Gmail accounts from Customer app
        if (cleanEmail.equals(AdminAccessChecker.PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
            return CustomerAccessState.Denied(
                email = cleanEmail.ifBlank { uid },
                conflictingRole = "Administrator",
                reason = "Administrator Gmail accounts can only be used in RepairDekho Admin. Please sign in with a separate Customer Gmail account."
            )
        }

        val hasAdminDoc = try {
            checkRemoteAdminDoc(uid)
        } catch (e: Exception) {
            Log.w(TAG, "Customer admin-role check skipped on transient error: ${e.message}")
            false
        }
        if (hasAdminDoc) {
            return CustomerAccessState.Denied(
                email = cleanEmail.ifBlank { uid },
                conflictingRole = "Administrator",
                reason = "Administrator Gmail accounts can only be used in RepairDekho Admin. Please sign in with a separate Customer Gmail account."
            )
        }

        // 2. Block active Technician UID accounts
        val techDoc = try {
            fetchRemoteTechnician(uid)
        } catch (e: Exception) {
            Log.w(TAG, "Customer tech-doc check skipped on transient error: ${e.message}")
            null
        }
        if (techDoc != null && techDoc.isActive) {
            return CustomerAccessState.Denied(
                email = cleanEmail.ifBlank { uid },
                conflictingRole = "Field Technician",
                reason = "Technician Gmail accounts can only be used in RepairDekho Tech. Please sign in with a separate Customer Gmail account."
            )
        }

        // 3. Block verified Gmail accounts holding an active Technician invite
        if (emailLower.isNotBlank() && emailVerified) {
            val activeInvite = try {
                fetchRemoteInviteByEmail(emailLower)
            } catch (e: Exception) {
                Log.w(TAG, "Customer tech-invite check skipped on transient error: ${e.message}")
                null
            }
            if (activeInvite != null && activeInvite.isActive) {
                return CustomerAccessState.Denied(
                    email = cleanEmail,
                    conflictingRole = "Field Technician",
                    reason = "This Gmail is invited as a Field Technician for RepairDekho Tech. Please sign in with a separate Customer Gmail account."
                )
            }
        }

        return CustomerAccessState.Authorized(
            uid = uid,
            email = cleanEmail
        )
    }

    private suspend fun checkEmailVerified(user: FirebaseUser): Boolean {
        if (user.isEmailVerified) return true
        return try {
            user.reload().awaitTask()
            if (user.isEmailVerified) {
                true
            } else {
                val tokenResult = user.getIdToken(false).awaitTask()
                tokenResult.claims["email_verified"] as? Boolean == true
            }
        } catch (_: Exception) {
            user.isEmailVerified
        }
    }
}
