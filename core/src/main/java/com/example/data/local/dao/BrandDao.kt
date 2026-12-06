package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.BrandModelServiceRow
import com.example.data.local.entity.BrandWithModelsAndServices
import com.example.data.local.entity.DeviceModelWithServices
import kotlinx.coroutines.flow.Flow

/**
 * DAO for brands and relational queries listing mobile repair services categorized by brand and model.
 */
@Dao
interface BrandDao {

    @Query("SELECT * FROM device_brands WHERE isActive = 1 ORDER BY sortOrder ASC, name ASC")
    fun getActiveBrands(): Flow<List<BrandEntity>>

    @Query("SELECT * FROM device_brands ORDER BY sortOrder ASC, name ASC")
    fun getAllBrands(): Flow<List<BrandEntity>>

    @Query("SELECT * FROM device_brands WHERE id = :brandId LIMIT 1")
    suspend fun getBrandById(brandId: String): BrandEntity?

    @Query("SELECT COUNT(*) FROM device_brands")
    suspend fun getBrandCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrand(brand: BrandEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBrands(brands: List<BrandEntity>)

    @Query("UPDATE device_brands SET isActive = :isActive, lastUpdated = :timestamp WHERE id = :brandId")
    suspend fun updateBrandActiveStatus(
        brandId: String,
        isActive: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM device_brands WHERE id = :brandId")
    suspend fun deleteBrandById(brandId: String)

    @Transaction
    @Query("SELECT * FROM device_brands WHERE isActive = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeBrandsWithModelsAndServices(): Flow<List<BrandWithModelsAndServices>>

    @Transaction
    @Query("SELECT * FROM device_brands WHERE id = :brandId LIMIT 1")
    fun observeBrandCatalog(brandId: String): Flow<BrandWithModelsAndServices?>

    @Transaction
    @Query("SELECT * FROM device_models WHERE brandId = :brandId AND isActive = 1 ORDER BY name ASC")
    fun observeModelsWithServicesByBrand(brandId: String): Flow<List<DeviceModelWithServices>>

    @Transaction
    @Query("SELECT * FROM device_models WHERE isActive = 1 ORDER BY brandId ASC, name ASC")
    fun observeAllModelsWithServices(): Flow<List<DeviceModelWithServices>>

    @Query(
        """
        SELECT
            b.id AS brandId,
            b.name AS brandName,
            b.shortCode AS brandShortCode,
            b.brandColorHex AS brandColorHex,
            m.id AS deviceModelId,
            m.name AS deviceModelName,
            m.modelNumber AS modelNumber,
            m.deviceType AS deviceType,
            m.startingPrice AS startingPrice,
            ds.id AS serviceRecordId,
            ds.serviceId AS serviceId,
            ds.serviceTitle AS serviceTitle,
            ds.serviceSubtitle AS serviceSubtitle,
            ds.tagText AS tagText,
            ds.warrantyText AS warrantyText,
            ds.cost AS cost,
            ds.turnaroundMinutes AS turnaroundMinutes,
            ds.iconKey AS iconKey,
            ds.isActive AS isActive
        FROM device_brands b
        INNER JOIN device_models m ON m.brandId = b.id
        INNER JOIN device_services ds ON ds.deviceModelId = m.id
        WHERE b.isActive = 1 AND m.isActive = 1 AND ds.isActive = 1
        ORDER BY b.sortOrder ASC, b.name ASC, m.name ASC, ds.cost DESC
        """
    )
    fun observeJoinedMobileRepairServices(): Flow<List<BrandModelServiceRow>>

    @Query(
        """
        SELECT
            b.id AS brandId,
            b.name AS brandName,
            b.shortCode AS brandShortCode,
            b.brandColorHex AS brandColorHex,
            m.id AS deviceModelId,
            m.name AS deviceModelName,
            m.modelNumber AS modelNumber,
            m.deviceType AS deviceType,
            m.startingPrice AS startingPrice,
            ds.id AS serviceRecordId,
            ds.serviceId AS serviceId,
            ds.serviceTitle AS serviceTitle,
            ds.serviceSubtitle AS serviceSubtitle,
            ds.tagText AS tagText,
            ds.warrantyText AS warrantyText,
            ds.cost AS cost,
            ds.turnaroundMinutes AS turnaroundMinutes,
            ds.iconKey AS iconKey,
            ds.isActive AS isActive
        FROM device_brands b
        INNER JOIN device_models m ON m.brandId = b.id
        INNER JOIN device_services ds ON ds.deviceModelId = m.id
        WHERE b.isActive = 1 AND m.isActive = 1 AND ds.isActive = 1
          AND (
              :likePattern = '%'
              OR LOWER(b.name) LIKE :likePattern ESCAPE '\'
              OR LOWER(b.shortCode) LIKE :likePattern ESCAPE '\'
              OR LOWER(m.name) LIKE :likePattern ESCAPE '\'
              OR LOWER(m.modelNumber) LIKE :likePattern ESCAPE '\'
              OR LOWER(ds.serviceTitle) LIKE :likePattern ESCAPE '\'
              OR LOWER(REPLACE(b.name, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(REPLACE(m.name, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(REPLACE(m.modelNumber, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(REPLACE(ds.serviceTitle, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(b.name || ' ' || m.name) LIKE :firstTokenPattern ESCAPE '\'
              OR LOWER(b.name || ' ' || m.name) LIKE :secondTokenPattern ESCAPE '\'
          )
        ORDER BY b.sortOrder ASC, b.name ASC, m.name ASC, ds.cost DESC
        """
    )
    fun searchJoinedMobileRepairServices(
        likePattern: String,
        compactSubsequencePattern: String,
        firstTokenPattern: String,
        secondTokenPattern: String
    ): Flow<List<BrandModelServiceRow>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT b.*
        FROM device_brands b
        LEFT JOIN device_models m ON m.brandId = b.id AND m.isActive = 1
        LEFT JOIN device_services ds ON ds.deviceModelId = m.id AND ds.isActive = 1
        WHERE b.isActive = 1
          AND (
              :likePattern = '%'
              OR LOWER(b.name) LIKE :likePattern ESCAPE '\'
              OR LOWER(b.shortCode) LIKE :likePattern ESCAPE '\'
              OR LOWER(REPLACE(b.name, ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(COALESCE(m.name, '')) LIKE :likePattern ESCAPE '\'
              OR LOWER(COALESCE(m.modelNumber, '')) LIKE :likePattern ESCAPE '\'
              OR LOWER(REPLACE(COALESCE(m.name, ''), ' ', '')) LIKE :compactSubsequencePattern ESCAPE '\'
              OR LOWER(COALESCE(ds.serviceTitle, '')) LIKE :likePattern ESCAPE '\'
              OR LOWER(COALESCE(b.name, '') || ' ' || COALESCE(m.name, '')) LIKE :tokenPattern ESCAPE '\'
          )
        ORDER BY b.sortOrder ASC, b.name ASC
        """
    )
    fun searchBrandsWithModelsAndServices(
        likePattern: String,
        compactSubsequencePattern: String,
        tokenPattern: String
    ): Flow<List<BrandWithModelsAndServices>>
}
