package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BrandWithModelsAndServices
import com.example.data.local.entity.MobileRepairOrderEntity
import com.example.data.local.entity.MobileRepairOrderWithHistory
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.RepairIssueItem
import com.example.data.model.SimpleRepairOrderStatus
import com.example.data.repository.RepairRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    HOME,
    MY_REPAIRS,
    SERVICES,
    BOOK_REPAIR,
    ORDER_TRACKING,
    SUBMIT_REQUEST,
    ACCESSORIES,
    PROFILE
}

class RepairViewModel(
    val repository: RepairRepository = RepairRepository()
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _selectedCity = MutableStateFlow("Delhi NCR")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    // Dialog & sheet states
    private val _showWizardSheet = MutableStateFlow(false)
    val showWizardSheet: StateFlow<Boolean> = _showWizardSheet.asStateFlow()

    // Persistent Booking Wizard State (Allows minimizing to bottom bar across any screen)
    private val _isWizardActive = MutableStateFlow(false)
    val isWizardActive: StateFlow<Boolean> = _isWizardActive.asStateFlow()

    private val _isWizardMinimized = MutableStateFlow(false)
    val isWizardMinimized: StateFlow<Boolean> = _isWizardMinimized.asStateFlow()

    private val _wizardStep = MutableStateFlow(1)
    val wizardStep: StateFlow<Int> = _wizardStep.asStateFlow()

    private val _wizardBrandId = MutableStateFlow("")
    val wizardBrandId: StateFlow<String> = _wizardBrandId.asStateFlow()

    private val _wizardModel = MutableStateFlow<DeviceModelItem?>(repository.selectedModel.value)
    val wizardModel: StateFlow<DeviceModelItem?> = _wizardModel.asStateFlow()

    private val _wizardDeviceType = MutableStateFlow(com.example.data.model.DeviceType.PHONE)
    val wizardDeviceType: StateFlow<com.example.data.model.DeviceType> = _wizardDeviceType.asStateFlow()

    private val _wizardIssueIds = MutableStateFlow<Set<String>>(setOf("issue_screen"))
    val wizardIssueIds: StateFlow<Set<String>> = _wizardIssueIds.asStateFlow()

    private val _wizardIsInspection = MutableStateFlow(false)
    val wizardIsInspection: StateFlow<Boolean> = _wizardIsInspection.asStateFlow()

    private val _wizardCustomerNote = MutableStateFlow("")
    val wizardCustomerNote: StateFlow<String> = _wizardCustomerNote.asStateFlow()

    private val _wizardAlternatePhone = MutableStateFlow("")
    val wizardAlternatePhone: StateFlow<String> = _wizardAlternatePhone.asStateFlow()

    private val _wizardLandmark = MutableStateFlow("")
    val wizardLandmark: StateFlow<String> = _wizardLandmark.asStateFlow()

    private val _wizardIssueDetails = MutableStateFlow<Map<String, String>>(emptyMap())
    val wizardIssueDetails: StateFlow<Map<String, String>> = _wizardIssueDetails.asStateFlow()

    private val _wizardDate = MutableStateFlow(com.example.util.BookingScheduleHelper.defaultTomorrowDate())
    val wizardDate: StateFlow<String> = _wizardDate.asStateFlow()

    private val _wizardSlot = MutableStateFlow(com.example.util.BookingScheduleHelper.DEFAULT_BOOKING_SLOT)
    val wizardSlot: StateFlow<String> = _wizardSlot.asStateFlow()

    private val _wizardCouponCode = MutableStateFlow<String?>(null)
    val wizardCouponCode: StateFlow<String?> = _wizardCouponCode.asStateFlow()

    private val _isInspectionBooking = MutableStateFlow(false)
    val isInspectionBooking: StateFlow<Boolean> = _isInspectionBooking.asStateFlow()

    private val _showSerialGuideDialog = MutableStateFlow(false)
    val showSerialGuideDialog: StateFlow<Boolean> = _showSerialGuideDialog.asStateFlow()

    private val _showOffersDialog = MutableStateFlow(false)
    val showOffersDialog: StateFlow<Boolean> = _showOffersDialog.asStateFlow()

    private val _bookingSuccessMessage = MutableStateFlow<String?>(null)
    val bookingSuccessMessage: StateFlow<String?> = _bookingSuccessMessage.asStateFlow()

    // Admin Mode & Permission Rationale Dialog States
    private val _isAdminMode = MutableStateFlow(false)
    val isAdminMode: StateFlow<Boolean> = _isAdminMode.asStateFlow()

    private val _showLocationRationaleDialog = MutableStateFlow(false)
    val showLocationRationaleDialog: StateFlow<Boolean> = _showLocationRationaleDialog.asStateFlow()

    private val _showUnsupportedAreaDialog = MutableStateFlow(false)
    val showUnsupportedAreaDialog: StateFlow<Boolean> = _showUnsupportedAreaDialog.asStateFlow()

    fun showUnsupportedAreaNotice() {
        _showUnsupportedAreaDialog.value = true
    }

    fun dismissUnsupportedAreaDialog() {
        _showUnsupportedAreaDialog.value = false
    }

    val serviceEligibility: StateFlow<com.example.data.model.ServiceEligibility> = repository.serviceEligibility
    val proofPhotoSyncVersionFlow: StateFlow<Int> = repository.proofPhotoSyncVersion

    fun detectLocationWithFusedProvider(context: android.content.Context) {
        viewModelScope.launch {
            repository.detectAndVerifyLocationWithFused(context)
        }
    }

    private val _permissionRequestTrigger = MutableStateFlow(0)
    val permissionRequestTrigger: StateFlow<Int> = _permissionRequestTrigger.asStateFlow()

    // Filtered models state - reactively updates whenever brand, device type, search query, or allModels changes
    val filteredModels: StateFlow<List<DeviceModelItem>> = combine(
        repository.selectedBrandId,
        repository.selectedDeviceType,
        repository.searchQuery,
        repository.allModelsFlow
    ) { brandId, deviceType, query, _ ->
        repository.getFilteredModels(brandId, deviceType, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val brandsFlow: StateFlow<List<BrandItem>> = repository.brandsFlow
    val categorizedServicesCatalogFlow: StateFlow<List<BrandWithModelsAndServices>> =
        repository.categorizedServicesCatalogFlow
    val catalogSearchQueryFlow: StateFlow<String> = repository.catalogSearchQueryFlow
    val searchedCategorizedCatalogFlow: StateFlow<List<BrandWithModelsAndServices>> =
        repository.searchedCategorizedCatalogFlow
    val mobileRepairOrdersFlow: StateFlow<List<MobileRepairOrderWithHistory>> =
        repository.mobileRepairOrdersFlow
    val allModelsFlow: StateFlow<List<DeviceModelItem>> = repository.allModelsFlow
    val repairIssuesFlow: StateFlow<List<RepairIssueItem>> = repository.repairIssuesFlow
    val repairServicesCatalogFlow: StateFlow<List<com.example.data.local.entity.RepairService>> =
        repository.repairServicesCatalog
    val discountCodesFlow: StateFlow<List<com.example.data.model.OfferItem>> = repository.discountCodesFlow
    val deviceServicesFlow: StateFlow<List<com.example.data.model.AssociatedServiceItem>> = repository.deviceServicesFlow
    val customerReviewsFlow: StateFlow<List<com.example.data.model.CustomerReviewItem>> = repository.customerReviewsFlow
    val warrantyClaims: StateFlow<List<com.example.data.model.WarrantyClaimItem>> = repository.warrantyClaims

    fun submitCustomerReview(
        customerName: String,
        location: String,
        deviceModelId: String,
        deviceModelName: String,
        brandId: String,
        serviceId: String,
        serviceTitle: String,
        rating: Int,
        reviewText: String,
        turnaroundMinutes: Int = 30
    ) {
        repository.submitCustomerReview(
            customerName = customerName,
            location = location,
            deviceModelId = deviceModelId,
            deviceModelName = deviceModelName,
            brandId = brandId,
            serviceId = serviceId,
            serviceTitle = serviceTitle,
            rating = rating,
            reviewText = reviewText,
            turnaroundMinutes = turnaroundMinutes
        )
    }

    fun upvoteReviewHelpful(reviewId: String) {
        repository.upvoteReviewHelpful(reviewId)
    }

    fun deleteCustomerReview(reviewId: String) {
        repository.deleteCustomerReview(reviewId)
    }

    fun getReviewsForModel(modelId: String): List<com.example.data.model.CustomerReviewItem> {
        return repository.getReviewsForModel(modelId)
    }

    fun getReviewsForModelAndService(modelId: String, serviceId: String): List<com.example.data.model.CustomerReviewItem> {
        return repository.getReviewsForModelAndService(modelId, serviceId)
    }

    fun resolveModelAndBrandForReview(modelName: String): Pair<String, String> {
        return repository.resolveModelAndBrandForReview(modelName)
    }

    fun inferServiceIdFromTitle(serviceTitle: String): String {
        return repository.inferServiceIdFromTitle(serviceTitle)
    }

    fun getWikiInfoForModel(model: DeviceModelItem): com.example.data.model.DeviceRepairWikiInfo {
        return repository.getWikiInfoForModel(model)
    }

    fun addCustomModel(
        name: String,
        brandId: String,
        modelNumber: String,
        startingPrice: Int,
        deviceType: com.example.data.model.DeviceType = com.example.data.model.DeviceType.PHONE
    ) {
        repository.addCustomModel(name, brandId, modelNumber, startingPrice, deviceType)
    }

    fun updateModelPrice(id: String, newPrice: Int) {
        repository.updateModelPrice(id, newPrice)
    }

    fun toggleModelActive(id: String, active: Boolean) {
        repository.toggleModelActive(id, active)
    }

    fun deleteModel(id: String) {
        repository.deleteModel(id)
    }

    fun addCustomService(
        title: String,
        subtitle: String,
        tagText: String,
        warrantyText: String,
        cost: Int,
        turnaroundMinutes: Int,
        iconKey: String
    ) {
        repository.addCustomService(title, subtitle, tagText, warrantyText, cost, turnaroundMinutes, iconKey)
    }

    fun updateServiceCost(id: String, newCost: Int) {
        repository.updateServiceCost(id, newCost)
    }

    fun toggleServiceActive(id: String, active: Boolean) {
        repository.toggleServiceActive(id, active)
    }

    fun deleteService(id: String) {
        repository.deleteService(id)
    }

    fun addDiscountCode(
        code: String,
        title: String,
        description: String,
        discountAmount: Int,
        discountType: String = "FLAT",
        minOrderValue: Int = 499
    ) {
        repository.addDiscountCode(code, title, description, discountAmount, discountType, minOrderValue)
    }

    fun updateDiscountCode(code: String, newAmount: Int, description: String) {
        repository.updateDiscountCode(code, newAmount, description)
    }

    fun toggleDiscountCodeActive(code: String, isActive: Boolean) {
        repository.toggleDiscountCodeActive(code, isActive)
    }

    fun deleteDiscountCode(code: String) {
        repository.deleteDiscountCode(code)
    }

    fun getAssociatedServicesForDevice(deviceModelId: String): List<com.example.data.model.AssociatedServiceItem> {
        return repository.getAssociatedServicesForDevice(deviceModelId)
    }

    fun setTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun updateCatalogSearchQuery(query: String) {
        repository.updateCatalogSearchQuery(query)
    }

    fun openServicesCatalog() {
        _currentTab.value = AppTab.SERVICES
    }

    fun openOrderStatusTracking() {
        _currentTab.value = AppTab.ORDER_TRACKING
    }

    private val _bookFormPrefillBrand = MutableStateFlow("")
    val bookFormPrefillBrand: StateFlow<String> = _bookFormPrefillBrand.asStateFlow()

    private val _bookFormPrefillModel = MutableStateFlow("")
    val bookFormPrefillModel: StateFlow<String> = _bookFormPrefillModel.asStateFlow()

    private val _bookFormPrefillIssue = MutableStateFlow("")
    val bookFormPrefillIssue: StateFlow<String> = _bookFormPrefillIssue.asStateFlow()

    private val _bookFormPrefillServiceTitle = MutableStateFlow("")
    val bookFormPrefillServiceTitle: StateFlow<String> = _bookFormPrefillServiceTitle.asStateFlow()

    private val _bookFormPrefillPrice = MutableStateFlow(0)
    val bookFormPrefillPrice: StateFlow<Int> = _bookFormPrefillPrice.asStateFlow()

    private val _submitRequestIsInspection = MutableStateFlow(false)
    val submitRequestIsInspection: StateFlow<Boolean> = _submitRequestIsInspection.asStateFlow()

    private val _submitRequestCouponCode = MutableStateFlow<String?>(null)
    val submitRequestCouponCode: StateFlow<String?> = _submitRequestCouponCode.asStateFlow()

    fun openBookRepairForm(
        brandName: String = "",
        modelName: String = "",
        serviceTitle: String = "",
        issueDescription: String = "",
        estimatedPrice: Int = 0
    ) {
        _bookFormPrefillBrand.value = brandName
        _bookFormPrefillModel.value = modelName
        _bookFormPrefillServiceTitle.value = serviceTitle
        _bookFormPrefillIssue.value = issueDescription
        _bookFormPrefillPrice.value = estimatedPrice
        _currentTab.value = AppTab.BOOK_REPAIR
    }

    fun submitMobileRepairOrder(
        deviceBrand: String,
        deviceModel: String,
        issueDescription: String,
        preferredAppointmentTime: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        selectedServiceTitle: String = "",
        estimatedPrice: Int = 0
    ): MobileRepairOrderEntity {
        val order = repository.submitMobileRepairOrder(
            deviceBrand = deviceBrand,
            deviceModel = deviceModel,
            issueDescription = issueDescription,
            preferredAppointmentTime = preferredAppointmentTime,
            customerName = customerName,
            customerPhone = customerPhone,
            customerAddress = customerAddress,
            selectedServiceTitle = selectedServiceTitle,
            estimatedPrice = estimatedPrice
        )
        _bookingSuccessMessage.value = "Repair order ${order.orderId} booked (${order.status}) and saved in Room!"
        _currentTab.value = AppTab.ORDER_TRACKING
        return order
    }

    fun updateRepairOrderSimpleStatus(
        orderId: String,
        nextStatus: SimpleRepairOrderStatus,
        statusNote: String = ""
    ) {
        repository.updateRepairOrderSimpleStatus(
            orderId = orderId,
            nextStatus = nextStatus,
            statusNote = statusNote
        )
    }

    fun openSubmitRequestScreen(
        inspectionOnly: Boolean = false,
        couponCode: String? = null
    ) {
        _submitRequestIsInspection.value = inspectionOnly
        if (!couponCode.isNullOrBlank()) {
            _submitRequestCouponCode.value = couponCode
            _wizardCouponCode.value = couponCode
        }
        val activeModel = repository.selectedModel.value
        val activeBrand = activeModel?.brandId?.takeIf { it.isNotBlank() }
            ?: repository.selectedBrandId.value.ifBlank { repository.brands.firstOrNull()?.id ?: "apple" }
        _wizardBrandId.value = activeBrand
        _wizardModel.value = activeModel
        _wizardIsInspection.value = inspectionOnly
        _wizardIssueIds.value = repository.selectedIssueIds.value
        _currentTab.value = AppTab.SUBMIT_REQUEST
    }

    fun openSubmitRequestForService(model: DeviceModelItem, serviceId: String) {
        repository.selectModel(model)
        val roomServices = repository.repairServicesCatalog.value
        val matchedIssue = repository.repairIssues.firstOrNull { it.id == serviceId }
        val resolvedRoomServiceId = roomServices.firstOrNull { it.id == serviceId }?.id
            ?: matchedIssue?.let { issue ->
                roomServices.firstOrNull { svc ->
                    svc.iconKey.equals(issue.iconKey, ignoreCase = true) ||
                        svc.category.equals(issue.iconKey, ignoreCase = true) ||
                        svc.title.contains(issue.title, ignoreCase = true) ||
                        issue.title.contains(svc.title, ignoreCase = true)
                }?.id
            }
            ?: serviceId
        val resolvedSet = setOf(resolvedRoomServiceId)
        repository.setIssues(resolvedSet)
        _submitRequestIsInspection.value = false
        _wizardBrandId.value = model.brandId.ifBlank { repository.brands.firstOrNull()?.id ?: "apple" }
        _wizardModel.value = model
        _wizardDeviceType.value = model.deviceType
        _wizardIssueIds.value = resolvedSet
        _wizardIsInspection.value = false
        val brandLabel = repository.brands.firstOrNull { it.id == model.brandId }?.name ?: model.brandId
        _bookFormPrefillBrand.value = brandLabel
        _bookFormPrefillModel.value = model.name
        _bookFormPrefillServiceTitle.value = matchedIssue?.title ?: ""
        _bookFormPrefillIssue.value = matchedIssue?.title ?: ""
        _bookFormPrefillPrice.value = matchedIssue?.estimatedCost ?: model.startingPrice
        _currentTab.value = AppTab.SUBMIT_REQUEST
    }

    fun selectCity(city: String) {
        _selectedCity.value = city
    }

    fun openWizard(inspectionOnly: Boolean = false) {
        if (!_isWizardActive.value) {
            _isWizardActive.value = true
            _isWizardMinimized.value = false
            _isInspectionBooking.value = inspectionOnly
            _wizardIsInspection.value = inspectionOnly
            val model = repository.selectedModel.value
            val resolvedBrandId = repository.selectedBrandId.value
                .ifBlank { model?.brandId ?: "" }
                .ifBlank { repository.brands.firstOrNull()?.id ?: "apple" }
            _wizardBrandId.value = resolvedBrandId
            _wizardModel.value = model
            _wizardDeviceType.value = repository.selectedDeviceType.value
            _wizardIssueIds.value = repository.selectedIssueIds.value.ifEmpty { setOf("issue_screen") }
            _wizardDate.value = com.example.util.BookingScheduleHelper.defaultTomorrowDate()
            _wizardSlot.value = com.example.util.BookingScheduleHelper.DEFAULT_BOOKING_SLOT
            _wizardStep.value = if (model != null && (repository.selectedIssueIds.value.isNotEmpty() || inspectionOnly)) 3 else 1
        } else {
            // Unminimize and expand
            _isWizardMinimized.value = false
        }
        _showWizardSheet.value = true
    }

    fun openWizardForService(model: DeviceModelItem, serviceId: String) {
        openSubmitRequestForService(model, serviceId)
    }

    fun applyCouponAndOpenWizard(couponCode: String) {
        _wizardCouponCode.value = couponCode
        _submitRequestCouponCode.value = couponCode
        closeOffers()
        openSubmitRequestScreen(inspectionOnly = false, couponCode = couponCode)
    }

    fun minimizeWizard() {
        if (_isWizardActive.value) {
            _isWizardMinimized.value = true
            _showWizardSheet.value = false
        }
    }

    fun expandWizard() {
        if (_isWizardActive.value) {
            _isWizardMinimized.value = false
            _showWizardSheet.value = true
        } else {
            openWizard(inspectionOnly = false)
        }
    }

    fun closeWizardCompletely() {
        _isWizardActive.value = false
        _isWizardMinimized.value = false
        _showWizardSheet.value = false
        _wizardCouponCode.value = null
        _wizardDate.value = com.example.util.BookingScheduleHelper.defaultTomorrowDate()
        _wizardSlot.value = com.example.util.BookingScheduleHelper.DEFAULT_BOOKING_SLOT
    }

    fun closeWizard() {
        // When user scrolls/swipes down or touches outside, minimize to bottom bar
        minimizeWizard()
    }

    fun updateWizardStep(step: Int) {
        _wizardStep.value = step
    }

    fun updateWizardBrand(brandId: String) {
        _wizardBrandId.value = brandId
    }

    fun updateWizardDeviceType(deviceType: com.example.data.model.DeviceType) {
        _wizardDeviceType.value = deviceType
    }

    fun updateWizardModel(model: DeviceModelItem?) {
        _wizardModel.value = model
    }

    fun clearSelectedDevice() {
        repository.clearSelectedDevice()
    }

    fun updateWizardIssues(issueIds: Set<String>) {
        _wizardIssueIds.value = issueIds
    }

    fun updateWizardCustomerNote(note: String) {
        _wizardCustomerNote.value = note
    }

    fun updateWizardAlternatePhone(phone: String) {
        _wizardAlternatePhone.value = phone
    }

    fun updateWizardLandmark(landmark: String) {
        _wizardLandmark.value = landmark
    }

    fun updateWizardIssueDetail(issueId: String, detail: String) {
        _wizardIssueDetails.value = _wizardIssueDetails.value + (issueId to detail)
    }

    fun updateWizardDateTime(date: String, slot: String) {
        _wizardDate.value = date
        _wizardSlot.value = slot
    }

    fun openSerialGuide() {
        _showSerialGuideDialog.value = true
    }

    fun closeSerialGuide() {
        _showSerialGuideDialog.value = false
    }

    fun openOffers() {
        _showOffersDialog.value = true
    }

    fun closeOffers() {
        _showOffersDialog.value = false
    }

    fun confirmWizardBooking(
        brandName: String,
        modelName: String,
        selectedIssues: List<RepairIssueItem>,
        isInspection: Boolean,
        name: String,
        phone: String,
        address: String,
        date: String,
        slot: String,
        customerNote: String = "",
        alternatePhone: String = "",
        landmark: String = "",
        issuesDetails: String = "",
        customPrice: Int? = null,
        appliedCouponCode: String? = null,
        discountAmount: Int = 0,
        paymentMethod: String = com.example.data.model.PaymentMethodOption.PAY_AFTER_SERVICE.displayName,
        paymentReference: String = "",
        selectedAccessories: List<String> = emptyList()
    ) {
        val booking = repository.createBooking(
            customerName = name,
            phone = phone,
            address = address,
            scheduledDate = date,
            timeSlot = slot,
            isInspectionOnly = isInspection,
            customBrandName = brandName,
            customModelName = modelName,
            customIssues = selectedIssues,
            customerNote = customerNote,
            alternatePhone = alternatePhone,
            landmark = landmark,
            issuesDetails = issuesDetails,
            customPrice = customPrice,
            appliedCouponCode = appliedCouponCode,
            discountAmount = discountAmount,
            paymentMethod = paymentMethod,
            paymentReference = paymentReference,
            selectedAccessories = selectedAccessories
        )
        closeWizardCompletely()
        val successSuffix = if (!appliedCouponCode.isNullOrBlank()) " (Coupon $appliedCouponCode applied: ₹$discountAmount saved!)" else ""
        _bookingSuccessMessage.value = "Repair booked successfully! ID: ${booking.bookingId}$successSuffix. Saved in Room DB."
        _currentTab.value = AppTab.MY_REPAIRS
    }

    fun clearCart() {
        repository.clearCart()
    }

    fun updateCustomerProfile(name: String, phone: String, address: String) {
        repository.updateCustomerProfile(name, phone, address)
    }

    fun logCustomerContact(bookingId: String, note: String) {
        repository.logCustomerContact(bookingId, note)
    }

    fun dismissSuccessMessage() {
        _bookingSuccessMessage.value = null
    }

    fun setAdminMode(active: Boolean) {
        _isAdminMode.value = active
    }

    fun promptLocationPermission() {
        _showLocationRationaleDialog.value = true
    }

    fun dismissLocationRationale() {
        _showLocationRationaleDialog.value = false
    }

    fun triggerPermissionRequest() {
        _showLocationRationaleDialog.value = false
        _permissionRequestTrigger.value += 1
    }

    fun rescheduleBooking(bookingId: String, newDate: String, newSlot: String) {
        repository.rescheduleBooking(bookingId, newDate, newSlot)
    }

    fun cancelBooking(bookingId: String, reason: String) {
        repository.cancelBooking(bookingId, reason)
    }

    fun submitRating(bookingId: String, rating: Int) {
        repository.submitRating(bookingId, rating)
    }

    fun submitWarrantyClaim(bookingId: String, issueDescription: String): Pair<Boolean, String> {
        return repository.submitWarrantyClaim(bookingId, issueDescription)
    }

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }

    class Factory(private val repository: RepairRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RepairViewModel(repository) as T
        }
    }
}
