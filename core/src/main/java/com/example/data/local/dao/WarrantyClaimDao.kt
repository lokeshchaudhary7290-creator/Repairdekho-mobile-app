package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.WarrantyClaimEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WarrantyClaimDao {

    @Query("SELECT * FROM warranty_claims ORDER BY createdAtMillis DESC")
    fun getAllClaims(): Flow<List<WarrantyClaimEntity>>

    @Query("SELECT * FROM warranty_claims WHERE bookingId = :bookingId ORDER BY createdAtMillis DESC")
    fun getClaimsForBooking(bookingId: String): Flow<List<WarrantyClaimEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaim(claim: WarrantyClaimEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaims(claims: List<WarrantyClaimEntity>)

    @Query("UPDATE warranty_claims SET status = :status, resolutionNotes = :resolutionNotes, updatedAtMillis = :updatedAtMillis WHERE claimId = :claimId")
    suspend fun updateClaimStatus(
        claimId: String,
        status: String,
        resolutionNotes: String,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM warranty_claims")
    suspend fun clearAllClaims()
}
