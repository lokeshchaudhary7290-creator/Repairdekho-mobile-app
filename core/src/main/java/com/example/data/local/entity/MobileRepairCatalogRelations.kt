package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Room relation pairing a device model with all repair services configured for that model.
 */
data class DeviceModelWithServices(
    @Embedded
    val model: DeviceModel,
    @Relation(
        parentColumn = "id",
        entityColumn = "deviceModelId"
    )
    val services: List<DeviceServiceEntity>
)

/**
 * Room hierarchical relation grouping a brand with all of its models and each model's repair services.
 */
data class BrandWithModelsAndServices(
    @Embedded
    val brand: BrandEntity,
    @Relation(
        entity = DeviceModel::class,
        parentColumn = "id",
        entityColumn = "brandId"
    )
    val modelsWithServices: List<DeviceModelWithServices>
)

/**
 * SQL join projection flattening brand, model, and repair service details for catalog filtering/listing.
 */
data class BrandModelServiceRow(
    val brandId: String,
    val brandName: String,
    val brandShortCode: String,
    val brandColorHex: Long,
    val deviceModelId: String,
    val deviceModelName: String,
    val modelNumber: String,
    val deviceType: String,
    val startingPrice: Int,
    val serviceRecordId: String,
    val serviceId: String,
    val serviceTitle: String,
    val serviceSubtitle: String,
    val tagText: String,
    val warrantyText: String,
    val cost: Int,
    val turnaroundMinutes: Int,
    val iconKey: String,
    val isActive: Boolean
)
