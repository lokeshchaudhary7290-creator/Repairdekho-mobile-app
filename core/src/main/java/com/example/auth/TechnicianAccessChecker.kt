package com.example.auth

import android.util.Log
import com.example.data.remote.FirestoreTechnician
import com.example.data.remote.FirestoreTechnicianInvite
import com.example.data.repository.awaitTask
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

sealed interface TechnicianAccessState {
    data object Unauthenticated : TechnicianAccessState
    data object Verifying : TechnicianAccessState
    data class Authorized(
        val uid: String,
        val email: String,
        val technicianId: String,
        val technicianName: String,
        val isFleetLead: Boolean = false
    ) : TechnicianAccessState

    data class Denied(
        val email: String,
        val reason: String
    ) : TechnicianAccessState
}

object TechnicianAccessChecker {
    private const val TAG = "TechnicianAccessChecker"
    private const val TECHNICIANS_COLLECTION = "technicians"
    private const val TECHNICIAN_INVITES_COLLECTION = "technician_invites"

    suspend fun verifyTechnicianAccess(
        user: FirebaseUser?,
        firestore: FirebaseFirestore? = null,
        checkRemoteAdminDoc: suspend (String) -> Boolean = { uid ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            AdminAccessChecker.fetchRemoteAdminDocExists(db, uid)
        },
        fetchRemoteTechnician: suspend (String) -> FirestoreTechnician? = { uid ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            fetchRemoteTechnicianProfile(db, uid)
        },
        fetchRemoteInviteByEmail: suspend (String) -> FirestoreTechnicianInvite? = { emailLower ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            fetchRemoteTechnicianInviteByEmail(db, emailLower)
        },
        claimTechnicianFromInvite: suspend (String, String, FirestoreTechnicianInvite) -> FirestoreTechnician = { uid, emailLower, invite ->
            val db = requireNotNull(firestore) { "Firestore instance is unavailable" }
            createTechnicianProfileFromInvite(db, uid, emailLower, invite)
        },
        isEmailVerifiedProvider: suspend (FirebaseUser) -> Boolean = { firebaseUser ->
            checkEmailVerified(firebaseUser)
        }
    ): TechnicianAccessState {
        if (user == null) return TechnicianAccessState.Unauthenticated
        val email = user.email?.trim().orEmpty()
        val emailVerified = if (email.isNotBlank()) isEmailVerifiedProvider(user) else false
        return verifyTechnicianAccessByIdentity(
            uid = user.uid,
            email = email,
            emailVerified = emailVerified,
            checkRemoteAdminDoc = checkRemoteAdminDoc,
            fetchRemoteTechnician = fetchRemoteTechnician,
            fetchRemoteInviteByEmail = fetchRemoteInviteByEmail,
            claimTechnicianFromInvite = claimTechnicianFromInvite
        )
    }

    suspend fun verifyTechnicianAccessByIdentity(
        uid: String,
        email: String,
        emailVerified: Boolean,
        checkRemoteAdminDoc: suspend (String) -> Boolean,
        fetchRemoteTechnician: suspend (String) -> FirestoreTechnician?,
        fetchRemoteInviteByEmail: suspend (String) -> FirestoreTechnicianInvite?,
        claimTechnicianFromInvite: suspend (String, String, FirestoreTechnicianInvite) -> FirestoreTechnician
    ): TechnicianAccessState {
        val cleanEmail = email.trim()
        val emailLower = cleanEmail.lowercase()

        // 1. Strict Role Isolation: Admin Gmail accounts are NOT allowed in RepairDekho Tech.
        if (cleanEmail.equals(AdminAccessChecker.PRIMARY_ADMIN_EMAIL, ignoreCase = true)) {
            return TechnicianAccessState.Denied(
                email = cleanEmail.ifBlank { uid },
                reason = "Administrator Gmail accounts are restricted to RepairDekho Admin. Please sign in with a separate invited Technician Gmail account."
            )
        }
        val isAdminRoleDoc = try {
            checkRemoteAdminDoc(uid)
        } catch (e: Exception) {
            Log.w(TAG, "Admin doc isolation check error: ${e.message}")
            false
        }
        if (isAdminRoleDoc) {
            return TechnicianAccessState.Denied(
                email = cleanEmail.ifBlank { uid },
                reason = "Administrator Gmail accounts are restricted to RepairDekho Admin. Please sign in with a separate invited Technician Gmail account."
            )
        }

        // 2. Check /technicians/{uid} field technician record
        val remoteTech = try {
            fetchRemoteTechnician(uid)
        } catch (e: Exception) {
            Log.w(TAG, "Technician allowlist lookup error: ${e.message}")
            null
        }

        if (remoteTech != null) {
            if (!remoteTech.isActive) {
                return TechnicianAccessState.Denied(
                    email = cleanEmail.ifBlank { remoteTech.email },
                    reason = "Your field technician access has been deactivated by an administrator."
                )
            }
            if (emailLower.isBlank() || !emailVerified) {
                return TechnicianAccessState.Denied(
                    email = cleanEmail.ifBlank { uid },
                    reason = "Please sign in with a verified Gmail address to access RepairDekho Tech."
                )
            }
            val remoteEmail = remoteTech.email.trim()
            if (remoteEmail.isNotBlank() && !remoteEmail.equals(cleanEmail, ignoreCase = true)) {
                return TechnicianAccessState.Denied(
                    email = cleanEmail,
                    reason = "Signed-in Gmail does not match your registered technician profile email."
                )
            }
            return TechnicianAccessState.Authorized(
                uid = uid,
                email = cleanEmail.ifBlank { remoteEmail },
                technicianId = remoteTech.techId.ifBlank { uid },
                technicianName = remoteTech.name.ifBlank { "Field Technician" },
                isFleetLead = false
            )
        }

        // 3. First-time sign-in onboarding via Admin-created /technician_invites/{inviteId}
        if (emailLower.isBlank()) {
            return TechnicianAccessState.Denied(
                email = uid,
                reason = "This Google account has no email address. Ask your Admin to invite your Technician Gmail in RepairDekho Admin."
            )
        }

        if (!emailVerified) {
            return TechnicianAccessState.Denied(
                email = cleanEmail,
                reason = "Please verify this Gmail address before signing in to RepairDekho Tech."
            )
        }

        val invite = try {
            fetchRemoteInviteByEmail(emailLower)
        } catch (e: Exception) {
            Log.w(TAG, "Technician invite lookup error: ${e.message}")
            null
        }

        if (invite != null && invite.isActive) {
            return try {
                val claimed = claimTechnicianFromInvite(uid, emailLower, invite)
                TechnicianAccessState.Authorized(
                    uid = uid,
                    email = emailLower,
                    technicianId = claimed.techId.ifBlank { invite.techId },
                    technicianName = claimed.name.ifBlank { invite.name },
                    isFleetLead = false
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to claim technician invite: ${e.message}")
                TechnicianAccessState.Denied(
                    email = cleanEmail,
                    reason = "Could not activate your technician profile from Admin invite. Check your connection and try again."
                )
            }
        }

        return TechnicianAccessState.Denied(
            email = cleanEmail.ifBlank { uid },
            reason = if (invite != null && !invite.isActive) {
                "Your RepairDekho Tech invite is currently inactive. Ask your Admin to reactivate it in Fleet Management."
            } else {
                "This Google account is not invited as an active RepairDekho field technician. Ask your Admin to add this Gmail in RepairDekho Admin."
            }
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

    suspend fun fetchRemoteTechnicianProfile(
        firestore: FirebaseFirestore,
        uid: String
    ): FirestoreTechnician? {
        val snapshot = firestore.collection(TECHNICIANS_COLLECTION)
            .document(uid)
            .get(Source.SERVER)
            .awaitTask()
        if (!snapshot.exists()) return null
        return snapshot.toObject(FirestoreTechnician::class.java)
    }

    suspend fun fetchRemoteTechnicianInviteByEmail(
        firestore: FirebaseFirestore,
        emailLower: String
    ): FirestoreTechnicianInvite? {
        val cleanEmail = emailLower.trim().lowercase()
        if (cleanEmail.isBlank()) return null
        val snapshot = firestore.collection(TECHNICIAN_INVITES_COLLECTION)
            .whereEqualTo("emailLower", cleanEmail)
            .limit(1)
            .get(Source.SERVER)
            .awaitTask()
        val doc = snapshot.documents.firstOrNull() ?: return null
        return doc.toObject(FirestoreTechnicianInvite::class.java)?.copy(id = doc.id)
    }

    suspend fun createTechnicianProfileFromInvite(
        firestore: FirebaseFirestore,
        uid: String,
        emailLower: String,
        invite: FirestoreTechnicianInvite
    ): FirestoreTechnician {
        val cleanEmail = emailLower.trim().lowercase()
        val resolvedInviteId = invite.inviteId.ifBlank { invite.id }
        val resolvedTechId = invite.techId.ifBlank { uid }
        val resolvedName = invite.name.ifBlank { "Field Technician" }
        val resolvedPhone = invite.phone.ifBlank { "+91 98000 00000" }
        val resolvedSpecialty = invite.specialty.ifBlank { "Doorstep Repair Specialist" }
        val resolvedRating = invite.rating.coerceIn(0.0, 5.0)

        firestore.collection(TECHNICIANS_COLLECTION)
            .document(uid)
            .set(
                mapOf(
                    "uid" to uid,
                    "techId" to resolvedTechId,
                    "inviteId" to resolvedInviteId,
                    "name" to resolvedName,
                    "phone" to resolvedPhone,
                    "email" to cleanEmail,
                    "specialty" to resolvedSpecialty,
                    "rating" to resolvedRating,
                    "completedJobs" to 0L,
                    "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .awaitTask()

        return FirestoreTechnician(
            id = uid,
            uid = uid,
            techId = resolvedTechId,
            inviteId = resolvedInviteId,
            name = resolvedName,
            phone = resolvedPhone,
            email = cleanEmail,
            specialty = resolvedSpecialty,
            rating = resolvedRating,
            completedJobs = 0L,
            isActive = true
        )
    }
}
