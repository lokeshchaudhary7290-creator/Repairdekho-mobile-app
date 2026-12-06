package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.DeviceModel
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for DeviceModel catalog operations.
 * Supports full CRUD operations, reactive Streams, and remote synchronization.
 */
@Dao
interface DeviceModelDao {

    @Query("SELECT * FROM device_models ORDER BY name ASC")
    fun getAllModels(): Flow<List<DeviceModel>>

    @Query("SELECT * FROM device_models WHERE isActive = 1 ORDER BY name ASC")
    fun getActiveModels(): Flow<List<DeviceModel>>

    @Query("SELECT * FROM device_models WHERE id = :id LIMIT 1")
    suspend fun getModelById(id: String): DeviceModel?

    @Query("SELECT * FROM device_models WHERE brandId = :brandId ORDER BY name ASC")
    fun getModelsByBrand(brandId: String): Flow<List<DeviceModel>>

    @Query("SELECT COUNT(*) FROM device_models")
    suspend fun getModelCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModel(model: DeviceModel)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<DeviceModel>)

    @Update
    suspend fun updateModel(model: DeviceModel)

    @Update
    suspend fun updateModels(models: List<DeviceModel>)

    @Query("UPDATE device_models SET name = :name, brandId = :brandId, modelNumber = :modelNumber, startingPrice = :price, deviceType = :deviceType, isActive = :isActive, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateModelDetails(
        id: String,
        name: String,
        brandId: String,
        modelNumber: String,
        price: Int,
        deviceType: String,
        isActive: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE device_models SET startingPrice = :newPrice, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updatePrice(id: String, newPrice: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE device_models SET isActive = :isActive, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateActiveStatus(id: String, isActive: Boolean, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteModel(model: DeviceModel)

    @Delete
    suspend fun deleteModels(models: List<DeviceModel>)

    @Query("DELETE FROM device_models WHERE id = :id")
    suspend fun deleteModelById(id: String)

    @Query("DELETE FROM device_models WHERE brandId = :brandId")
    suspend fun deleteModelsByBrand(brandId: String)

    @Query("DELETE FROM device_models")
    suspend fun deleteAllModels()

    @Query(
        """
        SELECT m.*
        FROM device_models m
        LEFT JOIN device_brands b ON b.id = m.brandId
        WHERE m.isActive = 1
          AND (
              :likePattern = '%'
              OR LOWER(m.name) LIKE :likePattern ESCAPE '\'
              OR LOWER(m.modelNumber) LIKE :likePattern ESCAPE '\'
              OR LOWER(m.brandId) LIKE :likePattern ESCAPE '\'
              OR LOWER(COALESCE(b.name, '')) LIKE :likePattern ESCAPE '\'
              OR LOWER(REPLACE(m.name, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(REPLACE(COALESCE(b.name, ''), ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
          )
        ORDER BY m.name ASC
        """
    )
    fun searchActiveModelsByBrandOrKeyword(
        likePattern: String,
        compactSubsequencePattern: String
    ): Flow<List<DeviceModel>>
}
