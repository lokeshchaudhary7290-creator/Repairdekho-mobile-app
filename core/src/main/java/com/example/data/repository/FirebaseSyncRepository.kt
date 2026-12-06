package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.util.RepairRuntimeConfig
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.local.entity.RepairService
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Extension to await Google Play Tasks cleanly in coroutines
 */
suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

/**
 * Real-time synchronization states for catalog synchronization between Room and Firebase.
 */
sealed class CatalogSyncStatus {
    data class Idle(val lastSyncedAt: Long = System.currentTimeMillis()) : CatalogSyncStatus()
    data class Syncing(val message: String = "Connecting to Firebase remote catalog...") : CatalogSyncStatus()
    data class Success(
        val syncedModelsCount: Int,
        val syncedServicesCount: Int,
        val timestamp: Long = System.currentTimeMillis(),
        val message: String = "Synchronized with Firebase remote backend",
        val syncedBrandsCount: Int = 0,
        val syncedDeviceServicesCount: Int = 0
    ) : CatalogSyncStatus()
    data class Error(val message: String, val timestamp: Long = System.currentTimeMillis()) : CatalogSyncStatus()
}

/**
 * Result summary of a catalog sync operation.
 */
data class SyncSummary(
    val modelsAddedOrUpdated: Int,
    val servicesAddedOrUpdated: Int,
    val timestamp: Long,
    val success: Boolean,
    val brandsAddedOrUpdated: Int = 0,
    val deviceServicesAddedOrUpdated: Int = 0
)

/**
 * Contract representing the remote Firebase backend interface (Firestore collections: "catalog_brands", "catalog_models", "catalog_services", "catalog_device_services").
 * Provides remote persistence, conflict detection, and cloud-to-device streaming.
 */
interface FirebaseRemoteCatalogSource {
    suspend fun fetchRemoteModels(): List<DeviceModel>
    suspend fun fetchRemoteServices(): List<RepairService>
    suspend fun pushModel(model: DeviceModel): Boolean
    suspend fun pushService(service: RepairService): Boolean
    suspend fun deleteModel(id: String): Boolean
    suspend fun deleteService(id: String): Boolean
    suspend fun fetchRemoteBrands(): List<BrandEntity> = emptyList()
    suspend fun pushBrand(brand: BrandEntity): Boolean = true
    suspend fun deleteBrand(id: String): Boolean = true
    suspend fun fetchRemoteDeviceServices(): List<DeviceServiceEntity> = emptyList()
    suspend fun pushDeviceService(entity: DeviceServiceEntity): Boolean = true
    suspend fun deleteDeviceService(id: String): Boolean = true
}

/**
 * In-memory catalog cache / offline fallback source used in headless unit tests
 * and when remote catalog collections have not yet been populated by an admin.
 */
class InMemoryFirebaseRemoteCatalogSource : FirebaseRemoteCatalogSource {
    private val remoteBrands = mutableMapOf<String, BrandEntity>()
    private val remoteModels = mutableMapOf<String, DeviceModel>()
    private val remoteServices = mutableMapOf<String, RepairService>()
    private val remoteDeviceServices = mutableMapOf<String, DeviceServiceEntity>()

    init {
        val seedBrands = listOf(
            BrandEntity("apple", "Apple", "APL", 0xFF1F2937, 0xFFFFFFFF, 1, true),
            BrandEntity("samsung", "Samsung", "SAM", 0xFF1E3A8A, 0xFFFFFFFF, 2, true),
            BrandEntity("oneplus", "OnePlus", "1+", 0xFFDC2626, 0xFFFFFFFF, 3, true),
            BrandEntity("xiaomi", "Xiaomi", "MI", 0xFFEA580C, 0xFFFFFFFF, 4, true),
            BrandEntity("vivo", "Vivo", "VVO", 0xFF2563EB, 0xFFFFFFFF, 5, true),
            BrandEntity("oppo", "Oppo", "OPP", 0xFF059669, 0xFFFFFFFF, 6, true),
            BrandEntity("google", "Google Pixel", "PIX", 0xFF4F46E5, 0xFFFFFFFF, 7, true),
            BrandEntity("realme", "Realme", "RLM", 0xFFF59E0B, 0xFF0F172A, 8, true)
        )
        seedBrands.forEach { remoteBrands[it.id] = it }

        val seedModels = listOf(
            DeviceModel("model_ip15pm", "apple", "iPhone 15 Pro Max", "A3106", "PHONE", 4999, true),
            DeviceModel("model_ip15p", "apple", "iPhone 15 Pro", "A2848", "PHONE", 4499, true),
            DeviceModel("model_ip15", "apple", "iPhone 15", "A3090", "PHONE", 3499, true),
            DeviceModel("model_s24u", "samsung", "Galaxy S24 Ultra", "SM-S928B", "PHONE", 4999, true),
            DeviceModel("model_s24p", "samsung", "Galaxy S24+", "SM-S926B", "PHONE", 4299, true),
            DeviceModel("model_op12", "oneplus", "OnePlus 12 5G", "CPH2581", "PHONE", 3499, true),
            DeviceModel("model_pix8p", "google", "Pixel 8 Pro", "GC3VE", "PHONE", 4199, true)
        )
        seedModels.forEach { remoteModels[it.id] = it }

        val seedServices = listOf(
            RepairService(
                id = "service_screen_oled",
                title = "OLED Screen & Display Replacement",
                description = "Cracked glass, line flickering, unresponsive touch or black screen. 100% genuine calibrated panel.",
                cost = 2499,
                turnaroundMinutes = 30,
                warrantyMonths = 6,
                category = "screen",
                tagText = "Most Popular Fix",
                iconKey = "screen"
            ),
            RepairService(
                id = "service_battery_high_health",
                title = "Certified High-Health Battery Replacement",
                description = "Rapid battery drain, unexpected phone shutdowns, swollen back or overheating issues.",
                cost = 1499,
                turnaroundMinutes = 30,
                warrantyMonths = 3,
                category = "battery",
                tagText = "100% Health Guaranteed",
                iconKey = "battery"
            ),
            RepairService(
                id = "service_charging_port",
                title = "Original USB-C / Lightning Port Repair",
                description = "Loose cable fit, slow power transfer, port lint debris or moisture damage.",
                cost = 899,
                turnaroundMinutes = 30,
                warrantyMonths = 3,
                category = "charging",
                tagText = "Fast Doorstep Fix",
                iconKey = "charging"
            ),
            RepairService(
                id = "service_camera_lens",
                title = "Rear Camera Module & Optical Lens Repair",
                description = "Cracked outer glass, blurred images, sensor stabilization shake or dark spots.",
                cost = 1899,
                turnaroundMinutes = 45,
                warrantyMonths = 6,
                category = "camera",
                tagText = "Original Glass Clarity",
                iconKey = "camera"
            ),
            RepairService(
                id = "service_back_glass",
                title = "Laser Back Glass Panel Replacement",
                description = "Shattered rear back glass restored to factory pristine finish.",
                cost = 1299,
                turnaroundMinutes = 45,
                warrantyMonths = 3,
                category = "back_panel",
                tagText = "Factory Fit Finish",
                iconKey = "back_panel"
            ),
            RepairService(
                id = "service_earpiece_speaker",
                title = "Earpiece Speaker & Microphone Service",
                description = "Low in-call sound, muffled receiver, crackling noise or mic failure.",
                cost = 749,
                turnaroundMinutes = 30,
                warrantyMonths = 3,
                category = "speaker",
                tagText = "Crystal Clear Audio",
                iconKey = "speaker"
            )
        )
        seedServices.forEach { remoteServices[it.id] = it }
    }

    override suspend fun fetchRemoteModels(): List<DeviceModel> = remoteModels.values.toList()

    override suspend fun fetchRemoteServices(): List<RepairService> = remoteServices.values.toList()

    override suspend fun fetchRemoteBrands(): List<BrandEntity> = remoteBrands.values.toList()

    override suspend fun fetchRemoteDeviceServices(): List<DeviceServiceEntity> = remoteDeviceServices.values.toList()

    override suspend fun pushModel(model: DeviceModel): Boolean {
        remoteModels[model.id] = model
        return true
    }

    override suspend fun pushService(service: RepairService): Boolean {
        remoteServices[service.id] = service
        return true
    }

    override suspend fun pushBrand(brand: BrandEntity): Boolean {
        remoteBrands[brand.id] = brand
        return true
    }

    override suspend fun pushDeviceService(entity: DeviceServiceEntity): Boolean {
        remoteDeviceServices[entity.id] = entity
        return true
    }

    override suspend fun deleteModel(id: String): Boolean {
        return remoteModels.remove(id) != null
    }

    override suspend fun deleteService(id: String): Boolean {
        return remoteServices.remove(id) != null
    }

    override suspend fun deleteBrand(id: String): Boolean {
        return remoteBrands.remove(id) != null
    }

    override suspend fun deleteDeviceService(id: String): Boolean {
        return remoteDeviceServices.remove(id) != null
    }
}

/**
 * Cloud Firestore synchronization implementation targeting named enterprise database:
 * - "catalog_models": Document per device model
 * - "catalog_services": Document per repair service
 *
 * Strictly initializes Firestore using `R.string.firestore_database_id` (never `(default)`).
 * Falls back to in-memory catalog only when FirebaseApp is uninitialized (headless unit tests)
 * or before user authentication completes.
 */
class FirestoreRemoteCatalogSource(
    private val firestoreInstanceProvider: () -> FirebaseFirestore? = {
        try {
            val app = FirebaseApp.getInstance()
            val databaseId = RepairRuntimeConfig.firestoreDatabaseId
            if (databaseId.isNotBlank()) FirebaseFirestore.getInstance(app, databaseId) else null
        } catch (_: Exception) {
            null
        }
    },
    private val fallbackSource: FirebaseRemoteCatalogSource = InMemoryFirebaseRemoteCatalogSource()
) : FirebaseRemoteCatalogSource {

    constructor(firestore: FirebaseFirestore?) : this(
        firestoreInstanceProvider = { firestore }
    )

    constructor(context: Context) : this(
        firestoreInstanceProvider = {
            try {
                val databaseId = RepairRuntimeConfig.firestoreDatabaseId
                if (databaseId.isNotBlank()) FirebaseFirestore.getInstance(databaseId) else null
            } catch (_: Exception) {
                null
            }
        }
    )

    private val tag = "FirestoreRemoteCatalog"

    private fun getAuthenticatedFirestore(): FirebaseFirestore? {
        val db = firestoreInstanceProvider() ?: return null
        val isSignedIn = try {
            Firebase.auth.currentUser != null
        } catch (_: Exception) {
            false
        }
        return if (isSignedIn) db else null
    }

    override suspend fun fetchRemoteModels(): List<DeviceModel> {
        val firestore = getAuthenticatedFirestore() ?: return fallbackSource.fetchRemoteModels()
        return try {
            val snapshot = firestore.collection("catalog_models")
                .whereEqualTo("isActive", true)
                .get()
                .awaitTask()
            if (snapshot.isEmpty) {
                fallbackSource.fetchRemoteModels()
            } else {
                snapshot.documents.mapNotNull { doc ->
                    try {
                        DeviceModel(
                            id = doc.id,
                            brandId = doc.getString("brandId") ?: "generic",
                            name = doc.getString("name") ?: "Unknown Model",
                            modelNumber = doc.getString("modelNumber") ?: "",
                            deviceType = doc.getString("deviceType") ?: "PHONE",
                            startingPrice = (doc.getLong("startingPrice") ?: 999L).toInt(),
                            isActive = doc.getBoolean("isActive") ?: true,
                            lastUpdated = doc.getLong("lastUpdated") ?: System.currentTimeMillis()
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "catalog_models")
            Log.w(tag, "Firestore fetchRemoteModels failed, using local fallback: ${e.message}")
            fallbackSource.fetchRemoteModels()
        }
    }

    override suspend fun fetchRemoteServices(): List<RepairService> {
        val firestore = getAuthenticatedFirestore() ?: return fallbackSource.fetchRemoteServices()
        return try {
            val snapshot = firestore.collection("catalog_services")
                .whereEqualTo("isActive", true)
                .get()
                .awaitTask()
            if (snapshot.isEmpty) {
                fallbackSource.fetchRemoteServices()
            } else {
                snapshot.documents.mapNotNull { doc ->
                    try {
                        RepairService(
                            id = doc.id,
                            title = doc.getString("title") ?: "Service",
                            description = doc.getString("description") ?: "",
                            cost = (doc.getLong("cost") ?: 499L).toInt(),
                            turnaroundMinutes = (doc.getLong("turnaroundMinutes") ?: 30L).toInt(),
                            warrantyMonths = (doc.getLong("warrantyMonths") ?: 3L).toInt(),
                            category = doc.getString("category") ?: "general",
                            tagText = doc.getString("tagText") ?: "Genuine Fix",
                            iconKey = doc.getString("iconKey") ?: "build",
                            isActive = doc.getBoolean("isActive") ?: true,
                            lastUpdated = doc.getLong("lastUpdated") ?: System.currentTimeMillis()
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "catalog_services")
            Log.w(tag, "Firestore fetchRemoteServices failed, using local fallback: ${e.message}")
            fallbackSource.fetchRemoteServices()
        }
    }

    override suspend fun pushModel(model: DeviceModel): Boolean {
        fallbackSource.pushModel(model)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeId = model.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "model_${System.currentTimeMillis()}" }
        val safeBrandId = model.brandId.trim().ifBlank { "generic" }.take(60)
        val safeName = model.name.trim().let { if (it.length < 2) "Device Model" else it }.take(100)
        val docRef = firestore.collection("catalog_models").document(safeId)
        return try {
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                val payload = mapOf(
                    "brandId" to safeBrandId,
                    "name" to safeName,
                    "modelNumber" to model.modelNumber.take(60),
                    "deviceType" to model.deviceType,
                    "startingPrice" to model.startingPrice.coerceIn(99, 500000).toLong(),
                    "isActive" to model.isActive,
                    "lastUpdated" to model.lastUpdated.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitTask()
            } else {
                val updates = mapOf(
                    "brandId" to safeBrandId,
                    "name" to safeName,
                    "modelNumber" to model.modelNumber.take(60),
                    "deviceType" to model.deviceType,
                    "startingPrice" to model.startingPrice.coerceIn(99, 500000).toLong(),
                    "isActive" to model.isActive,
                    "lastUpdated" to model.lastUpdated.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).awaitTask()
            }
            Log.d(tag, "Pushed model $safeId to Firestore catalog_models")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Log.e(tag, "Error pushing model $safeId to Firestore: ${e.message}")
            false
        }
    }

    override suspend fun pushService(service: RepairService): Boolean {
        fallbackSource.pushService(service)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeId = service.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "svc_${System.currentTimeMillis()}" }
        val safeTitle = service.title.trim().let { if (it.length < 2) "Repair Service" else it }.take(120)
        val safeCategory = service.category.trim().ifBlank { "general" }.take(60)
        val safeIconKey = service.iconKey.trim().ifBlank { "build" }.take(60)
        val docRef = firestore.collection("catalog_services").document(safeId)
        return try {
            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                val payload = mapOf(
                    "title" to safeTitle,
                    "description" to service.description.take(600),
                    "cost" to service.cost.coerceIn(49, 500000).toLong(),
                    "turnaroundMinutes" to service.turnaroundMinutes.coerceIn(5, 1440).toLong(),
                    "warrantyMonths" to service.warrantyMonths.coerceIn(0, 60).toLong(),
                    "category" to safeCategory,
                    "tagText" to service.tagText.take(60),
                    "iconKey" to safeIconKey,
                    "isActive" to service.isActive,
                    "lastUpdated" to service.lastUpdated.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitTask()
            } else {
                val updates = mapOf(
                    "title" to safeTitle,
                    "description" to service.description.take(600),
                    "cost" to service.cost.coerceIn(49, 500000).toLong(),
                    "turnaroundMinutes" to service.turnaroundMinutes.coerceIn(5, 1440).toLong(),
                    "warrantyMonths" to service.warrantyMonths.coerceIn(0, 60).toLong(),
                    "category" to safeCategory,
                    "tagText" to service.tagText.take(60),
                    "iconKey" to safeIconKey,
                    "isActive" to service.isActive,
                    "lastUpdated" to service.lastUpdated.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).awaitTask()
            }
            Log.d(tag, "Pushed service $safeId to Firestore catalog_services")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Log.e(tag, "Error pushing service ${service.id} to Firestore: ${e.message}")
            false
        }
    }

    override suspend fun deleteModel(id: String): Boolean {
        fallbackSource.deleteModel(id)
        val firestore = getAuthenticatedFirestore() ?: return true
        val docRef = firestore.collection("catalog_models").document(id)
        return try {
            docRef.delete().awaitTask()
            Log.d(tag, "Deleted model $id from Firestore catalog_models")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Log.e(tag, "Error deleting model $id from Firestore: ${e.message}")
            false
        }
    }

    override suspend fun deleteService(id: String): Boolean {
        fallbackSource.deleteService(id)
        val firestore = getAuthenticatedFirestore() ?: return true
        val docRef = firestore.collection("catalog_services").document(id)
        return try {
            docRef.delete().awaitTask()
            Log.d(tag, "Deleted service $id from Firestore catalog_services")
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Log.e(tag, "Error deleting service $id from Firestore: ${e.message}")
            false
        }
    }

    override suspend fun fetchRemoteBrands(): List<BrandEntity> {
        val firestore = getAuthenticatedFirestore() ?: return fallbackSource.fetchRemoteBrands()
        return try {
            val snapshot = firestore.collection("catalog_brands")
                .whereEqualTo("isActive", true)
                .get()
                .awaitTask()
            if (snapshot.isEmpty) {
                fallbackSource.fetchRemoteBrands()
            } else {
                snapshot.documents.mapNotNull { doc ->
                    try {
                        BrandEntity(
                            id = doc.id,
                            name = doc.getString("name") ?: "Brand",
                            shortCode = doc.getString("shortCode") ?: "BRD",
                            brandColorHex = doc.getLong("brandColorHex") ?: 0xFF1E293B,
                            textColorHex = doc.getLong("textColorHex") ?: 0xFFFFFFFF,
                            sortOrder = (doc.getLong("sortOrder") ?: 99L).toInt(),
                            isActive = doc.getBoolean("isActive") ?: true,
                            lastUpdated = doc.getLong("lastUpdated") ?: System.currentTimeMillis()
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "catalog_brands")
            Log.w(tag, "Firestore fetchRemoteBrands failed, using local fallback: ${e.message}")
            fallbackSource.fetchRemoteBrands()
        }
    }

    override suspend fun pushBrand(brand: BrandEntity): Boolean {
        fallbackSource.pushBrand(brand)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeId = brand.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "brand_${System.currentTimeMillis()}" }
        val safeName = brand.name.trim().let { if (it.length < 2) "Brand" else it }.take(60)
        val docRef = firestore.collection("catalog_brands").document(safeId)
        return try {
            val existing = docRef.get().awaitTask()
            val common = mapOf(
                "name" to safeName,
                "shortCode" to brand.shortCode.trim().ifBlank { "BRD" }.take(16),
                "brandColorHex" to brand.brandColorHex,
                "textColorHex" to brand.textColorHex,
                "sortOrder" to brand.sortOrder.coerceIn(0, 10000).toLong(),
                "isActive" to brand.isActive,
                "lastUpdated" to brand.lastUpdated.coerceAtLeast(0L)
            )
            if (!existing.exists()) {
                docRef.set(
                    common + mapOf(
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                docRef.update(
                    common + mapOf("updatedAt" to FieldValue.serverTimestamp())
                ).awaitTask()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Log.e(tag, "Error pushing brand $safeId to Firestore: ${e.message}")
            false
        }
    }

    override suspend fun deleteBrand(id: String): Boolean {
        fallbackSource.deleteBrand(id)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeId = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "brand_item" }
        val docRef = firestore.collection("catalog_brands").document(safeId)
        return try {
            docRef.delete().awaitTask()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            false
        }
    }

    override suspend fun fetchRemoteDeviceServices(): List<DeviceServiceEntity> {
        val firestore = getAuthenticatedFirestore() ?: return fallbackSource.fetchRemoteDeviceServices()
        return try {
            val snapshot = firestore.collection("catalog_device_services")
                .whereEqualTo("isActive", true)
                .get()
                .awaitTask()
            if (snapshot.isEmpty) {
                fallbackSource.fetchRemoteDeviceServices()
            } else {
                snapshot.documents.mapNotNull { doc ->
                    try {
                        DeviceServiceEntity(
                            id = doc.id,
                            deviceModelId = doc.getString("deviceModelId") ?: return@mapNotNull null,
                            serviceId = doc.getString("serviceId") ?: return@mapNotNull null,
                            serviceTitle = doc.getString("serviceTitle") ?: "Repair Service",
                            serviceSubtitle = doc.getString("serviceSubtitle") ?: "",
                            tagText = doc.getString("tagText") ?: "Popular Fix",
                            warrantyText = doc.getString("warrantyText") ?: "6 Months Warranty",
                            cost = (doc.getLong("cost") ?: 999L).toInt(),
                            turnaroundMinutes = (doc.getLong("turnaroundMinutes") ?: 30L).toInt(),
                            iconKey = doc.getString("iconKey") ?: "build",
                            isActive = doc.getBoolean("isActive") ?: true
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "catalog_device_services")
            Log.w(tag, "Firestore fetchRemoteDeviceServices failed, using fallback: ${e.message}")
            fallbackSource.fetchRemoteDeviceServices()
        }
    }

    override suspend fun pushDeviceService(entity: DeviceServiceEntity): Boolean {
        fallbackSource.pushDeviceService(entity)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeDocId = entity.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = firestore.collection("catalog_device_services").document(safeDocId)
        return try {
            val existing = docRef.get().awaitTask()
            val common = mapOf(
                "deviceModelId" to entity.deviceModelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80),
                "serviceId" to entity.serviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80),
                "serviceTitle" to entity.serviceTitle.trim().ifBlank { "Repair Service" }.take(120),
                "serviceSubtitle" to entity.serviceSubtitle.trim().take(600),
                "tagText" to entity.tagText.trim().take(60),
                "warrantyText" to entity.warrantyText.trim().take(80),
                "cost" to entity.cost.coerceIn(49, 500000).toLong(),
                "turnaroundMinutes" to entity.turnaroundMinutes.coerceIn(5, 1440).toLong(),
                "iconKey" to entity.iconKey.trim().ifBlank { "build" }.take(60),
                "isActive" to entity.isActive,
                "lastUpdated" to System.currentTimeMillis()
            )
            if (!existing.exists()) {
                docRef.set(
                    common + mapOf(
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                docRef.update(
                    common + mapOf("updatedAt" to FieldValue.serverTimestamp())
                ).awaitTask()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Log.e(tag, "Error pushing device service ${entity.id} to Firestore: ${e.message}")
            false
        }
    }

    override suspend fun deleteDeviceService(id: String): Boolean {
        fallbackSource.deleteDeviceService(id)
        val firestore = getAuthenticatedFirestore() ?: return true
        val safeDocId = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = firestore.collection("catalog_device_services").document(safeDocId)
        return try {
            docRef.delete().awaitTask()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            false
        }
    }
}

/**
 * Repository layer managing data synchronization between the Room database
 * and the remote Firebase backend for repair services and device models.
 */
class FirebaseSyncRepository(
    private val database: RepairDatabase,
    private val remoteSource: FirebaseRemoteCatalogSource = FirestoreRemoteCatalogSource(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val brandDao = database.brandDao()
    private val deviceModelDao = database.deviceModelDao()
    private val repairServiceDao = database.repairServiceDao()
    private val deviceServiceDao = database.deviceServiceDao()

    private val _syncStatus = MutableStateFlow<CatalogSyncStatus>(CatalogSyncStatus.Idle())
    val syncStatus: StateFlow<CatalogSyncStatus> = _syncStatus.asStateFlow()

    private val _lastSyncedTimestamp = MutableStateFlow<Long>(System.currentTimeMillis())
    val lastSyncedTimestamp: StateFlow<Long> = _lastSyncedTimestamp.asStateFlow()

    fun getLocalDeviceModels(): Flow<List<DeviceModel>> = deviceModelDao.getAllModels()

    fun getLocalRepairServices(): Flow<List<RepairService>> = repairServiceDao.getAllRepairServices()

    fun getLocalBrands(): Flow<List<BrandEntity>> = brandDao.getAllBrands()

    fun getLocalDeviceServices(): Flow<List<DeviceServiceEntity>> = deviceServiceDao.getAllDeviceServices()

    suspend fun synchronizeWithRemoteFirebase(): Result<SyncSummary> = withContext(ioDispatcher) {
        _syncStatus.value = CatalogSyncStatus.Syncing("Synchronizing catalog with Firebase...")
        try {
            val remoteBrands = remoteSource.fetchRemoteBrands()
            val remoteModels = remoteSource.fetchRemoteModels()
            val remoteServices = remoteSource.fetchRemoteServices()
            val remoteDeviceServices = remoteSource.fetchRemoteDeviceServices()

            var brandsSyncedCount = 0
            for (remoteBrand in remoteBrands) {
                val localBrand = brandDao.getBrandById(remoteBrand.id)
                if (localBrand == null || remoteBrand.lastUpdated >= localBrand.lastUpdated) {
                    brandDao.insertBrand(remoteBrand)
                    brandsSyncedCount++
                } else {
                    remoteSource.pushBrand(localBrand)
                }
            }

            var modelsSyncedCount = 0
            for (remoteModel in remoteModels) {
                val localModel = deviceModelDao.getModelById(remoteModel.id)
                if (localModel == null || remoteModel.lastUpdated >= localModel.lastUpdated) {
                    deviceModelDao.insertModel(remoteModel)
                    modelsSyncedCount++
                } else {
                    remoteSource.pushModel(localModel)
                }
            }

            var servicesSyncedCount = 0
            for (remoteService in remoteServices) {
                val localService = repairServiceDao.getRepairServiceById(remoteService.id)
                if (localService == null || remoteService.lastUpdated >= localService.lastUpdated) {
                    repairServiceDao.insertRepairService(remoteService)
                    servicesSyncedCount++
                } else {
                    remoteSource.pushService(localService)
                }
            }

            var deviceServicesSyncedCount = 0
            for (remoteDs in remoteDeviceServices) {
                val localDs = deviceServiceDao.getDeviceServiceByIdSync(remoteDs.id)
                if (localDs == null) {
                    deviceServiceDao.insertDeviceService(remoteDs)
                    deviceServicesSyncedCount++
                }
            }

            val timestamp = System.currentTimeMillis()
            _lastSyncedTimestamp.value = timestamp
            _syncStatus.value = CatalogSyncStatus.Success(
                syncedModelsCount = modelsSyncedCount,
                syncedServicesCount = servicesSyncedCount,
                timestamp = timestamp,
                syncedBrandsCount = brandsSyncedCount,
                syncedDeviceServicesCount = deviceServicesSyncedCount
            )

            Result.success(
                SyncSummary(
                    modelsAddedOrUpdated = modelsSyncedCount,
                    servicesAddedOrUpdated = servicesSyncedCount,
                    timestamp = timestamp,
                    success = true,
                    brandsAddedOrUpdated = brandsSyncedCount,
                    deviceServicesAddedOrUpdated = deviceServicesSyncedCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val errorMsg = e.message ?: "Failed to synchronize with remote Firebase backend"
            _syncStatus.value = CatalogSyncStatus.Error(errorMsg)
            Result.failure(e)
        }
    }

    suspend fun addOrUpdateBrand(brand: BrandEntity) = withContext(ioDispatcher) {
        val updated = brand.copy(lastUpdated = System.currentTimeMillis())
        brandDao.insertBrand(updated)
        remoteSource.pushBrand(updated)
        _lastSyncedTimestamp.value = System.currentTimeMillis()
    }

    suspend fun toggleBrandActive(brandId: String, isActive: Boolean) = withContext(ioDispatcher) {
        val ts = System.currentTimeMillis()
        brandDao.updateBrandActiveStatus(brandId, isActive, ts)
        val local = brandDao.getBrandById(brandId)
        if (local != null) {
            remoteSource.pushBrand(local)
        }
    }

    suspend fun deleteBrand(brandId: String) = withContext(ioDispatcher) {
        brandDao.deleteBrandById(brandId)
        remoteSource.deleteBrand(brandId)
    }

    suspend fun addOrUpdateDeviceService(entity: DeviceServiceEntity) = withContext(ioDispatcher) {
        deviceServiceDao.insertDeviceService(entity)
        remoteSource.pushDeviceService(entity)
        _lastSyncedTimestamp.value = System.currentTimeMillis()
    }

    suspend fun pushAllDeviceServicesForService(serviceId: String, entities: List<DeviceServiceEntity>) = withContext(ioDispatcher) {
        if (entities.isNotEmpty()) {
            deviceServiceDao.insertDeviceServices(entities)
            entities.forEach { remoteSource.pushDeviceService(it) }
            _lastSyncedTimestamp.value = System.currentTimeMillis()
        }
    }

    suspend fun deleteDeviceService(id: String) = withContext(ioDispatcher) {
        deviceServiceDao.deleteDeviceServiceById(id)
        remoteSource.deleteDeviceService(id)
    }

    suspend fun addOrUpdateDeviceModel(model: DeviceModel) = withContext(ioDispatcher) {
        val updatedModel = model.copy(lastUpdated = System.currentTimeMillis())
        deviceModelDao.insertModel(updatedModel)
        remoteSource.pushModel(updatedModel)
        _lastSyncedTimestamp.value = System.currentTimeMillis()
    }

    suspend fun updateModelPrice(id: String, newPrice: Int) = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        deviceModelDao.updatePrice(id, newPrice, timestamp)
        val model = deviceModelDao.getModelById(id)
        if (model != null) {
            remoteSource.pushModel(model)
        }
    }

    suspend fun toggleModelActive(id: String, isActive: Boolean) = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        deviceModelDao.updateActiveStatus(id, isActive, timestamp)
        val model = deviceModelDao.getModelById(id)
        if (model != null) {
            remoteSource.pushModel(model)
        }
    }

    suspend fun deleteDeviceModel(id: String) = withContext(ioDispatcher) {
        deviceModelDao.deleteModelById(id)
        remoteSource.deleteModel(id)
    }

    suspend fun syncDeviceServicesForService(serviceId: String) = withContext(ioDispatcher) {
        val entities = deviceServiceDao.getServicesByServiceIdSync(serviceId)
        entities.forEach { remoteSource.pushDeviceService(it) }
        if (entities.isNotEmpty()) {
            _lastSyncedTimestamp.value = System.currentTimeMillis()
        }
    }

    suspend fun addOrUpdateRepairService(service: RepairService) = withContext(ioDispatcher) {
        val updatedService = service.copy(lastUpdated = System.currentTimeMillis())
        repairServiceDao.insertRepairService(updatedService)
        remoteSource.pushService(updatedService)
        _lastSyncedTimestamp.value = System.currentTimeMillis()
    }

    suspend fun updateServiceCost(id: String, newCost: Int) = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        repairServiceDao.updateServiceCost(id, newCost, timestamp)
        val service = repairServiceDao.getRepairServiceById(id)
        if (service != null) {
            remoteSource.pushService(service)
        }
        syncDeviceServicesForService(id)
    }

    suspend fun toggleServiceActive(id: String, isActive: Boolean) = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        repairServiceDao.updateActiveStatus(id, isActive, timestamp)
        val service = repairServiceDao.getRepairServiceById(id)
        if (service != null) {
            remoteSource.pushService(service)
        }
        syncDeviceServicesForService(id)
    }

    suspend fun deleteRepairService(id: String) = withContext(ioDispatcher) {
        val linked = deviceServiceDao.getServicesByServiceIdSync(id)
        linked.forEach { remoteSource.deleteDeviceService(it.id) }
        deviceServiceDao.deleteByServiceId(id)
        repairServiceDao.deleteRepairServiceById(id)
        remoteSource.deleteService(id)
    }
}
