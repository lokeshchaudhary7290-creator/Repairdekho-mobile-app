package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.RepairService
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for RepairService catalog management.
 * Provides complete CRUD operations and reactive Flow streams for UI and Firebase sync.
 */
@Dao
interface RepairServiceDao {

    @Query("SELECT * FROM repair_services ORDER BY cost DESC")
    fun getAllRepairServices(): Flow<List<RepairService>>

    @Query("SELECT * FROM repair_services WHERE isActive = 1 ORDER BY cost DESC")
    fun getActiveRepairServices(): Flow<List<RepairService>>

    @Query("SELECT * FROM repair_services WHERE id = :id LIMIT 1")
    suspend fun getRepairServiceById(id: String): RepairService?

    @Query("SELECT * FROM repair_services WHERE category = :category ORDER BY cost DESC")
    fun getRepairServicesByCategory(category: String): Flow<List<RepairService>>

    @Query("SELECT * FROM repair_services WHERE category = :category AND isActive = 1 ORDER BY cost DESC")
    fun getActiveRepairServicesByCategory(category: String): Flow<List<RepairService>>

    @Query("SELECT DISTINCT category FROM repair_services WHERE category != '' ORDER BY category ASC")
    fun getAllRepairCategories(): Flow<List<String>>

    @Query(
        """
        SELECT * FROM repair_services
        WHERE (:category = '' OR :category = 'all' OR LOWER(category) = LOWER(:category))
          AND (
            :query = ''
            OR LOWER(title) LIKE '%' || LOWER(:query) || '%'
            OR LOWER(description) LIKE '%' || LOWER(:query) || '%'
            OR LOWER(category) LIKE '%' || LOWER(:query) || '%'
          )
        ORDER BY cost DESC
        """
    )
    fun searchCatalogServices(query: String, category: String = ""): Flow<List<RepairService>>

    @Query("SELECT COUNT(*) FROM repair_services")
    suspend fun getServiceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairService(service: RepairService)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepairServices(services: List<RepairService>)

    @Update
    suspend fun updateRepairService(service: RepairService)

    @Update
    suspend fun updateRepairServices(services: List<RepairService>)

    @Query("UPDATE repair_services SET title = :title, description = :description, cost = :cost, turnaroundMinutes = :turnaround, warrantyMonths = :warranty, category = :category, tagText = :tagText, iconKey = :iconKey, isActive = :isActive, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateServiceDetails(
        id: String,
        title: String,
        description: String,
        cost: Int,
        turnaround: Int,
        warranty: Int,
        category: String,
        tagText: String,
        iconKey: String,
        isActive: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE repair_services SET cost = :newCost, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateServiceCost(id: String, newCost: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE repair_services SET isActive = :isActive, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateActiveStatus(id: String, isActive: Boolean, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteRepairService(service: RepairService)

    @Delete
    suspend fun deleteRepairServices(services: List<RepairService>)

    @Query("DELETE FROM repair_services WHERE id = :id")
    suspend fun deleteRepairServiceById(id: String)

    @Query("DELETE FROM repair_services WHERE category = :category")
    suspend fun deleteRepairServicesByCategory(category: String)

    @Query("DELETE FROM repair_services")
    suspend fun deleteAllRepairServices()
}
