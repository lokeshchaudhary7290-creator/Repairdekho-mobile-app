package com.example.data.remote

import android.content.Context
import com.example.util.RepairRuntimeConfig
import java.security.MessageDigest
import com.example.data.local.entity.DiscountCodeEntity
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.model.BookingStatus
import com.example.data.model.CustomerReviewItem
import com.example.data.model.OfferItem
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.RepairBooking
import com.example.data.model.TechnicianItem
import com.example.data.model.WarrantyClaimItem
import com.example.data.model.WarrantyClaimStatus
import com.example.data.repository.awaitTask
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class RepairFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            RepairRuntimeConfig.firestoreDatabaseId.ifBlank {
                throw IllegalStateException("RepairRuntimeConfig.firestoreDatabaseId must be configured before constructing RepairFirestoreRepository(context).")
            }
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleListenerErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = auth.currentUser?.uid
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path, auth)
        }
        throw error
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        val targetId = userId.ifBlank { uid }
        val path = "users/$targetId"
        val source = db.collection("users").document(targetId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleListenerErrors(OperationType.GET, path, uid)
        source.collect { emit(it) }
    }

    suspend fun getUserProfile(userId: String): Result<FirestoreUserProfile?> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val targetId = userId.ifBlank { uid }
        val docRef = db.collection("users").document(targetId)
        return try {
            val snap = docRef.get().awaitTask()
            val profile = if (snap.exists()) {
                snap.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        phone: String,
        address: String,
        city: String,
        pincode: String,
        isOnboarded: Boolean,
        savedCartItemIds: List<String>
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().awaitTask()
            val safeName = displayName.trim().ifBlank { "Customer" }.take(80)
            val safeCity = city.trim().ifBlank { "Delhi NCR" }.take(60)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(120),
                    "phone" to phone.trim().take(25),
                    "address" to address.trim().take(300),
                    "city" to safeCity,
                    "pincode" to pincode.trim().take(10),
                    "isOnboarded" to isOnboarded,
                    "savedCartItemIds" to savedCartItemIds.take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitTask()
            } else {
                val updates = mapOf(
                    "displayName" to safeName,
                    "email" to email.trim().take(120),
                    "phone" to phone.trim().take(25),
                    "address" to address.trim().take(300),
                    "city" to safeCity,
                    "pincode" to pincode.trim().take(10),
                    "isOnboarded" to isOnboarded,
                    "savedCartItemIds" to savedCartItemIds.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    // --- BOOKINGS ---

    fun observeUserBookings(userId: String): Flow<List<FirestoreBooking>> = flow {
        val uid = requireUserId()
        val targetId = userId.ifBlank { uid }
        val path = "bookings"
        db.collection(path)
            .whereEqualTo("userId", targetId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreBooking::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeAllBookingsForAdmin(): Flow<List<FirestoreBooking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        db.collection(path)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreBooking::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeBookingById(bookingId: String): Flow<FirestoreBooking?> = flow {
        val uid = requireUserId()
        val path = "bookings/$bookingId"
        db.collection("bookings").document(bookingId)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(
                    FirestoreBooking::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleListenerErrors(OperationType.GET, path, uid)
            .collect { emit(it) }
    }

    suspend fun getBookingById(bookingId: String): Result<FirestoreBooking?> {
        return try {
            requireUserId()
            val docRef = db.collection("bookings").document(bookingId)
            val snap = docRef.get().awaitTask()
            val booking = if (snap.exists()) {
                snap.toObject(
                    FirestoreBooking::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "bookings/$bookingId", auth)
            Result.failure(e)
        }
    }

    suspend fun createBooking(booking: RepairBooking): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = booking.bookingId.trim().ifBlank { "RD-${10000 + secureRandom.nextInt(90000)}" }
        val docRef = db.collection("bookings").document(docId)
        val issuesSummary = if (booking.isInspectionOnly) {
            "Inspection Diagnostic"
        } else {
            booking.selectedIssues.joinToString(", ") { it.title }
                .ifBlank { booking.issuesSummary }
                .ifBlank { "Doorstep Repair Service" }
        }
        val payload = mapOf(
            "userId" to uid,
            "customerName" to booking.customerName.trim().ifBlank { "Customer" }.take(80),
            "customerPhone" to booking.customerPhone.trim().ifBlank { "+91 98765 43210" }.take(25),
            "alternatePhone" to booking.alternatePhone.trim().take(25),
            "address" to booking.address.trim().ifBlank { "Doorstep Service Address" }.take(300),
            "landmark" to booking.landmark.trim().take(120),
            "city" to booking.city.trim().ifBlank { "Delhi NCR" }.take(60),
            "deviceModelName" to booking.deviceModelName.trim().ifBlank { "Smartphone" }.take(100),
            "brandName" to booking.brandName.trim().ifBlank { "Device" }.take(60),
            "issuesSummary" to issuesSummary.take(500),
            "issuesDetails" to booking.issuesDetails.take(1000),
            "customerNote" to booking.customerNote.take(500),
            "scheduledDate" to booking.scheduledDate.trim().ifBlank { "Tomorrow" }.take(60),
            "timeSlot" to booking.timeSlot.trim().ifBlank { "2 PM - 4 PM" }.take(60),
            "status" to BookingStatus.SCHEDULED.displayName,
            "isInspectionOnly" to booking.isInspectionOnly,
            "totalAmount" to booking.totalAmount.coerceAtLeast(0).toLong(),
            "technicianName" to "Awaiting Assignment",
            "technicianPhone" to "",
            "technicianUid" to "",
            "technicianNotes" to "",
            "proofPhotoUris" to "",
            "paymentCollectionStatus" to booking.paymentCollectionStatus.ifBlank { PaymentCollectionStatus.PENDING.displayName },
            "completionOtp" to booking.completionOtp.ifBlank { (1000 + secureRandom.nextInt(9000)).toString() },
            "paymentMethod" to booking.paymentMethod.ifBlank { "Pay After Service" },
            "paymentReference" to booking.paymentReference.take(120),
            "completedAtMillis" to 0L,
            "warrantyMonths" to booking.warrantyMonths.coerceIn(0, 60).toLong(),
            "selectedAccessories" to booking.selectedAccessories
                .map { it.trim().take(120) }
                .filter { it.isNotBlank() }
                .take(30),
            "callCount" to 0L,
            "lastContactNote" to "",
            "rating" to 0L,
            "cancellationReason" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).awaitTask()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun rescheduleBooking(bookingId: String, newDate: String, newSlot: String): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "scheduledDate" to newDate.trim().take(60),
                    "timeSlot" to newSlot.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String, reason: String): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to BookingStatus.CANCELLED.displayName,
                    "cancellationReason" to reason.trim().ifBlank { "Cancelled by customer" }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun submitBookingRating(bookingId: String, rating: Int): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun appendBookingStatusHistory(
        bookingId: String,
        previousStatus: String,
        newStatus: String,
        statusNote: String,
        updatedBy: String,
        changedAtMillis: Long = System.currentTimeMillis(),
        ownerUserId: String = "",
        technicianUid: String = "",
        technicianName: String = ""
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanBookingId = bookingId.trim()
        if (cleanBookingId.isBlank()) {
            return Result.failure(IllegalArgumentException("bookingId cannot be blank"))
        }
        val bookingDocRef = db.collection("bookings").document(cleanBookingId)
        return try {
            val needsParentLookup = ownerUserId.isBlank()
            val parentSnapshot = if (needsParentLookup) bookingDocRef.get().awaitTask() else null
            val resolvedOwnerUid = ownerUserId.ifBlank {
                parentSnapshot?.getString("userId").orEmpty().ifBlank { uid }
            }
            val resolvedTechUid = technicianUid.ifBlank {
                parentSnapshot?.getString("technicianUid").orEmpty()
            }
            val resolvedTechName = technicianName.ifBlank {
                parentSnapshot?.getString("technicianName").orEmpty()
            }
            val safeStageSlug = newStatus.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "stage" }
            val docId = "sh_${changedAtMillis}_${safeStageSlug}".take(128)
            val historyDocRef = bookingDocRef.collection("status_history").document(docId)
            val payload = mapOf(
                "orderId" to cleanBookingId,
                "userId" to resolvedOwnerUid,
                "technicianUid" to resolvedTechUid.take(128),
                "technicianName" to resolvedTechName.take(80),
                "previousStatus" to previousStatus.trim().take(40),
                "newStatus" to newStatus.trim().take(40),
                "statusNote" to statusNote.trim().take(500),
                "updatedBy" to updatedBy.trim().ifBlank { "System" }.take(80),
                "changedAtMillis" to changedAtMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            historyDocRef.set(payload).awaitTask()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "${bookingDocRef.path}/status_history", auth)
            Result.failure(e)
        }
    }

    suspend fun fetchBookingStatusHistory(bookingId: String): Result<List<FirestoreOrderStatusHistory>> {
        val cleanBookingId = bookingId.trim()
        if (cleanBookingId.isBlank()) return Result.success(emptyList())
        val collectionRef = db.collection("bookings").document(cleanBookingId).collection("status_history")
        return try {
            requireUserId()
            val snap = collectionRef.get().awaitTask()
            val items = snap.toObjects(
                FirestoreOrderStatusHistory::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.changedAtMillis }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collectionRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun uploadBookingProofPhoto(
        bookingId: String,
        photoId: String,
        imageBase64: String,
        mimeType: String = "image/jpeg",
        capturedAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanBookingId = bookingId.trim()
        val cleanPhotoId = photoId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        if (cleanBookingId.isBlank() || cleanPhotoId.isBlank() || imageBase64.length < 16) {
            return Result.failure(IllegalArgumentException("Invalid proof photo payload"))
        }
        val bookingDocRef = db.collection("bookings").document(cleanBookingId)
        val photoDocRef = bookingDocRef.collection("proof_photos").document(cleanPhotoId)
        return try {
            val existingPhoto = photoDocRef.get().awaitTask()
            if (existingPhoto.exists()) {
                return Result.success(cleanPhotoId)
            }
            val parentSnap = bookingDocRef.get().awaitTask()
            val ownerUserId = parentSnap.getString("userId").orEmpty()
            if (ownerUserId.isBlank()) {
                return Result.failure(IllegalStateException("Parent booking $cleanBookingId missing userId"))
            }
            val techUid = parentSnap.getString("technicianUid").orEmpty().ifBlank { uid }
            val payload = mapOf(
                "photoId" to cleanPhotoId,
                "bookingId" to cleanBookingId,
                "userId" to ownerUserId,
                "technicianUid" to techUid.take(128),
                "mimeType" to mimeType,
                "imageBase64" to imageBase64.take(450_000),
                "capturedAtMillis" to capturedAtMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            photoDocRef.set(payload).awaitTask()
            Result.success(cleanPhotoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, photoDocRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun fetchBookingProofPhotos(bookingId: String): Result<List<FirestoreBookingProofPhoto>> {
        val cleanBookingId = bookingId.trim()
        if (cleanBookingId.isBlank()) return Result.success(emptyList())
        val collectionRef = db.collection("bookings").document(cleanBookingId).collection("proof_photos")
        return try {
            requireUserId()
            val snap = collectionRef.get().awaitTask()
            val items = snap.toObjects(
                FirestoreBookingProofPhoto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.capturedAtMillis }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collectionRef.path, auth)
            Result.failure(e)
        }
    }

    fun observeBookingsForTechnician(
        technicianUid: String,
        technicianName: String
    ): Flow<List<FirestoreBooking>> = flow {
        val uid = requireUserId()
        val targetUid = technicianUid.ifBlank { uid }
        val path = "bookings"
        val byUidFlow = db.collection(path)
            .whereEqualTo("technicianUid", targetUid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreBooking::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleListenerErrors(OperationType.LIST, path, uid)

        val mergedFlow = if (technicianName.isNotBlank()) {
            val byNameFlow = db.collection(path)
                .whereEqualTo("technicianName", technicianName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreBooking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .handleListenerErrors(OperationType.LIST, path, uid)

            combine(byUidFlow, byNameFlow) { byUid, byName ->
                (byUid + byName)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        } else {
            byUidFlow.map { list ->
                list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }

        mergedFlow.collect { emit(it) }
    }

    suspend fun adminUpdateBookingStatus(
        bookingId: String,
        status: BookingStatus,
        technicianName: String?,
        technicianPhone: String?,
        technicianUid: String? = null,
        completedAtMillis: Long? = null
    ): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status.displayName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (technicianName != null) updates["technicianName"] = technicianName.take(80)
            if (technicianPhone != null) updates["technicianPhone"] = technicianPhone.take(25)
            if (technicianUid != null) updates["technicianUid"] = technicianUid.take(128)
            if (completedAtMillis != null && completedAtMillis > 0L) updates["completedAtMillis"] = completedAtMillis
            docRef.update(updates).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun technicianUpdateJobProgress(
        bookingId: String,
        status: BookingStatus,
        technicianNotes: String,
        proofPhotoUris: String,
        paymentCollectionStatus: String,
        completedAtMillis: Long? = null,
        warrantyMonths: Int? = null
    ): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status.displayName,
                "technicianNotes" to technicianNotes.take(1000),
                "proofPhotoUris" to proofPhotoUris.take(2000),
                "paymentCollectionStatus" to paymentCollectionStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (completedAtMillis != null && completedAtMillis > 0L) {
                updates["completedAtMillis"] = completedAtMillis
            }
            if (warrantyMonths != null) {
                updates["warrantyMonths"] = warrantyMonths.coerceIn(0, 60).toLong()
            }
            docRef.update(updates).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertTechnicianProfile(
        uid: String,
        techId: String,
        name: String,
        phone: String,
        email: String,
        specialty: String,
        rating: Double = 4.8,
        completedJobs: Int = 0,
        isActive: Boolean = true,
        inviteId: String = ""
    ): Result<Unit> {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "tech_${System.currentTimeMillis()}" }
        val safeTechId = techId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim().ifBlank { safeUid }.take(64)
        val safeName = name.trim().let { if (it.length < 2) "Technician" else it }.take(80)
        val safePhone = phone.trim().let { if (it.length < 7) "+91 98000 00000" else it }.take(25)
        val safeSpecialty = specialty.trim().let { if (it.length < 2) "Doorstep Repair Specialist" else it }.take(120)
        val safeRating = rating.coerceIn(0.0, 5.0)
        val safeCompletedJobs = completedJobs.coerceIn(0, 1000000).toLong()
        val safeEmail = email.trim().lowercase().take(120)
        val safeInviteId = inviteId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim().take(128)
        val docRef = db.collection("technicians").document(safeUid)
        return try {
            requireUserId()
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "uid" to safeUid,
                    "techId" to safeTechId,
                    "name" to safeName,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "specialty" to safeSpecialty,
                    "rating" to safeRating,
                    "completedJobs" to safeCompletedJobs,
                    "isActive" to isActive,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeInviteId.isNotBlank()) {
                    payload["inviteId"] = safeInviteId
                }
                docRef.set(payload).awaitTask()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "techId" to safeTechId,
                    "name" to safeName,
                    "phone" to safePhone,
                    "email" to safeEmail,
                    "specialty" to safeSpecialty,
                    "rating" to safeRating,
                    "completedJobs" to safeCompletedJobs,
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeInviteId.isNotBlank()) {
                    updates["inviteId"] = safeInviteId
                }
                docRef.update(updates).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun upsertTechnicianInvite(
        techId: String,
        name: String,
        phone: String,
        email: String,
        specialty: String,
        rating: Double = 4.8,
        completedJobs: Int = 0,
        isActive: Boolean = true
    ): Result<String> {
        val cleanEmailLower = email.trim().lowercase().take(120)
        if (cleanEmailLower.length < 3 || !cleanEmailLower.contains("@")) {
            return Result.failure(IllegalArgumentException("Valid technician Gmail email is required"))
        }
        val inviteId = deterministicTechnicianInviteId(cleanEmailLower)
        val safeTechId = techId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").trim().ifBlank { inviteId }.take(64)
        val safeName = name.trim().let { if (it.length < 2) "Technician" else it }.take(80)
        val safePhone = phone.trim().let { if (it.length < 7) "+91 98000 00000" else it }.take(25)
        val safeSpecialty = specialty.trim().let { if (it.length < 2) "Doorstep Repair Specialist" else it }.take(120)
        val safeRating = rating.coerceIn(0.0, 5.0)
        val safeCompletedJobs = completedJobs.coerceIn(0, 1000000).toLong()
        val docRef = db.collection("technician_invites").document(inviteId)
        return try {
            requireUserId()
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "inviteId" to inviteId,
                        "techId" to safeTechId,
                        "emailLower" to cleanEmailLower,
                        "name" to safeName,
                        "phone" to safePhone,
                        "specialty" to safeSpecialty,
                        "rating" to safeRating,
                        "completedJobs" to safeCompletedJobs,
                        "isActive" to isActive,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                docRef.update(
                    mapOf(
                        "techId" to safeTechId,
                        "emailLower" to cleanEmailLower,
                        "name" to safeName,
                        "phone" to safePhone,
                        "specialty" to safeSpecialty,
                        "rating" to safeRating,
                        "completedJobs" to safeCompletedJobs,
                        "isActive" to isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(inviteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun syncClaimedTechnicianDocs(
        techId: String,
        email: String,
        name: String,
        phone: String,
        specialty: String,
        rating: Double,
        completedJobs: Int,
        isActive: Boolean
    ): Result<Unit> {
        val cleanEmailLower = email.trim().lowercase()
        return try {
            requireUserId()
            val allDocs = db.collection("technicians").get().awaitTask()
            val matching = allDocs.documents.filter { doc ->
                val docTechId = doc.getString("techId").orEmpty()
                val docEmail = doc.getString("email").orEmpty().trim().lowercase()
                (techId.isNotBlank() && docTechId == techId) ||
                    (cleanEmailLower.isNotBlank() && docEmail == cleanEmailLower)
            }
            matching.forEach { doc ->
                upsertTechnicianProfile(
                    uid = doc.id,
                    techId = techId.ifBlank { doc.getString("techId").orEmpty() },
                    name = name,
                    phone = phone,
                    email = cleanEmailLower,
                    specialty = specialty,
                    rating = rating,
                    completedJobs = completedJobs,
                    isActive = isActive
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "technicians", auth)
            Result.failure(e)
        }
    }

    fun observeAllTechnicians(): Flow<List<TechnicianItem>> = flow {
        val uid = requireUserId()
        val path = "technicians"
        db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        FirestoreTechnician::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    val resolvedUid = dto.uid.ifBlank { doc.id }
                    val resolvedTechId = dto.techId.ifBlank { resolvedUid }
                    TechnicianItem(
                        id = resolvedTechId,
                        name = dto.name.ifBlank { "Technician" },
                        phone = dto.phone,
                        rating = dto.rating.toFloat(),
                        specialty = dto.specialty.ifBlank { "Doorstep Repair Specialist" },
                        completedJobs = dto.completedJobs.toInt(),
                        uid = resolvedUid,
                        email = dto.email,
                        isActive = dto.isActive
                    )
                }.sortedBy { it.name.lowercase() }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeAllTechnicianInvites(): Flow<List<FirestoreTechnicianInvite>> = flow {
        val uid = requireUserId()
        val path = "technician_invites"
        db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreTechnicianInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.copy(id = doc.id)
                }.sortedBy { it.name.lowercase() }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun deleteTechnician(uid: String): Result<Unit> {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return Result.failure(IllegalArgumentException("Technician UID is blank"))
        val docRef = db.collection("technicians").document(cleanUid)
        return try {
            requireUserId()
            docRef.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteTechnicianInviteByEmailOrId(
        email: String,
        techId: String = "",
        uid: String = ""
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        return try {
            requireUserId()
            if (cleanEmail.isNotBlank() && cleanEmail.contains("@")) {
                val inviteId = deterministicTechnicianInviteId(cleanEmail)
                db.collection("technician_invites").document(inviteId).delete().awaitTask()
            }
            if (uid.isNotBlank() && !uid.startsWith("t_")) {
                db.collection("technicians").document(uid).delete().awaitTask()
            }
            if (techId.isNotBlank() || cleanEmail.isNotBlank()) {
                val allClaimed = db.collection("technicians").get().awaitTask()
                allClaimed.documents.forEach { doc ->
                    val dTechId = doc.getString("techId").orEmpty()
                    val dEmail = doc.getString("email").orEmpty().trim().lowercase()
                    if ((techId.isNotBlank() && dTechId == techId) ||
                        (cleanEmail.isNotBlank() && dEmail == cleanEmail)
                    ) {
                        doc.reference.delete().awaitTask()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "technician_invites", auth)
            Result.failure(e)
        }
    }

    companion object {
        private val secureRandom = java.security.SecureRandom()

        fun deterministicTechnicianInviteId(email: String): String {
            val clean = email.trim().lowercase()
            val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }.take(40)
            return "inv_$hex"
        }
    }

    suspend fun adminLogContact(bookingId: String, newCallCount: Int, note: String): Result<Unit> {
        val docRef = db.collection("bookings").document(bookingId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "callCount" to newCallCount.coerceAtLeast(0).toLong(),
                    "lastContactNote" to note.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    // --- REVIEWS ---

    fun observeVerifiedReviews(): Flow<List<FirestoreReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        db.collection(path)
            .whereEqualTo("isVerifiedDoorstep", true)
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreReview::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun createReview(review: CustomerReviewItem): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = review.id.trim().ifBlank { "rev_${System.currentTimeMillis()}_${secureRandom.nextInt(9000) + 1000}" }
        val docRef = db.collection("reviews").document(docId)
        val payload = mapOf(
            "userId" to uid,
            "customerName" to review.customerName.trim().ifBlank { "Verified Customer" }.take(80),
            "location" to review.location.trim().ifBlank { "Delhi NCR" }.take(100),
            "deviceModelId" to review.deviceModelId.trim().ifBlank { "general_device" }.take(80),
            "deviceModelName" to review.deviceModelName.trim().ifBlank { "Smartphone" }.take(100),
            "brandId" to review.brandId.trim().ifBlank { "other" }.take(60),
            "serviceId" to review.serviceId.trim().ifBlank { "issue_other" }.take(80),
            "serviceTitle" to review.serviceTitle.trim().ifBlank { "Doorstep Repair" }.take(120),
            "rating" to review.rating.coerceIn(1, 5).toLong(),
            "reviewText" to review.reviewText.trim().take(1000),
            "dateText" to review.dateText.trim().ifBlank { "Just now" }.take(40),
            "isVerifiedDoorstep" to true,
            "turnaroundMinutes" to review.turnaroundMinutes.coerceIn(5, 1440).toLong(),
            "helpfulCount" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).awaitTask()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun upvoteReviewHelpful(reviewId: String): Result<Unit> {
        val docRef = db.collection("reviews").document(reviewId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "helpfulCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(reviewId: String): Result<Unit> {
        val docRef = db.collection("reviews").document(reviewId)
        return try {
            requireUserId()
            docRef.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            Result.failure(e)
        }
    }

    // --- SERVICEABLE AREAS & DISCOUNT CODES ---

    fun observeActiveServiceableAreas(): Flow<List<ServiceableAreaEntity>> = flow {
        val uid = requireUserId()
        val path = "serviceable_areas"
        db.collection(path)
            .whereEqualTo("isActive", true)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        FirestoreServiceableArea::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    ServiceableAreaEntity(
                        pincode = dto.pincode.ifBlank { doc.id },
                        areaName = dto.areaName,
                        city = dto.city,
                        isActive = dto.isActive,
                        minOrderValue = dto.minOrderValue.toInt()
                    )
                }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun upsertServiceableArea(area: ServiceableAreaEntity): Result<Unit> {
        val docRef = db.collection("serviceable_areas").document(area.pincode)
        return try {
            requireUserId()
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "pincode" to area.pincode,
                        "areaName" to area.areaName.take(100),
                        "city" to area.city.take(60),
                        "isActive" to area.isActive,
                        "minOrderValue" to area.minOrderValue.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                docRef.update(
                    mapOf(
                        "areaName" to area.areaName.take(100),
                        "city" to area.city.take(60),
                        "isActive" to area.isActive,
                        "minOrderValue" to area.minOrderValue.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteServiceableArea(pincode: String): Result<Unit> {
        val docRef = db.collection("serviceable_areas").document(pincode)
        return try {
            requireUserId()
            docRef.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            Result.failure(e)
        }
    }

    fun observeActiveDiscountCodes(): Flow<List<OfferItem>> = flow {
        val uid = requireUserId()
        val path = "discount_codes"
        db.collection(path)
            .whereEqualTo("isActive", true)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val dto = doc.toObject(
                        FirestoreDiscountCode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@mapNotNull null
                    val code = dto.code.ifBlank { doc.id }
                    OfferItem(
                        id = "off_${code.lowercase()}",
                        title = dto.title,
                        description = dto.description,
                        couponCode = code,
                        discountText = if (dto.discountType == "PERCENTAGE") "${dto.discountAmount}% OFF" else "₹${dto.discountAmount} OFF",
                        discountAmount = dto.discountAmount.toInt(),
                        minOrderValue = dto.minOrderValue.toInt(),
                        isActive = dto.isActive
                    )
                }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun upsertDiscountCode(entity: DiscountCodeEntity): Result<Unit> {
        val docRef = db.collection("discount_codes").document(entity.code)
        return try {
            requireUserId()
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "code" to entity.code.take(32),
                        "title" to entity.title.take(100),
                        "description" to entity.description.take(300),
                        "discountAmount" to entity.discountAmount.toLong(),
                        "discountType" to entity.discountType,
                        "minOrderValue" to entity.minOrderValue.toLong(),
                        "isActive" to entity.isActive,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                docRef.update(
                    mapOf(
                        "title" to entity.title.take(100),
                        "description" to entity.description.take(300),
                        "discountAmount" to entity.discountAmount.toLong(),
                        "discountType" to entity.discountType,
                        "minOrderValue" to entity.minOrderValue.toLong(),
                        "isActive" to entity.isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteDiscountCode(code: String): Result<Unit> {
        val docRef = db.collection("discount_codes").document(code)
        return try {
            requireUserId()
            docRef.delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path, auth)
            Result.failure(e)
        }
    }

    // --- WARRANTY CLAIMS ---

    fun observeUserWarrantyClaims(userId: String): Flow<List<WarrantyClaimItem>> = flow {
        val uid = requireUserId()
        val targetId = userId.ifBlank { uid }
        val path = "warranty_claims"
        db.collection(path)
            .whereEqualTo("userId", targetId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreWarrantyClaim::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { dto -> dto.toDomain() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeAllWarrantyClaimsForAdmin(): Flow<List<WarrantyClaimItem>> = flow {
        val uid = requireUserId()
        val path = "warranty_claims"
        db.collection(path)
            .limit(200)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreWarrantyClaim::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { dto -> dto.toDomain() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .handleListenerErrors(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun submitWarrantyClaim(claim: WarrantyClaimItem): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = claim.claimId.trim().ifBlank { "WC-${10000 + secureRandom.nextInt(90000)}" }
        val docRef = db.collection("warranty_claims").document(docId)
        val payload = mapOf(
            "claimId" to docId,
            "bookingId" to claim.bookingId.trim(),
            "userId" to uid,
            "customerName" to claim.customerName.trim().ifBlank { "Customer" }.take(80),
            "customerPhone" to claim.customerPhone.trim().ifBlank { "+91 98765 43210" }.take(25),
            "deviceModelName" to claim.deviceModelName.trim().ifBlank { "Smartphone" }.take(100),
            "brandName" to claim.brandName.trim().ifBlank { "Device" }.take(60),
            "issueDescription" to claim.issueDescription.trim().take(1000),
            "status" to WarrantyClaimStatus.SUBMITTED.displayName,
            "resolutionNotes" to "",
            "createdAtMillis" to claim.createdAtMillis,
            "updatedAtMillis" to claim.updatedAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).awaitTask()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateWarrantyClaim(
        claimId: String,
        newStatus: WarrantyClaimStatus,
        resolutionNotes: String
    ): Result<Unit> {
        val docRef = db.collection("warranty_claims").document(claimId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "status" to newStatus.displayName,
                    "resolutionNotes" to resolutionNotes.trim().take(1000),
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path, auth)
            Result.failure(e)
        }
    }

    private fun FirestoreWarrantyClaim.toDomain(): WarrantyClaimItem {
        val resolvedClaimId = claimId.ifBlank { id }
        val resolvedCreated = if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis())
        val resolvedUpdated = if (updatedAtMillis > 0L) updatedAtMillis else (updatedAt?.toDate()?.time ?: resolvedCreated)
        return WarrantyClaimItem(
            claimId = resolvedClaimId,
            bookingId = bookingId,
            userId = userId,
            customerName = customerName,
            customerPhone = customerPhone,
            deviceModelName = deviceModelName,
            brandName = brandName,
            issueDescription = issueDescription,
            status = WarrantyClaimStatus.fromDisplayName(status),
            resolutionNotes = resolutionNotes,
            createdAtMillis = resolvedCreated,
            updatedAtMillis = resolvedUpdated
        )
    }
}
