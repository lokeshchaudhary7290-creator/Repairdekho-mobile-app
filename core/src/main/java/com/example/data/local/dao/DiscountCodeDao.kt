package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DiscountCodeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiscountCodeDao {

    @Query("SELECT * FROM discount_codes ORDER BY addedTimestamp DESC")
    fun getAllDiscountCodes(): Flow<List<DiscountCodeEntity>>

    @Query("SELECT * FROM discount_codes WHERE isActive = 1 ORDER BY discountAmount DESC")
    fun getActiveDiscountCodes(): Flow<List<DiscountCodeEntity>>

    @Query("SELECT * FROM discount_codes WHERE code = :code LIMIT 1")
    suspend fun getDiscountCodeByCode(code: String): DiscountCodeEntity?

    @Query("SELECT COUNT(*) FROM discount_codes")
    suspend fun getDiscountCodeCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCode(code: DiscountCodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCodes(codes: List<DiscountCodeEntity>)

    @Query("UPDATE discount_codes SET discountAmount = :newAmount, description = :description WHERE code = :code")
    suspend fun updateCodeDetails(code: String, newAmount: Int, description: String)

    @Query("UPDATE discount_codes SET isActive = :isActive WHERE code = :code")
    suspend fun updateActiveStatus(code: String, isActive: Boolean)

    @Query("DELETE FROM discount_codes WHERE code = :code")
    suspend fun deleteCode(code: String)
}
