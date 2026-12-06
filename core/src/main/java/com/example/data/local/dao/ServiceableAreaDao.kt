package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ServiceableAreaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceableAreaDao {

    @Query("SELECT * FROM serviceable_areas ORDER BY addedTimestamp DESC")
    fun getAllAreas(): Flow<List<ServiceableAreaEntity>>

    @Query("SELECT * FROM serviceable_areas WHERE isActive = 1 ORDER BY areaName ASC")
    fun getActiveAreas(): Flow<List<ServiceableAreaEntity>>

    @Query("SELECT * FROM serviceable_areas WHERE pincode = :pincode LIMIT 1")
    suspend fun getAreaByPincode(pincode: String): ServiceableAreaEntity?

    @Query("SELECT COUNT(*) FROM serviceable_areas")
    suspend fun getAreaCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArea(area: ServiceableAreaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAreas(areas: List<ServiceableAreaEntity>)

    @Query("UPDATE serviceable_areas SET isActive = :isActive WHERE pincode = :pincode")
    suspend fun updateAreaStatus(pincode: String, isActive: Boolean)

    @Delete
    suspend fun deleteArea(area: ServiceableAreaEntity)

    @Query("DELETE FROM serviceable_areas WHERE pincode = :pincode")
    suspend fun deleteByPincode(pincode: String)
}
