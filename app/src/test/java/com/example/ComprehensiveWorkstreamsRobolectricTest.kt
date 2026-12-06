package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.MobileRepairOrderEntity
import com.example.data.local.entity.RepairOrderStatusHistoryEntity
import com.example.data.local.entity.RepairService
import com.example.data.model.BookingStatus
import com.example.data.model.SimpleRepairOrderStatus
import com.example.data.model.SyncAttemptStatus
import com.example.data.repository.RepairRepository
import com.example.ui.AppTab
import com.example.ui.RepairViewModel
import com.example.ui.screens.AdminCatalogScreen
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.ProofPhotoStorageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ComprehensiveWorkstreamsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private val openedRepos = mutableListOf<RepairRepository>()

    private fun newRepo(): RepairRepository {
        return RepairRepository(
            database = db,
            coroutineScope = CoroutineScope(repoJob + Dispatchers.Unconfined),
            firestore = null,
            context = context
        ).also { openedRepos.add(it) }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, RepairDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repoJob = SupervisorJob()
    }

    @After
    fun tearDown() = runBlocking {
        openedRepos.forEach { it.close() }
        openedRepos.clear()
        repoJob.cancelAndJoin()
        db.close()
    }

    @Test
    fun catalogBrandServiceAndPerModelRateCrudUpdatesRoomAndFlows() = runBlocking {
        val repo = newRepo()
        withTimeout(5_000L) {
            while (repo.allModelsFlow.value.isEmpty() || repo.repairIssuesFlow.value.isEmpty()) {
                delay(25L)
            }
        }

        // 1. Brand CRUD
        val createdBrand = repo.addOrUpdateBrand(
            name = "Motorola",
            shortCode = "MOTO",
            brandColorHex = 0xFF0F172A,
            isActive = true
        )
        assertTrue(repo.brandsFlow.value.any { it.id == createdBrand.id && it.name == "Motorola" })
        assertTrue(repo.allBrandEntitiesFlow.value.any { it.id == createdBrand.id })

        repo.toggleBrandActive(createdBrand.id, false)
        assertFalse(repo.brandsFlow.value.any { it.id == createdBrand.id })
        assertTrue(repo.allBrandEntitiesFlow.value.any { it.id == createdBrand.id && !it.isActive })

        repo.deleteBrand(createdBrand.id)
        assertFalse(repo.allBrandEntitiesFlow.value.any { it.id == createdBrand.id })

        // 2. Add Custom Service auto-populates device_services across all models
        val customService = repo.addCustomService(
            title = "Water Damage Ultrasonic Recovery",
            subtitle = "Logic board corrosion ultrasonic clean",
            tagText = "Urgent Fix",
            warrantyText = "3 Months Warranty",
            cost = 1999,
            turnaroundMinutes = 60,
            iconKey = "water",
            category = "water",
            warrantyMonths = 3,
            isActive = true
        )
        val firstModel = repo.allModelsFlow.value.first()
        val autoPopulatedInRoom = withTimeout(5_000L) {
            db.deviceServiceDao().getAllDeviceServices().first { list ->
                list.any { it.serviceId == customService.id && it.deviceModelId == firstModel.id }
            }
        }
        assertTrue(autoPopulatedInRoom.any { it.serviceId == customService.id && it.cost == 1999 })

        // 3. Full Service Details Update
        repo.updateServiceDetails(
            issueId = customService.id,
            title = "Motherboard Liquid Recovery Pro",
            subtitle = "Deep ultrasonic & micro-IC treatment",
            cost = 2499,
            turnaroundMinutes = 75,
            warrantyMonths = 6,
            category = "water",
            tagText = "Best Seller",
            iconKey = "water",
            isActive = true
        )
        val updatedIssueList = withTimeout(5_000L) {
            repo.repairIssuesFlow.first { list ->
                list.any { it.id == customService.id && it.title == "Motherboard Liquid Recovery Pro" }
            }
        }
        val updatedIssue = updatedIssueList.firstOrNull { it.id == customService.id }
        assertNotNull(updatedIssue)
        assertEquals("Motherboard Liquid Recovery Pro", updatedIssue?.title)
        assertEquals(2499, updatedIssue?.estimatedCost)

        // 4. Per-Model Service Rate Override
        repo.upsertDeviceServiceRate(
            deviceModelId = firstModel.id,
            serviceId = customService.id,
            cost = 3199,
            isActive = false
        )
        val overriddenList = withTimeout(5_000L) {
            repo.deviceServicesFlow.first { list ->
                list.any {
                    it.deviceModelId == firstModel.id &&
                        it.serviceId == customService.id &&
                        it.cost == 3199 &&
                        !it.isActive
                }
            }
        }
        val overriddenAssoc = overriddenList.firstOrNull {
            it.deviceModelId == firstModel.id && it.serviceId == customService.id
        }
        assertNotNull(overriddenAssoc)
        assertEquals(3199, overriddenAssoc?.cost)
        assertFalse(overriddenAssoc?.isActive ?: true)
    }

    @Test
    fun bookingLifecycleBidirectionalSyncsMobileRepairOrderAndHistory() = runBlocking {
        val repo = newRepo()
        withTimeout(5_000L) {
            while (repo.allModelsFlow.value.isEmpty()) {
                delay(25L)
            }
        }

        val booking = repo.createBooking(
            customerName = "Kavya Verma",
            phone = "+91 98111 22334",
            address = "Sector 62, Noida",
            scheduledDate = "Tomorrow",
            timeSlot = "10 AM - 12 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 15 Pro",
            customerNote = "Call at gate",
            selectedAccessories = listOf("MagSafe Silicone Case")
        )

        val initialOrder = withTimeout(5_000L) {
            db.mobileRepairOrderDao().observeOrderWithHistory(booking.bookingId).first { it != null }!!
        }
        assertEquals(SimpleRepairOrderStatus.REQUESTED.label, initialOrder.order.status)

        repo.updateBookingStatus(booking.bookingId, BookingStatus.IN_PROGRESS, "Vikram Malhotra")
        val updatedOrder = withTimeout(5_000L) {
            db.mobileRepairOrderDao().observeOrderWithHistory(booking.bookingId).first {
                it != null && it.order.status == SimpleRepairOrderStatus.IN_PROGRESS.label
            }!!
        }
        assertTrue(updatedOrder.statusHistory.any { it.newStatus == SimpleRepairOrderStatus.IN_PROGRESS.label })

        repo.updateRepairOrderSimpleStatus(
            orderId = booking.bookingId,
            nextStatus = SimpleRepairOrderStatus.DELIVERED,
            statusNote = "Delivered cleanly",
            updatedBy = "Admin"
        )
        val deliveredOrder = withTimeout(5_000L) {
            db.mobileRepairOrderDao().observeOrderWithHistory(booking.bookingId).first {
                it != null && it.order.status == SimpleRepairOrderStatus.DELIVERED.label
            }!!
        }
        assertEquals(SimpleRepairOrderStatus.DELIVERED.label, deliveredOrder.order.status)
    }

    @Test
    fun proofPhotoStorageHelperCopiesExternalUriToInternalProofDirectory() = runBlocking {
        val tempInput = File(context.cacheDir, "picker_sample_${System.currentTimeMillis()}.jpg")
        tempInput.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04))

        val copiedUri = ProofPhotoStorageHelper.copyPickerUriToInternalStorage(
            context = context,
            sourceUri = Uri.fromFile(tempInput)
        )
        assertNotNull(copiedUri)
        assertTrue(copiedUri!!.contains("/proof_photos/"))
        assertTrue(ProofPhotoStorageHelper.isReadableLocalPhoto(copiedUri))
        assertFalse(ProofPhotoStorageHelper.isReadableLocalPhoto("/non/existent/proof_missing.jpg"))

        File(Uri.parse(copiedUri).path!!).delete()
        tempInput.delete()
        Unit
    }

    @Test
    fun dynamicTechnicianFleetCrudAndReconnectSyncHistoryRecordCorrectly() = runBlocking {
        val repo = newRepo()
        val createdTech = repo.addOrUpdateTechnician(
            uid = "tech_uid_99",
            name = "Saurabh Chauhan",
            phone = "+91 98999 11223",
            email = "saurabh@repairdekho.in",
            specialty = "Foldable & Hinge Specialist",
            isActive = true
        )
        assertTrue(repo.techniciansFlow.value.any { it.uid == "tech_uid_99" && it.isActive })

        repo.toggleTechnicianActive(createdTech.id, false)
        assertTrue(repo.techniciansFlow.value.any { it.id == createdTech.id && !it.isActive })

        repo.deleteTechnician(createdTech.id)
        assertFalse(repo.techniciansFlow.value.any { it.id == createdTech.id })

        val syncResult = repo.forceSyncPendingOfflineUpdates(triggerSource = "Auto Reconnect Sync")
        assertTrue(syncResult.isSuccess)
        val latestSync = repo.syncHistory.value.firstOrNull()
        assertNotNull(latestSync)
        assertEquals("Auto Reconnect Sync", latestSync?.triggerSource)
        assertEquals(SyncAttemptStatus.SUCCESS, latestSync?.status)
    }

    @Test
    fun adminCatalogAndFleetUiControlsRenderAndOpenDetailModals() = runBlocking {
        val repo = newRepo()
        withTimeout(5_000L) {
            while (
                repo.allModelsFlow.value.isEmpty() ||
                repo.repairIssuesFlow.value.isEmpty() ||
                repo.brandsFlow.value.isEmpty()
            ) {
                delay(25L)
            }
        }
        val sampleModels = repo.allModelsFlow.value.take(2)
        val sampleServices = repo.repairIssuesFlow.value.take(2)
        val sampleBrands = repo.brandsFlow.value.take(2)
        var lastToggledBrandId: String? = null
        var lastToggledServiceId: String? = null

        composeRule.setContent {
            RepairDekhoTheme {
                AdminCatalogScreen(
                    models = sampleModels,
                    services = sampleServices,
                    brands = sampleBrands,
                    allBrandEntities = repo.allBrandEntitiesFlow.value,
                    deviceServices = repo.deviceServicesFlow.value,
                    onAddModel = { _, _, _, _, _ -> },
                    onUpdateModelPrice = { _, _ -> },
                    onToggleModelActive = { _, _ -> },
                    onDeleteModel = {},
                    onAddService = { _, _, _, _, _, _, _ -> },
                    onUpdateServiceCost = { _, _ -> },
                    onToggleServiceActive = { id, _ -> lastToggledServiceId = id },
                    onDeleteService = {},
                    onToggleBrandActive = { id, _ -> lastToggledBrandId = id },
                    onBackClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        val firstModel = sampleModels.first()
        val firstBrand = sampleBrands.first()
        val firstSvc = sampleServices.first()

        // 1. Models tab controls & per-model rate trigger
        composeRule.onNodeWithTag("tab_device_models").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_add_model_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_model_rates_btn_${firstModel.id}").assertIsDisplayed()

        // 2. Brands tab controls & active switch callback
        composeRule.onNodeWithTag("tab_device_brands").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_add_brand_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_brand_card_${firstBrand.id}").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_brand_${firstBrand.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(firstBrand.id, lastToggledBrandId)

        // 3. Services tab controls, edit button & active switch callback
        composeRule.onNodeWithTag("tab_repair_services").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_add_service_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_service_btn_${firstSvc.id}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("switch_service_${firstSvc.id}").performClick()
        composeRule.waitForIdle()
        assertEquals(firstSvc.id, lastToggledServiceId)
    }

    @Test
    fun adminCatalogDisplaysRoomRepairServicesAndForwardsExplicitWarrantyAndCategory() {
        val roomService = RepairService(
            id = "service_custom_room_99",
            title = "TrueTone OLED Recalibration",
            description = "Original display color & brightness sync",
            cost = 2799,
            turnaroundMinutes = 40,
            warrantyMonths = 12,
            category = "display",
            tagText = "Factory Calibrated",
            iconKey = "screen",
            isActive = true
        )
        var capturedTitle = ""
        var capturedCategory = ""
        var capturedWarrantyMonths = -1

        composeRule.setContent {
            RepairDekhoTheme {
                AdminCatalogScreen(
                    models = emptyList(),
                    services = emptyList(),
                    repairServices = listOf(roomService),
                    brands = emptyList(),
                    onAddModel = { _, _, _, _, _ -> },
                    onUpdateModelPrice = { _, _ -> },
                    onToggleModelActive = { _, _ -> },
                    onDeleteModel = {},
                    onAddService = { _, _, _, _, _, _, _ -> },
                    onAddServiceWithDetails = { title, _, _, _, _, _, _, category, warrantyMonths ->
                        capturedTitle = title
                        capturedCategory = category
                        capturedWarrantyMonths = warrantyMonths
                    },
                    onUpdateServiceCost = { _, _ -> },
                    onToggleServiceActive = { _, _ -> },
                    onDeleteService = {},
                    onBackClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_repair_services").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_service_btn_service_custom_room_99").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_add_service_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_service_title_input").performTextInput("Micro-Soldered Charging IC")
        composeRule.onNodeWithTag("add_service_desc_input").performTextInput("Board-level power rail repair")
        composeRule.onNodeWithTag("add_service_cost_input").performTextClearance()
        composeRule.onNodeWithTag("add_service_cost_input").performTextInput("2499")
        composeRule.onNodeWithTag("add_service_mins_input").performTextClearance()
        composeRule.onNodeWithTag("add_service_mins_input").performTextInput("60")
        composeRule.onNodeWithTag("add_service_warranty_months_input").performTextClearance()
        composeRule.onNodeWithTag("add_service_warranty_months_input").performTextInput("12")
        composeRule.onNodeWithTag("confirm_add_service_button").performClick()
        composeRule.waitForIdle()

        assertEquals("Micro-Soldered Charging IC", capturedTitle)
        assertEquals(12, capturedWarrantyMonths)
        assertTrue(capturedCategory.isNotBlank())
    }

    @Test
    fun mergeRemoteStatusHistoryReplacesCloudSyncPlaceholderWithoutDuplicates() = runBlocking {
        val orderDao = db.mobileRepairOrderDao()
        val order = MobileRepairOrderEntity(
            orderId = "RD-77001",
            bookingId = "RD-77001",
            deviceBrand = "Apple",
            deviceModel = "iPhone 15 Pro",
            issueDescription = "Broken OLED screen",
            preferredAppointmentTime = "Tomorrow • 2 PM - 4 PM",
            customerName = "Alice",
            customerPhone = "+91 9876543210",
            customerAddress = "Sector 100, Noida",
            selectedServiceTitle = "OLED Display Replacement",
            estimatedPrice = 3299,
            status = SimpleRepairOrderStatus.DELIVERED.label,
            createdAtMillis = 1750000000000L,
            updatedAtMillis = 1750000200000L
        )
        orderDao.createOrderWithInitialStatus(
            order = order,
            initialNote = "Synced from booking RD-77001",
            updatedBy = "Cloud Sync"
        )

        val remoteTimeline = listOf(
            RepairOrderStatusHistoryEntity(
                orderId = "RD-77001",
                previousStatus = "",
                newStatus = "Requested",
                statusNote = "Order booked by customer",
                updatedBy = "Customer",
                changedAtMillis = 1750000000000L
            ),
            RepairOrderStatusHistoryEntity(
                orderId = "RD-77001",
                previousStatus = "Requested",
                newStatus = "In Progress",
                statusNote = "Technician started repair",
                updatedBy = "Vikram Malhotra",
                changedAtMillis = 1750000060000L
            ),
            RepairOrderStatusHistoryEntity(
                orderId = "RD-77001",
                previousStatus = "In Progress",
                newStatus = "Delivered",
                statusNote = "Completed & Tested",
                updatedBy = "Vikram Malhotra",
                changedAtMillis = 1750000200000L
            )
        )

        // Merge twice to verify idempotency
        orderDao.mergeRemoteStatusHistory("RD-77001", remoteTimeline)
        orderDao.mergeRemoteStatusHistory("RD-77001", remoteTimeline)

        val stored = orderDao.getStatusHistoryForOrderSync("RD-77001")
        assertEquals(3, stored.size)
        assertEquals(listOf("Requested", "In Progress", "Delivered"), stored.map { it.newStatus })
        assertFalse(stored.any { it.updatedBy == "Cloud Sync" })
    }

    @Test
    fun guestModeAllowsRoomCatalogBrowsingAndRedirectsBookingToSignIn() = runBlocking {
        val repo = newRepo()
        val viewModel = RepairViewModel(repo)
        withTimeout(5_000L) {
            while (viewModel.allModelsFlow.value.isEmpty() || viewModel.brandsFlow.value.isEmpty()) {
                delay(25L)
            }
        }
        var signInTriggered = 0

        composeRule.setContent {
            RepairDekhoTheme {
                RepairDekhoApp(
                    viewModel = viewModel,
                    isGuestMode = true,
                    onRequireSignIn = { signInTriggered += 1 }
                )
            }
        }
        composeRule.waitForIdle()

        // Guest skips onboarding gate and sees catalog + Guest Mode banner
        composeRule.onNodeWithTag("guest_mode_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_sign_in_cta").assertIsDisplayed()

        // Tapping booking FAB or My Repairs redirects to Google Sign-In instead of accessing protected tabs
        composeRule.onNodeWithTag("nav_book_repair_fab").performClick()
        composeRule.waitForIdle()
        assertEquals(1, signInTriggered)

        composeRule.onNodeWithTag("nav_tab_my_repairs").performClick()
        composeRule.waitForIdle()
        assertEquals(2, signInTriggered)

        // Browsing Accessories & Services catalog works freely without sign-in
        composeRule.onNodeWithTag("nav_tab_accessories").performClick()
        composeRule.waitForIdle()
        assertEquals(AppTab.ACCESSORIES, viewModel.currentTab.value)
        viewModel.openServicesCatalog()
        composeRule.waitForIdle()
        assertEquals(AppTab.SERVICES, viewModel.currentTab.value)
        assertEquals(2, signInTriggered)
    }

    @Test
    fun proofPhotoStorageHelperEncodesDecodesAndResolvesCrossDeviceCache() = runBlocking {
        val srcBitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        srcBitmap.eraseColor(android.graphics.Color.BLUE)
        val srcFile = File(context.cacheDir, "proof_1750000_abcd1234.jpg")
        srcFile.outputStream().use { out ->
            srcBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
        }
        srcBitmap.recycle()

        val encoded = ProofPhotoStorageHelper.encodeCompressedBase64(context, Uri.fromFile(srcFile).toString())
        assertNotNull(encoded)
        assertTrue(encoded!!.isNotBlank())

        val remoteUriFromOtherDevice = "file:///data/user/0/com.other.device/files/proof_photos/proof_1750000_abcd1234.jpg"
        val extractedId = ProofPhotoStorageHelper.extractPhotoId(remoteUriFromOtherDevice)
        assertEquals("proof_1750000_abcd1234", extractedId)

        val cachedLocalUri = ProofPhotoStorageHelper.saveDecodedCloudPhoto(context, extractedId, encoded)
        assertNotNull(cachedLocalUri)
        assertTrue(ProofPhotoStorageHelper.isCloudCachedPhotoPresent(context, remoteUriFromOtherDevice))

        val resolvedModel = ProofPhotoStorageHelper.resolveDisplayModel(context, remoteUriFromOtherDevice)
        assertTrue(resolvedModel is File)
        assertTrue((resolvedModel as File).exists() && resolvedModel.length() > 0L)
    }

    @Test
    fun repairRepositoryUpdatesAndDeletesLinkedDeviceServicesRows() = runBlocking {
        val repo = newRepo()
        withTimeout(5_000L) {
            while (repo.allModelsFlow.value.isEmpty() || repo.repairIssuesFlow.value.isEmpty()) {
                delay(25L)
            }
        }

        val service = repo.addCustomService(
            title = "Back Glass Laser Replace",
            subtitle = "Precision laser back housing restore",
            tagText = "New",
            warrantyText = "6 Months Warranty",
            cost = 2199,
            turnaroundMinutes = 60,
            iconKey = "body",
            category = "body",
            warrantyMonths = 6,
            isActive = true
        )

        val initialRows = withTimeout(5_000L) {
            db.deviceServiceDao().getAllDeviceServices().first { rows ->
                rows.any { it.serviceId == service.id }
            }.filter { it.serviceId == service.id }
        }
        assertTrue(initialRows.isNotEmpty())
        assertTrue(initialRows.all { it.cost == 2199 && it.isActive })

        repo.updateServiceCost(service.id, 2799)
        val repricedRows = withTimeout(5_000L) {
            db.deviceServiceDao().getAllDeviceServices().first { rows ->
                val matching = rows.filter { it.serviceId == service.id }
                matching.isNotEmpty() && matching.all { it.cost == 2799 }
            }.filter { it.serviceId == service.id }
        }
        assertTrue(repricedRows.all { it.cost == 2799 })

        repo.toggleServiceActive(service.id, false)
        val disabledRows = withTimeout(5_000L) {
            db.deviceServiceDao().getAllDeviceServices().first { rows ->
                val matching = rows.filter { it.serviceId == service.id }
                matching.isNotEmpty() && matching.all { !it.isActive }
            }.filter { it.serviceId == service.id }
        }
        assertTrue(disabledRows.all { !it.isActive })

        repo.deleteService(service.id)
        val remainingRows = withTimeout(5_000L) {
            db.deviceServiceDao().getAllDeviceServices().first { rows ->
                rows.none { it.serviceId == service.id }
            }.filter { it.serviceId == service.id }
        }
        assertTrue(remainingRows.isEmpty())
    }
}
