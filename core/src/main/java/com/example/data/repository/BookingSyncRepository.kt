package com.example.data.repository

import com.example.data.local.dao.BookingDao
import com.example.data.local.entity.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.PaymentMethodOption
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import com.example.data.remote.FirestoreBooking
import com.example.data.remote.RepairFirestoreRepository
import com.example.util.RepairWarrantyHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

sealed class BookingDetailSyncState {
    data object Loading : BookingDetailSyncState()

    data class Ready(
        val booking: RepairBooking,
        val isLiveFromFirestore: Boolean,
        val lastSyncedAtMillis: Long,
        val syncBannerMessage: String? = null
    ) : BookingDetailSyncState()

    data class Error(
        val message: String,
        val cachedBooking: RepairBooking? = null
    ) : BookingDetailSyncState()
}

data class OfflineSyncReport(
    val attemptedCount: Int,
    val syncedCount: Int,
    val failedCount: Int,
    val syncedBookingIds: List<String> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val message: String
)

/**
 * Offline-first synchronization layer between Firestore `bookings` and local Room `repair_bookings`.
 * Preserves booked repair services, selected accessories, customer notes, fault details,
 * and technician workflow fields for offline field access.
 */
class BookingSyncRepository(
    private val bookingDao: BookingDao? = null,
    private val firestoreRepo: RepairFirestoreRepository? = null,
    private val resolveIssues: (
        issuesSummary: String,
        isInspectionOnly: Boolean,
        totalAmount: Int,
        warrantyMonths: Int
    ) -> List<RepairIssueItem> = { _, _, _, _ -> emptyList() }
) {

    fun mapFirestoreToDomain(
        dto: FirestoreBooking,
        syncedAtMillis: Long = System.currentTimeMillis()
    ): RepairBooking {
        val matchingIssues = resolveIssues(
            dto.issuesSummary,
            dto.isInspectionOnly,
            dto.totalAmount.toInt(),
            dto.warrantyMonths.toInt()
        )
        val epochMs = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val resolvedWarranty = if (dto.isInspectionOnly) 0
        else dto.warrantyMonths.toInt().takeIf { it > 0 }
            ?: RepairWarrantyHelper.inferWarrantyMonths(false, matchingIssues)

        val resolvedAccessories = dto.selectedAccessories
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty {
                extractAccessoriesFromLegacyText(
                    issuesDetails = dto.issuesDetails,
                    customerNote = dto.customerNote
                )
            }

        return RepairBooking(
            bookingId = dto.id,
            customerName = dto.customerName,
            customerPhone = dto.customerPhone,
            alternatePhone = dto.alternatePhone,
            address = dto.address,
            landmark = dto.landmark,
            city = dto.city,
            deviceModelName = dto.deviceModelName,
            brandName = dto.brandName,
            selectedIssues = matchingIssues,
            issuesSummary = dto.issuesSummary,
            issuesDetails = dto.issuesDetails,
            customerNote = dto.customerNote,
            scheduledDate = dto.scheduledDate,
            timeSlot = dto.timeSlot,
            status = BookingStatus.fromDisplayName(dto.status),
            isInspectionOnly = dto.isInspectionOnly,
            totalAmount = dto.totalAmount.toInt(),
            technicianName = dto.technicianName,
            technicianPhone = dto.technicianPhone,
            callCount = dto.callCount.toInt(),
            lastContactNote = dto.lastContactNote,
            rating = dto.rating.toInt(),
            cancellationReason = dto.cancellationReason.ifBlank { null },
            bookingTimestamp = epochMs,
            technicianUid = dto.technicianUid,
            technicianNotes = dto.technicianNotes,
            proofPhotoUris = parseProofPhotoUris(dto.proofPhotoUris),
            paymentCollectionStatus = dto.paymentCollectionStatus.ifBlank { PaymentCollectionStatus.PENDING.displayName },
            completionOtp = dto.completionOtp,
            paymentMethod = dto.paymentMethod.ifBlank { PaymentMethodOption.PAY_AFTER_SERVICE.displayName },
            paymentReference = dto.paymentReference,
            completedAtMillis = dto.completedAtMillis,
            warrantyMonths = resolvedWarranty,
            selectedAccessories = resolvedAccessories,
            lastSyncedAtMillis = syncedAtMillis,
            hasPendingOfflineSync = false,
            lastLocalModifiedAtMillis = 0L
        )
    }

    fun mapDomainToEntity(booking: RepairBooking): BookingEntity {
        val computedSummary = if (booking.isInspectionOnly) {
            "Inspection Diagnostic"
        } else {
            booking.issuesSummary
                .ifBlank { booking.selectedIssues.joinToString(", ") { it.title } }
                .ifBlank {
                    if (booking.selectedAccessories.isNotEmpty()) "Genuine Accessories Order"
                    else "Doorstep Repair"
                }
        }
        val normalizedAccessories = booking.selectedAccessories
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty {
                extractAccessoriesFromLegacyText(
                    issuesDetails = booking.issuesDetails,
                    customerNote = booking.customerNote
                )
            }

        return BookingEntity(
            bookingId = booking.bookingId,
            customerName = booking.customerName,
            customerPhone = booking.customerPhone,
            alternatePhone = booking.alternatePhone,
            address = booking.address,
            landmark = booking.landmark,
            city = booking.city,
            deviceModelName = booking.deviceModelName,
            brandName = booking.brandName,
            issuesSummary = computedSummary,
            issuesDetails = booking.issuesDetails,
            customerNote = booking.customerNote,
            scheduledDate = booking.scheduledDate,
            timeSlot = booking.timeSlot,
            status = booking.status.displayName,
            isInspectionOnly = booking.isInspectionOnly,
            totalAmount = booking.totalAmount,
            technicianName = booking.technicianName,
            technicianPhone = booking.technicianPhone,
            callCount = booking.callCount,
            lastContactNote = booking.lastContactNote,
            rating = booking.rating,
            cancellationReason = booking.cancellationReason ?: "",
            bookingTimestamp = booking.bookingTimestamp,
            technicianUid = booking.technicianUid,
            technicianNotes = booking.technicianNotes,
            proofPhotoUris = booking.proofPhotoUris.joinToString(","),
            paymentCollectionStatus = booking.paymentCollectionStatus,
            completionOtp = booking.completionOtp,
            paymentMethod = booking.paymentMethod,
            paymentReference = booking.paymentReference,
            completedAtMillis = booking.completedAtMillis,
            warrantyMonths = booking.warrantyMonths,
            selectedAccessories = encodeAccessories(normalizedAccessories),
            lastSyncedAtMillis = booking.lastSyncedAtMillis,
            hasPendingOfflineSync = booking.hasPendingOfflineSync,
            lastLocalModifiedAtMillis = booking.lastLocalModifiedAtMillis
        )
    }

    fun mapEntityToDomain(entity: BookingEntity): RepairBooking {
        val matchingIssues = resolveIssues(
            entity.issuesSummary,
            entity.isInspectionOnly,
            entity.totalAmount,
            entity.warrantyMonths
        )
        val resolvedWarranty = if (entity.isInspectionOnly) 0
        else entity.warrantyMonths.takeIf { it > 0 }
            ?: RepairWarrantyHelper.inferWarrantyMonths(false, matchingIssues)

        val resolvedAccessories = decodeAccessories(entity.selectedAccessories)
            .ifEmpty {
                extractAccessoriesFromLegacyText(
                    issuesDetails = entity.issuesDetails,
                    customerNote = entity.customerNote
                )
            }

        return RepairBooking(
            bookingId = entity.bookingId,
            customerName = entity.customerName,
            customerPhone = entity.customerPhone,
            alternatePhone = entity.alternatePhone,
            address = entity.address,
            landmark = entity.landmark,
            city = entity.city,
            deviceModelName = entity.deviceModelName,
            brandName = entity.brandName,
            selectedIssues = matchingIssues,
            issuesSummary = entity.issuesSummary,
            issuesDetails = entity.issuesDetails,
            customerNote = entity.customerNote,
            scheduledDate = entity.scheduledDate,
            timeSlot = entity.timeSlot,
            status = BookingStatus.fromDisplayName(entity.status),
            isInspectionOnly = entity.isInspectionOnly,
            totalAmount = entity.totalAmount,
            technicianName = entity.technicianName,
            technicianPhone = entity.technicianPhone,
            callCount = entity.callCount,
            lastContactNote = entity.lastContactNote,
            rating = entity.rating,
            cancellationReason = entity.cancellationReason.ifBlank { null },
            bookingTimestamp = entity.bookingTimestamp,
            technicianUid = entity.technicianUid,
            technicianNotes = entity.technicianNotes,
            proofPhotoUris = parseProofPhotoUris(entity.proofPhotoUris),
            paymentCollectionStatus = entity.paymentCollectionStatus.ifBlank { PaymentCollectionStatus.PENDING.displayName },
            completionOtp = entity.completionOtp,
            paymentMethod = entity.paymentMethod.ifBlank { PaymentMethodOption.PAY_AFTER_SERVICE.displayName },
            paymentReference = entity.paymentReference,
            completedAtMillis = entity.completedAtMillis,
            warrantyMonths = resolvedWarranty,
            selectedAccessories = resolvedAccessories,
            lastSyncedAtMillis = entity.lastSyncedAtMillis,
            hasPendingOfflineSync = entity.hasPendingOfflineSync,
            lastLocalModifiedAtMillis = entity.lastLocalModifiedAtMillis
        )
    }

    fun preservePendingOfflineChanges(
        remoteBooking: RepairBooking,
        localPending: RepairBooking?
    ): RepairBooking {
        if (localPending == null || !localPending.hasPendingOfflineSync) return remoteBooking
        return remoteBooking.copy(
            status = localPending.status,
            technicianNotes = localPending.technicianNotes,
            proofPhotoUris = localPending.proofPhotoUris,
            paymentCollectionStatus = localPending.paymentCollectionStatus,
            completedAtMillis = localPending.completedAtMillis,
            warrantyMonths = localPending.warrantyMonths,
            hasPendingOfflineSync = true,
            lastLocalModifiedAtMillis = localPending.lastLocalModifiedAtMillis
        )
    }

    suspend fun persistBookingsToRoom(bookings: List<RepairBooking>) {
        val dao = bookingDao ?: return
        if (bookings.isEmpty()) return
        val pendingById = dao.getPendingOfflineSyncBookings().associateBy { it.bookingId }
        val mergedEntities = bookings.map { booking ->
            val existingPending = pendingById[booking.bookingId]?.let { mapEntityToDomain(it) }
            val safeBooking = preservePendingOfflineChanges(booking, existingPending)
            mapDomainToEntity(safeBooking)
        }
        dao.insertBookings(mergedEntities)
    }

    suspend fun persistRemoteBookingToRoom(
        dto: FirestoreBooking,
        syncedAtMillis: Long = System.currentTimeMillis()
    ): RepairBooking {
        val mapped = mapFirestoreToDomain(dto, syncedAtMillis = syncedAtMillis)
        val existingPending = bookingDao?.getBookingByIdSync(mapped.bookingId)
            ?.takeIf { it.hasPendingOfflineSync }
            ?.let { mapEntityToDomain(it) }
        val merged = preservePendingOfflineChanges(mapped, existingPending)
        bookingDao?.insertBooking(mapDomainToEntity(merged))
        return merged
    }

    suspend fun syncPendingOfflineUpdates(
        inMemoryPendingFallback: List<RepairBooking> = emptyList()
    ): Result<OfflineSyncReport> {
        val daoPending = bookingDao?.getPendingOfflineSyncBookings()?.map { mapEntityToDomain(it) }.orEmpty()
        val pendingList = (daoPending + inMemoryPendingFallback.filter { it.hasPendingOfflineSync })
            .distinctBy { it.bookingId }
        if (pendingList.isEmpty()) {
            return Result.success(
                OfflineSyncReport(
                    attemptedCount = 0,
                    syncedCount = 0,
                    failedCount = 0,
                    syncedBookingIds = emptyList(),
                    message = "All job updates are already synced with Firestore (0 pending)."
                )
            )
        }

        val repo = firestoreRepo
            ?: return Result.failure(
                IllegalStateException("${pendingList.size} pending offline update(s) queued — Firestore connection unavailable.")
            )

        var syncedCount = 0
        var failedCount = 0
        val syncedIds = mutableListOf<String>()
        var lastError: Throwable? = null

        pendingList.forEach { pending ->
            val res = repo.technicianUpdateJobProgress(
                bookingId = pending.bookingId,
                status = pending.status,
                technicianNotes = pending.technicianNotes,
                proofPhotoUris = pending.proofPhotoUris.joinToString(","),
                paymentCollectionStatus = pending.paymentCollectionStatus,
                completedAtMillis = pending.completedAtMillis.takeIf { it > 0L },
                warrantyMonths = pending.warrantyMonths
            )
            if (res.isSuccess) {
                val syncedAt = System.currentTimeMillis()
                bookingDao?.markBookingSyncState(
                    bookingId = pending.bookingId,
                    hasPendingOfflineSync = false,
                    lastSyncedAtMillis = syncedAt
                )
                syncedCount++
                syncedIds += pending.bookingId
            } else {
                failedCount++
                lastError = res.exceptionOrNull()
            }
        }

        val now = System.currentTimeMillis()
        return if (failedCount == 0) {
            Result.success(
                OfflineSyncReport(
                    attemptedCount = pendingList.size,
                    syncedCount = syncedCount,
                    failedCount = 0,
                    syncedBookingIds = syncedIds,
                    timestampMillis = now,
                    message = "Synced $syncedCount pending offline job update(s) with Firestore."
                )
            )
        } else if (syncedCount > 0) {
            Result.success(
                OfflineSyncReport(
                    attemptedCount = pendingList.size,
                    syncedCount = syncedCount,
                    failedCount = failedCount,
                    syncedBookingIds = syncedIds,
                    timestampMillis = now,
                    message = "Synced $syncedCount of ${pendingList.size} updates; $failedCount failed (${lastError?.localizedMessage ?: "retry later"})."
                )
            )
        } else {
            Result.failure(
                lastError ?: IllegalStateException("Failed to sync ${pendingList.size} pending offline update(s) with Firestore.")
            )
        }
    }

    suspend fun syncBookingFromFirestore(bookingId: String): Result<RepairBooking> {
        val repo = firestoreRepo
        if (repo != null) {
            val remoteResult = repo.getBookingById(bookingId)
            val dto = remoteResult.getOrNull()
            if (remoteResult.isSuccess && dto != null) {
                val synced = persistRemoteBookingToRoom(dto)
                return Result.success(synced)
            }
            // Fall back to Room offline cache if Firestore is temporarily unreachable
            val cached = bookingDao?.getBookingByIdSync(bookingId)?.let { mapEntityToDomain(it) }
            if (cached != null) {
                return Result.success(cached)
            }
            return Result.failure(
                remoteResult.exceptionOrNull() ?: IllegalStateException("Booking $bookingId not found in Firestore or offline cache.")
            )
        }

        val cached = bookingDao?.getBookingByIdSync(bookingId)?.let { mapEntityToDomain(it) }
        return if (cached != null) {
            Result.success(cached)
        } else {
            Result.failure(IllegalStateException("Booking $bookingId not found in offline Room cache."))
        }
    }

    fun observeBookingDetail(
        bookingId: String,
        hasCloudSession: Boolean
    ): Flow<BookingDetailSyncState> = flow {
        emit(BookingDetailSyncState.Loading)

        val remoteRepo = firestoreRepo
        if (hasCloudSession && remoteRepo != null) {
            var remoteFailedMessage: String? = null
            remoteRepo.observeBookingById(bookingId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    remoteFailedMessage = error.localizedMessage ?: "Unable to reach Firestore. Showing offline cache."
                    emit(null)
                }
                .collect { remoteDto ->
                    if (remoteDto != null && remoteFailedMessage == null) {
                        val now = System.currentTimeMillis()
                        val mapped = persistRemoteBookingToRoom(remoteDto, syncedAtMillis = now)
                        emit(
                            BookingDetailSyncState.Ready(
                                booking = mapped,
                                isLiveFromFirestore = true,
                                lastSyncedAtMillis = now
                            )
                        )
                    } else {
                        val cachedEntity = bookingDao?.getBookingByIdSync(bookingId)
                        if (cachedEntity != null) {
                            val cached = mapEntityToDomain(cachedEntity)
                            emit(
                                BookingDetailSyncState.Ready(
                                    booking = cached,
                                    isLiveFromFirestore = false,
                                    lastSyncedAtMillis = cached.lastSyncedAtMillis,
                                    syncBannerMessage = remoteFailedMessage ?: "Showing offline Room cache"
                                )
                            )
                        } else if (remoteFailedMessage != null) {
                            emit(BookingDetailSyncState.Error(remoteFailedMessage!!))
                        } else {
                            emit(BookingDetailSyncState.Error("Booking $bookingId is no longer available in Firestore."))
                        }
                    }
                }
        } else if (bookingDao != null) {
            emitAll(
                bookingDao.getBookingById(bookingId).map { entity ->
                    if (entity != null) {
                        val domain = mapEntityToDomain(entity)
                        BookingDetailSyncState.Ready(
                            booking = domain,
                            isLiveFromFirestore = false,
                            lastSyncedAtMillis = domain.lastSyncedAtMillis,
                            syncBannerMessage = "Offline Room Cache • Available without internet"
                        )
                    } else {
                        BookingDetailSyncState.Error("Booking $bookingId not found in offline Room cache.")
                    }
                }
            )
        } else {
            emit(BookingDetailSyncState.Error("Offline storage is unavailable for $bookingId."))
        }
    }

    companion object {
        private const val ACCESSORY_DELIMITER = "|||"

        fun encodeAccessories(items: List<String>): String {
            return items.map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(ACCESSORY_DELIMITER)
        }

        fun decodeAccessories(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            val separator = if (raw.contains(ACCESSORY_DELIMITER)) ACCESSORY_DELIMITER else ","
            return raw.split(separator)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
        }

        fun extractAccessoriesFromLegacyText(
            issuesDetails: String,
            customerNote: String
        ): List<String> {
            val fromDetails = if (issuesDetails.contains("Accessories Ordered:", ignoreCase = true)) {
                issuesDetails
                    .substringAfter("Accessories Ordered:", "")
                    .substringBefore("|")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            } else emptyList()

            if (fromDetails.isNotEmpty()) return fromDetails.distinct()

            val fromNote = if (customerNote.contains("Accessories delivery:", ignoreCase = true)) {
                customerNote
                    .substringAfter("Accessories delivery:", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            } else emptyList()

            return fromNote.distinct()
        }

        private fun parseProofPhotoUris(raw: String): List<String> =
            raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
}
