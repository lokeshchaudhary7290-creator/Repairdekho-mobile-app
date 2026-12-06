package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DeviceServiceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceServiceDao {

    @Query("SELECT * FROM device_services WHERE deviceModelId = :deviceModelId AND isActive = 1 ORDER BY cost DESC")
    fun getActiveServicesForDevice(deviceModelId: String): Flow<List<DeviceServiceEntity>>

    @Query("SELECT * FROM device_services WHERE deviceModelId = :deviceModelId ORDER BY cost DESC")
    fun getAllServicesForDevice(deviceModelId: String): Flow<List<DeviceServiceEntity>>

    @Query("SELECT * FROM device_services ORDER BY cost DESC")
    fun getAllDeviceServices(): Flow<List<DeviceServiceEntity>>

    @Query("SELECT COUNT(*) FROM device_services")
    suspend fun getDeviceServiceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceService(entity: DeviceServiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeviceServices(entities: List<DeviceServiceEntity>)

    @Query("SELECT * FROM device_services WHERE deviceModelId = :deviceModelId ORDER BY cost DESC")
    suspend fun getAllServicesForDeviceSync(deviceModelId: String): List<DeviceServiceEntity>

    @Query("SELECT * FROM device_services WHERE serviceId = :serviceId ORDER BY cost DESC")
    suspend fun getServicesByServiceIdSync(serviceId: String): List<DeviceServiceEntity>

    @Query("SELECT * FROM device_services WHERE id = :id LIMIT 1")
    suspend fun getDeviceServiceByIdSync(id: String): DeviceServiceEntity?

    @Query("UPDATE device_services SET cost = :newCost WHERE id = :id")
    suspend fun updateCost(id: String, newCost: Int)

    @Query("UPDATE device_services SET serviceTitle = :title, serviceSubtitle = :subtitle, tagText = :tagText, warrantyText = :warrantyText, turnaroundMinutes = :turnaroundMinutes, iconKey = :iconKey WHERE serviceId = :serviceId")
    suspend fun updateServiceMetadataForService(
        serviceId: String,
        title: String,
        subtitle: String,
        tagText: String,
        warrantyText: String,
        turnaroundMinutes: Int,
        iconKey: String
    )

    @Query("UPDATE device_services SET cost = :newCost WHERE serviceId = :serviceId")
    suspend fun updateCostForService(serviceId: String, newCost: Int)

    @Query("UPDATE device_services SET isActive = :isActive WHERE serviceId = :serviceId")
    suspend fun updateActiveForService(serviceId: String, isActive: Boolean)

    @Query("UPDATE device_services SET isActive = :isActive WHERE id = :id")
    suspend fun updateActiveStatus(id: String, isActive: Boolean)

    @Query("DELETE FROM device_services WHERE id = :id")
    suspend fun deleteDeviceServiceById(id: String)

    @Query("DELETE FROM device_services WHERE serviceId = :serviceId")
    suspend fun deleteByServiceId(serviceId: String)

    @Query("DELETE FROM device_services WHERE deviceModelId = :deviceModelId")
    suspend fun deleteServicesForDevice(deviceModelId: String)
}
