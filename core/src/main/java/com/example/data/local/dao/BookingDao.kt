package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.BookingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookingDao {

    @Query("SELECT * FROM repair_bookings ORDER BY bookingTimestamp DESC")
    fun getAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM repair_bookings WHERE bookingId = :bookingId LIMIT 1")
    fun getBookingById(bookingId: String): Flow<BookingEntity?>

    @Query("SELECT * FROM repair_bookings WHERE bookingId = :bookingId LIMIT 1")
    suspend fun getBookingByIdSync(bookingId: String): BookingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<BookingEntity>)

    @Query("SELECT COUNT(*) FROM repair_bookings")
    suspend fun getBookingCount(): Int

    @Query("DELETE FROM repair_bookings WHERE bookingId = :bookingId")
    suspend fun deleteBooking(bookingId: String)

    @Query("DELETE FROM repair_bookings")
    suspend fun clearAllBookings()

    @Query("UPDATE repair_bookings SET status = :status WHERE bookingId = :bookingId")
    suspend fun updateBookingStatus(bookingId: String, status: String)

    @Query("UPDATE repair_bookings SET status = :status, technicianName = :technicianName, technicianPhone = :technicianPhone WHERE bookingId = :bookingId")
    suspend fun updateBookingStatusAndTechnician(
        bookingId: String,
        status: String,
        technicianName: String,
        technicianPhone: String
    )

    @Query("UPDATE repair_bookings SET status = :status, technicianName = :technicianName, technicianPhone = :technicianPhone, technicianUid = :technicianUid WHERE bookingId = :bookingId")
    suspend fun updateBookingStatusTechnicianAndUid(
        bookingId: String,
        status: String,
        technicianName: String,
        technicianPhone: String,
        technicianUid: String
    )

    @Query("UPDATE repair_bookings SET status = :status, technicianNotes = :technicianNotes, proofPhotoUris = :proofPhotoUris, paymentCollectionStatus = :paymentCollectionStatus WHERE bookingId = :bookingId")
    suspend fun updateTechnicianJobDetails(
        bookingId: String,
        status: String,
        technicianNotes: String,
        proofPhotoUris: String,
        paymentCollectionStatus: String
    )

    @Query("UPDATE repair_bookings SET status = :status, technicianNotes = :technicianNotes, proofPhotoUris = :proofPhotoUris, paymentCollectionStatus = :paymentCollectionStatus, completedAtMillis = :completedAtMillis, warrantyMonths = :warrantyMonths, hasPendingOfflineSync = :hasPendingOfflineSync, lastLocalModifiedAtMillis = :lastLocalModifiedAtMillis WHERE bookingId = :bookingId")
    suspend fun updateTechnicianJobDetailsWithCompletion(
        bookingId: String,
        status: String,
        technicianNotes: String,
        proofPhotoUris: String,
        paymentCollectionStatus: String,
        completedAtMillis: Long,
        warrantyMonths: Int,
        hasPendingOfflineSync: Boolean = true,
        lastLocalModifiedAtMillis: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM repair_bookings WHERE hasPendingOfflineSync = 1 ORDER BY lastLocalModifiedAtMillis ASC")
    suspend fun getPendingOfflineSyncBookings(): List<BookingEntity>

    @Query("SELECT COUNT(*) FROM repair_bookings WHERE hasPendingOfflineSync = 1")
    fun observePendingOfflineSyncCount(): Flow<Int>

    @Query("UPDATE repair_bookings SET hasPendingOfflineSync = :hasPendingOfflineSync, lastSyncedAtMillis = :lastSyncedAtMillis WHERE bookingId = :bookingId")
    suspend fun markBookingSyncState(
        bookingId: String,
        hasPendingOfflineSync: Boolean,
        lastSyncedAtMillis: Long
    )

    @Query("UPDATE repair_bookings SET status = :status, completedAtMillis = :completedAtMillis WHERE bookingId = :bookingId")
    suspend fun updateBookingStatusWithCompletion(
        bookingId: String,
        status: String,
        completedAtMillis: Long
    )

    @Query("UPDATE repair_bookings SET scheduledDate = :newDate, timeSlot = :newSlot WHERE bookingId = :bookingId")
    suspend fun updateBookingSchedule(bookingId: String, newDate: String, newSlot: String)

    @Query("UPDATE repair_bookings SET status = 'Cancelled', cancellationReason = :reason WHERE bookingId = :bookingId")
    suspend fun cancelBooking(bookingId: String, reason: String)

    @Query("UPDATE repair_bookings SET rating = :rating WHERE bookingId = :bookingId")
    suspend fun submitRating(bookingId: String, rating: Int)

    @Query("UPDATE repair_bookings SET callCount = callCount + 1, lastContactNote = :note WHERE bookingId = :bookingId")
    suspend fun logContact(bookingId: String, note: String)
}
