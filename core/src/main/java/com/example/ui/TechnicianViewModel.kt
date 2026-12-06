package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BookingStatus
import com.example.data.model.RepairBooking
import com.example.data.model.SyncHistoryItem
import com.example.data.model.TechnicianItem
import com.example.data.repository.BookingDetailSyncState
import com.example.data.repository.RepairRepository
import com.example.util.RepairAlertItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TechnicianViewModel(
    val repository: RepairRepository,
    val activeTechnicianUid: String = "",
    val activeTechnicianName: String = "",
    val isFleetLead: Boolean = false
) : ViewModel() {

    val techniciansFlow: StateFlow<List<TechnicianItem>> = repository.techniciansFlow
    val technicians: List<TechnicianItem> get() = techniciansFlow.value
    val dispatchAlerts: StateFlow<List<RepairAlertItem>> = repository.dispatchAlerts

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<BookingStatus?>(null)
    val selectedStatusFilter: StateFlow<BookingStatus?> = _selectedStatusFilter.asStateFlow()

    private val _selectedTechFilter = MutableStateFlow(
        if (isFleetLead) ALL_TECH_FILTER else activeTechnicianName
    )
    val selectedTechFilter: StateFlow<String> = _selectedTechFilter.asStateFlow()

    private val _selectedBookingId = MutableStateFlow<String?>(null)
    val selectedBookingId: StateFlow<String?> = _selectedBookingId.asStateFlow()

    private val _showSettingsScreen = MutableStateFlow(false)
    val showSettingsScreen: StateFlow<Boolean> = _showSettingsScreen.asStateFlow()

    private val _showSyncHistoryScreen = MutableStateFlow(false)
    val showSyncHistoryScreen: StateFlow<Boolean> = _showSyncHistoryScreen.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _manualRefreshTrigger = MutableStateFlow(0)
    private val _isRefreshingDetail = MutableStateFlow(false)
    val isRefreshingDetail: StateFlow<Boolean> = _isRefreshingDetail.asStateFlow()

    val autoPushNotificationsEnabled: StateFlow<Boolean> = repository.autoPushNotificationsEnabled
    val manualForceOfflineSyncEnabled: StateFlow<Boolean> = repository.manualForceOfflineSyncEnabled
    val pendingOfflineSyncCount: StateFlow<Int> = repository.pendingOfflineSyncCount
    val isManualSyncing: StateFlow<Boolean> = repository.isManualSyncing
    val lastOfflineSyncMessage: StateFlow<String?> = repository.lastOfflineSyncMessage
    val syncHistory: StateFlow<List<SyncHistoryItem>> = repository.syncHistory
    val proofPhotoSyncVersion: StateFlow<Int> = repository.proofPhotoSyncVersion

    val assignedBookings: StateFlow<List<RepairBooking>> = combine(
        repository.bookings,
        _selectedTechFilter
    ) { allBookings, techFilter ->
        allBookings.filter { booking ->
            val belongsToActiveTech = isFleetLead ||
                (activeTechnicianUid.isNotBlank() && booking.technicianUid == activeTechnicianUid) ||
                (activeTechnicianName.isNotBlank() && booking.technicianName.equals(activeTechnicianName, ignoreCase = true))

            val matchesDropdown = techFilter.isBlank() ||
                techFilter == ALL_TECH_FILTER ||
                booking.technicianName.equals(techFilter, ignoreCase = true)

            belongsToActiveTech && matchesDropdown
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Highlights the highest-priority active doorstep job on the technician's dashboard.
     */
    val activeJobForDashboard: StateFlow<RepairBooking?> = assignedBookings
        .map { jobs ->
            jobs.filter {
                it.status != BookingStatus.COMPLETED && it.status != BookingStatus.CANCELLED
            }.minWithOrNull(
                compareBy<RepairBooking> { statusPriority(it.status) }
                    .thenByDescending { it.bookingTimestamp }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val filteredBookings: StateFlow<List<RepairBooking>> = combine(
        assignedBookings,
        _searchQuery,
        _selectedStatusFilter
    ) { jobs, query, statusFilter ->
        val cleanQuery = query.trim()
        jobs.filter { job ->
            val matchesStatus = statusFilter == null || job.status == statusFilter
            val matchesQuery = cleanQuery.isBlank() ||
                job.bookingId.contains(cleanQuery, ignoreCase = true) ||
                job.customerName.contains(cleanQuery, ignoreCase = true) ||
                job.brandName.contains(cleanQuery, ignoreCase = true) ||
                job.deviceModelName.contains(cleanQuery, ignoreCase = true) ||
                job.address.contains(cleanQuery, ignoreCase = true) ||
                job.landmark.contains(cleanQuery, ignoreCase = true) ||
                job.issuesSummary.contains(cleanQuery, ignoreCase = true) ||
                job.issuesDetails.contains(cleanQuery, ignoreCase = true) ||
                job.customerNote.contains(cleanQuery, ignoreCase = true) ||
                job.selectedAccessories.any { it.contains(cleanQuery, ignoreCase = true) } ||
                job.selectedIssues.any { it.title.contains(cleanQuery, ignoreCase = true) }
            matchesStatus && matchesQuery
        }.sortedWith(
            compareBy<RepairBooking> { statusPriority(it.status) }
                .thenByDescending { it.bookingTimestamp }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val selectedBooking: StateFlow<RepairBooking?> = combine(
        repository.bookings,
        _selectedBookingId
    ) { allBookings, targetId ->
        if (targetId == null) null else allBookings.firstOrNull { it.bookingId == targetId }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val bookingDetailState: StateFlow<BookingDetailSyncState?> = combine(
        _selectedBookingId,
        _manualRefreshTrigger
    ) { targetId, _ -> targetId }
        .flatMapLatest { bookingId ->
            if (bookingId == null) {
                flowOf(null)
            } else {
                combine(
                    repository.observeBookingDetail(bookingId),
                    repository.bookings
                ) { syncState, allBookings ->
                    val inMemoryBooking = allBookings.firstOrNull { it.bookingId == bookingId }
                    when (syncState) {
                        is BookingDetailSyncState.Ready -> {
                            if (!syncState.isLiveFromFirestore && inMemoryBooking != null) {
                                syncState.copy(booking = inMemoryBooking)
                            } else {
                                syncState
                            }
                        }

                        is BookingDetailSyncState.Error -> {
                            if (inMemoryBooking != null) {
                                BookingDetailSyncState.Ready(
                                    booking = inMemoryBooking,
                                    isLiveFromFirestore = false,
                                    lastSyncedAtMillis = inMemoryBooking.lastSyncedAtMillis,
                                    syncBannerMessage = "Offline Room Cache"
                                )
                            } else {
                                syncState
                            }
                        }

                        BookingDetailSyncState.Loading -> {
                            if (inMemoryBooking != null) {
                                BookingDetailSyncState.Ready(
                                    booking = inMemoryBooking,
                                    isLiveFromFirestore = false,
                                    lastSyncedAtMillis = inMemoryBooking.lastSyncedAtMillis,
                                    syncBannerMessage = "Syncing latest details from Firestore..."
                                )
                            } else {
                                syncState
                            }
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun statusPriority(status: BookingStatus): Int = when (status) {
        BookingStatus.IN_PROGRESS -> 0
        BookingStatus.OUT_FOR_SERVICE -> 1
        BookingStatus.ASSIGNED -> 2
        BookingStatus.SCHEDULED -> 3
        BookingStatus.COMPLETED -> 4
        BookingStatus.CANCELLED -> 5
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onStatusFilterChanged(status: BookingStatus?) {
        _selectedStatusFilter.value = status
    }

    fun onTechFilterChanged(techName: String) {
        _selectedTechFilter.value = techName
    }

    fun openJobDetail(bookingId: String) {
        _showSyncHistoryScreen.value = false
        _showSettingsScreen.value = false
        _selectedBookingId.value = bookingId
    }

    fun closeJobDetail() {
        _selectedBookingId.value = null
    }

    fun openSettings() {
        _showSyncHistoryScreen.value = false
        _showSettingsScreen.value = true
    }

    fun closeSettings() {
        _showSyncHistoryScreen.value = false
        _showSettingsScreen.value = false
    }

    fun openSyncHistory() {
        _showSyncHistoryScreen.value = true
    }

    fun closeSyncHistory() {
        _showSyncHistoryScreen.value = false
    }

    fun clearSyncHistory() {
        repository.clearSyncHistory()
        _feedbackMessage.value = "Cleared offline sync history log."
    }

    fun toggleAutoPushNotifications(enabled: Boolean) {
        repository.setAutoPushNotificationsEnabled(enabled)
        _feedbackMessage.value = if (enabled) {
            "Automatic push notifications enabled for job dispatches & updates."
        } else {
            "Automatic push notifications muted."
        }
    }

    fun toggleManualOfflineSync(enabled: Boolean) {
        repository.setManualForceOfflineSyncEnabled(enabled)
        if (enabled) {
            forceSyncPendingUpdates(triggerSource = "Manual Sync Toggle")
        } else {
            _feedbackMessage.value = "Manual force-sync toggle turned off."
        }
    }

    fun forceSyncPendingUpdates(triggerSource: String = "Manual Force Sync") {
        viewModelScope.launch {
            val result = repository.forceSyncPendingOfflineUpdates(triggerSource = triggerSource)
            _manualRefreshTrigger.value += 1
            result.onSuccess { report ->
                _feedbackMessage.value = report.message
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage
                    ?: "Offline or unable to sync pending updates right now."
            }
        }
    }

    fun refreshSelectedBooking() {
        val bookingId = _selectedBookingId.value ?: return
        viewModelScope.launch {
            _isRefreshingDetail.value = true
            val result = repository.refreshBookingFromFirestore(bookingId)
            _manualRefreshTrigger.value += 1
            _isRefreshingDetail.value = false
            result.onSuccess {
                _feedbackMessage.value = "Synced latest booking details for $bookingId"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Loaded offline Room cache for $bookingId"
            }
        }
    }

    fun updateJobStage(booking: RepairBooking, newStatus: BookingStatus) {
        repository.updateTechnicianJobDetails(
            bookingId = booking.bookingId,
            newStatus = newStatus,
            technicianNotes = booking.technicianNotes,
            proofPhotoUris = booking.proofPhotoUris,
            paymentCollectionStatus = booking.paymentCollectionStatus
        )
        _feedbackMessage.value = "${booking.bookingId} updated to ${newStatus.displayName}"
    }

    fun saveJobDetails(
        booking: RepairBooking,
        notes: String,
        paymentCollectionStatus: String
    ) {
        repository.updateTechnicianJobDetails(
            bookingId = booking.bookingId,
            newStatus = booking.status,
            technicianNotes = notes,
            proofPhotoUris = booking.proofPhotoUris,
            paymentCollectionStatus = paymentCollectionStatus
        )
        _feedbackMessage.value = "Saved notes & payment status (${paymentCollectionStatus}) for ${booking.bookingId}"
    }

    fun addProofPhoto(booking: RepairBooking, photoUri: String) {
        if (photoUri.isBlank()) return
        val updated = (booking.proofPhotoUris + photoUri.trim()).distinct().take(10)
        repository.updateTechnicianJobDetails(
            bookingId = booking.bookingId,
            newStatus = booking.status,
            technicianNotes = booking.technicianNotes,
            proofPhotoUris = updated,
            paymentCollectionStatus = booking.paymentCollectionStatus
        )
        _feedbackMessage.value = "Proof photo attached (${updated.size} total)"
    }

    fun removeProofPhoto(booking: RepairBooking, photoUri: String) {
        val updated = booking.proofPhotoUris.filterNot { it == photoUri }
        repository.updateTechnicianJobDetails(
            bookingId = booking.bookingId,
            newStatus = booking.status,
            technicianNotes = booking.technicianNotes,
            proofPhotoUris = updated,
            paymentCollectionStatus = booking.paymentCollectionStatus
        )
    }

    fun completeJobWithOtp(
        booking: RepairBooking,
        enteredOtp: String,
        notes: String,
        paymentCollectionStatus: String
    ): Boolean {
        val (success, msg) = repository.completeTechnicianJobWithOtp(
            bookingId = booking.bookingId,
            enteredOtp = enteredOtp,
            technicianNotes = notes,
            proofPhotoUris = booking.proofPhotoUris,
            paymentCollectionStatus = paymentCollectionStatus
        )
        _feedbackMessage.value = msg
        if (success) {
            _selectedBookingId.value = null
        }
        return success
    }

    fun dismissFeedback() {
        _feedbackMessage.value = null
    }

    fun dismissAlert(alertId: String) {
        repository.dismissAlert(alertId)
    }

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }

    companion object {
        const val ALL_TECH_FILTER = "All Fleet"
    }

    class Factory(
        private val repository: RepairRepository,
        private val activeTechnicianUid: String = "",
        private val activeTechnicianName: String = "",
        private val isFleetLead: Boolean = false
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TechnicianViewModel::class.java)) {
                return TechnicianViewModel(
                    repository = repository,
                    activeTechnicianUid = activeTechnicianUid,
                    activeTechnicianName = activeTechnicianName,
                    isFleetLead = isFleetLead
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
