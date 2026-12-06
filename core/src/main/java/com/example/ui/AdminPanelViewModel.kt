package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.BookingStatus
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import com.example.data.model.TechnicianItem
import com.example.data.repository.CatalogSyncStatus
import com.example.data.repository.RepairRepository
import com.example.data.repository.SyncSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI State for the Add Device Model Form
 */
data class AddModelFormState(
    val name: String = "",
    val brandId: String = "apple",
    val modelNumber: String = "",
    val price: String = "",
    val deviceType: DeviceType = DeviceType.PHONE,
    val isAvailable: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * UI State for the Add Repair Service Form
 */
data class AddServiceFormState(
    val title: String = "",
    val description: String = "",
    val cost: String = "",
    val turnaroundMinutes: String = "30",
    val warrantyMonths: String = "6",
    val category: String = "screen",
    val tagText: String = "Genuine Fix",
    val iconKey: String = "screen",
    val isAvailable: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * ViewModel managing the state of the Admin Panel list for real-time updates.
 * Observes local Room database flows, remote Firebase synchronization states,
 * and handles live CRUD operations and form validations.
 */
class AdminPanelViewModel(
    val repository: RepairRepository
) : ViewModel() {

    // 1. Reactive Room StateFlows
    val allModels: StateFlow<List<DeviceModelItem>> = repository.allModelsFlow
    val repairIssues: StateFlow<List<RepairIssueItem>> = repository.repairIssuesFlow
    val repairServicesCatalog: StateFlow<List<RepairService>> = repository.repairServicesCatalog
    val serviceableAreas: StateFlow<List<ServiceableAreaEntity>> = repository.serviceableAreas
    val bookings: StateFlow<List<RepairBooking>> = repository.bookings
    val warrantyClaims: StateFlow<List<com.example.data.model.WarrantyClaimItem>> = repository.warrantyClaims
    val brandsFlow: StateFlow<List<BrandItem>> = repository.brandsFlow
    val allBrandEntitiesFlow: StateFlow<List<BrandEntity>> = repository.allBrandEntitiesFlow
    val techniciansFlow: StateFlow<List<TechnicianItem>> = repository.techniciansFlow
    val deviceServicesFlow: StateFlow<List<AssociatedServiceItem>> = repository.deviceServicesFlow
    val brands: List<BrandItem> get() = brandsFlow.value
    val technicians: List<TechnicianItem> get() = techniciansFlow.value

    // 2. Firebase Sync Status & Media Refresh
    val catalogSyncStatus: StateFlow<CatalogSyncStatus> = repository.catalogSyncStatus
    val proofPhotoSyncVersion: StateFlow<Int> = repository.proofPhotoSyncVersion

    // 3. Search & Filter States
    private val _modelSearchQuery = MutableStateFlow("")
    val modelSearchQuery: StateFlow<String> = _modelSearchQuery.asStateFlow()

    private val _selectedBrandFilter = MutableStateFlow<String?>("all")
    val selectedBrandFilter: StateFlow<String?> = _selectedBrandFilter.asStateFlow()

    private val _serviceSearchQuery = MutableStateFlow("")
    val serviceSearchQuery: StateFlow<String> = _serviceSearchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>("all")
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    // 4. Filtered Lists for Real-time List Rendering
    val filteredModels: StateFlow<List<DeviceModelItem>> = combine(
        allModels,
        _modelSearchQuery,
        _selectedBrandFilter
    ) { models, query, brand ->
        models.filter { model ->
            val matchesBrand = brand == null || brand == "all" || model.brandId.equals(brand, ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                    model.name.contains(query, ignoreCase = true) ||
                    model.modelNumber.contains(query, ignoreCase = true)
            matchesBrand && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, repository.allModels)

    val filteredServices: StateFlow<List<RepairIssueItem>> = combine(
        repairIssues,
        _serviceSearchQuery,
        _selectedCategoryFilter
    ) { services, query, category ->
        services.filter { service ->
            val matchesCat = category == null || category == "all" ||
                    service.iconKey.equals(category, ignoreCase = true) ||
                    (category == "display" && service.iconKey == "screen")
            val matchesQuery = query.isBlank() ||
                    service.title.contains(query, ignoreCase = true) ||
                    service.subtitle.contains(query, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, repository.repairIssues)

    // 5. Add Entity Form States
    private val _addModelForm = MutableStateFlow(AddModelFormState())
    val addModelForm: StateFlow<AddModelFormState> = _addModelForm.asStateFlow()

    private val _addServiceForm = MutableStateFlow(AddServiceFormState())
    val addServiceForm: StateFlow<AddServiceFormState> = _addServiceForm.asStateFlow()

    // Filter Controls
    fun onModelSearchQueryChanged(query: String) {
        _modelSearchQuery.value = query
    }

    fun onBrandFilterChanged(brandId: String?) {
        _selectedBrandFilter.value = brandId
    }

    fun onServiceSearchQueryChanged(query: String) {
        _serviceSearchQuery.value = query
    }

    fun onCategoryFilterChanged(category: String?) {
        _selectedCategoryFilter.value = category
    }

    // Add Device Model Form Field Handlers
    fun updateModelNameInput(name: String) {
        _addModelForm.update { it.copy(name = name, errorMessage = null) }
    }

    fun updateModelBrandInput(brandId: String) {
        _addModelForm.update { it.copy(brandId = brandId) }
    }

    fun updateModelNumberInput(modelNumber: String) {
        _addModelForm.update { it.copy(modelNumber = modelNumber, errorMessage = null) }
    }

    fun updateModelPriceInput(price: String) {
        val clean = price.filter { it.isDigit() }
        _addModelForm.update { it.copy(price = clean, errorMessage = null) }
    }

    fun updateModelDeviceType(type: DeviceType) {
        _addModelForm.update { it.copy(deviceType = type) }
    }

    fun updateModelAvailability(isAvailable: Boolean) {
        _addModelForm.update { it.copy(isAvailable = isAvailable) }
    }

    /**
     * Submits new DeviceModel entity to Room database and initiates network sync to Firebase Firestore.
     */
    fun submitDeviceModel(onSuccess: () -> Unit = {}) {
        val current = _addModelForm.value
        val name = current.name.trim()
        val modelNumber = current.modelNumber.trim()
        val priceInt = current.price.toIntOrNull()

        if (name.isBlank()) {
            _addModelForm.update { it.copy(errorMessage = "Please enter device model name") }
            return
        }
        if (modelNumber.isBlank()) {
            _addModelForm.update { it.copy(errorMessage = "Please enter model number or code (e.g. A3106)") }
            return
        }
        if (priceInt == null || priceInt <= 0) {
            _addModelForm.update { it.copy(errorMessage = "Please enter a valid starting price greater than ₹0") }
            return
        }

        _addModelForm.update { it.copy(isSubmitting = true, errorMessage = null) }
        try {
            repository.addCustomModel(
                name = name,
                brandId = current.brandId,
                modelNumber = modelNumber,
                startingPrice = priceInt,
                deviceType = current.deviceType
            )
            _addModelForm.update {
                AddModelFormState(successMessage = "Device model '$name' saved to Room & synced to Firebase!")
            }
            onSuccess()
        } catch (e: Exception) {
            _addModelForm.update {
                it.copy(isSubmitting = false, errorMessage = "Failed to add model: ${e.message}")
            }
        }
    }

    // Add Repair Service Form Field Handlers
    fun updateServiceTitleInput(title: String) {
        _addServiceForm.update { it.copy(title = title, errorMessage = null) }
    }

    fun updateServiceDescriptionInput(description: String) {
        _addServiceForm.update { it.copy(description = description, errorMessage = null) }
    }

    fun updateServiceCostInput(cost: String) {
        val clean = cost.filter { it.isDigit() }
        _addServiceForm.update { it.copy(cost = clean, errorMessage = null) }
    }

    fun updateServiceTurnaroundInput(minutes: String) {
        val clean = minutes.filter { it.isDigit() }
        _addServiceForm.update { it.copy(turnaroundMinutes = clean, errorMessage = null) }
    }

    fun updateServiceWarrantyInput(months: String) {
        val clean = months.filter { it.isDigit() }
        _addServiceForm.update { it.copy(warrantyMonths = clean, errorMessage = null) }
    }

    fun updateServiceCategoryInput(category: String) {
        val icon = when (category) {
            "screen" -> "screen"
            "battery" -> "battery"
            "charging" -> "charging"
            "camera" -> "camera"
            "speaker" -> "speaker"
            "back_panel" -> "back_panel"
            else -> "build"
        }
        _addServiceForm.update { it.copy(category = category, iconKey = icon) }
    }

    fun updateServiceTagInput(tagText: String) {
        _addServiceForm.update { it.copy(tagText = tagText) }
    }

    fun updateServiceAvailability(isAvailable: Boolean) {
        _addServiceForm.update { it.copy(isAvailable = isAvailable) }
    }

    /**
     * Submits new RepairService entity to Room database and initiates network sync to Firebase Firestore.
     */
    fun submitRepairService(onSuccess: () -> Unit = {}) {
        val current = _addServiceForm.value
        val title = current.title.trim()
        val description = current.description.trim()
        val costInt = current.cost.toIntOrNull()
        val turnaroundInt = current.turnaroundMinutes.toIntOrNull() ?: 30
        val warrantyInt = current.warrantyMonths.toIntOrNull() ?: 6

        if (title.isBlank()) {
            _addServiceForm.update { it.copy(errorMessage = "Please enter repair service title") }
            return
        }
        if (description.isBlank()) {
            _addServiceForm.update { it.copy(errorMessage = "Please enter service description / symptoms") }
            return
        }
        if (costInt == null || costInt <= 0) {
            _addServiceForm.update { it.copy(errorMessage = "Please enter estimated repair cost in ₹") }
            return
        }

        _addServiceForm.update { it.copy(isSubmitting = true, errorMessage = null) }
        try {
            repository.addCustomService(
                title = title,
                subtitle = description,
                tagText = current.tagText.ifBlank { "Genuine Fix" },
                warrantyText = "$warrantyInt Months Doorstep Warranty",
                cost = costInt,
                turnaroundMinutes = turnaroundInt,
                iconKey = current.iconKey,
                category = current.category,
                warrantyMonths = warrantyInt,
                isActive = current.isAvailable
            )
            _addServiceForm.update {
                AddServiceFormState(successMessage = "Repair service '$title' saved to Room & synced to Firebase!")
            }
            onSuccess()
        } catch (e: Exception) {
            _addServiceForm.update {
                it.copy(isSubmitting = false, errorMessage = "Failed to add service: ${e.message}")
            }
        }
    }

    // Catalog CRUD Operations
    fun updateModelPrice(id: String, newPrice: Int) {
        repository.updateModelPrice(id, newPrice)
    }

    fun toggleModelActive(id: String, isActive: Boolean) {
        repository.toggleModelActive(id, isActive)
    }

    fun deleteModel(id: String) {
        repository.deleteModel(id)
    }

    fun updateServiceDetails(
        issueId: String,
        title: String,
        subtitle: String,
        cost: Int,
        turnaroundMinutes: Int,
        warrantyMonths: Int,
        category: String,
        tagText: String,
        iconKey: String,
        isActive: Boolean
    ) {
        repository.updateServiceDetails(
            issueId = issueId,
            title = title,
            subtitle = subtitle,
            cost = cost,
            turnaroundMinutes = turnaroundMinutes,
            warrantyMonths = warrantyMonths,
            category = category,
            tagText = tagText,
            iconKey = iconKey,
            isActive = isActive
        )
    }

    fun updateServiceCost(id: String, newCost: Int) {
        repository.updateServiceCost(id, newCost)
    }

    fun toggleServiceActive(id: String, isActive: Boolean) {
        repository.toggleServiceActive(id, isActive)
    }

    fun deleteService(id: String) {
        repository.deleteService(id)
    }

    fun addOrUpdateBrand(
        brandId: String? = null,
        name: String,
        shortCode: String,
        brandColorHex: Long,
        textColorHex: Long = 0xFFFFFFFF,
        isActive: Boolean = true
    ) {
        repository.addOrUpdateBrand(
            brandId = brandId,
            name = name,
            shortCode = shortCode,
            brandColorHex = brandColorHex,
            textColorHex = textColorHex,
            isActive = isActive
        )
    }

    fun toggleBrandActive(brandId: String, isActive: Boolean) {
        repository.toggleBrandActive(brandId, isActive)
    }

    fun deleteBrand(brandId: String) {
        repository.deleteBrand(brandId)
    }

    fun upsertDeviceServiceRate(
        deviceModelId: String,
        serviceId: String,
        cost: Int,
        isActive: Boolean
    ) {
        repository.upsertDeviceServiceRate(deviceModelId, serviceId, cost, isActive)
    }

    fun addOrUpdateTechnician(
        uid: String = "",
        name: String,
        phone: String,
        email: String = "",
        specialty: String,
        isActive: Boolean = true,
        existingId: String? = null
    ) {
        repository.addOrUpdateTechnician(
            uid = uid,
            name = name,
            phone = phone,
            email = email,
            specialty = specialty,
            isActive = isActive,
            existingId = existingId
        )
    }

    fun toggleTechnicianActive(idOrUid: String, isActive: Boolean) {
        repository.toggleTechnicianActive(idOrUid, isActive)
    }

    fun deleteTechnician(idOrUid: String) {
        repository.deleteTechnician(idOrUid)
    }

    // Trigger manual synchronization with Firebase Firestore
    fun syncWithFirebase() {
        viewModelScope.launch {
            repository.syncCatalogWithFirebase()
        }
    }

    // Booking & Serviceable Area Operations
    fun updateBookingStatus(id: String, newStatus: BookingStatus, tech: String?) {
        repository.updateBookingStatus(id, newStatus, tech)
    }

    fun assignTechnician(id: String, tech: TechnicianItem) {
        repository.assignTechnician(id, tech)
    }

    fun addServiceableArea(pincode: String, name: String, city: String, minOrder: Int) {
        repository.addServiceableArea(pincode, name, city, minOrder)
    }

    fun toggleAreaStatus(pincode: String, isActive: Boolean) {
        repository.toggleAreaStatus(pincode, isActive)
    }

    fun deleteArea(pincode: String) {
        repository.deleteArea(pincode)
    }

    fun resetFormMessages() {
        _addModelForm.update { it.copy(errorMessage = null, successMessage = null) }
        _addServiceForm.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun updateWarrantyClaimStatus(
        claimId: String,
        newStatus: com.example.data.model.WarrantyClaimStatus,
        resolutionNotes: String
    ) {
        repository.updateWarrantyClaimStatus(claimId, newStatus, resolutionNotes)
    }

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }

    class Factory(private val repository: RepairRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AdminPanelViewModel::class.java)) {
                return AdminPanelViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
