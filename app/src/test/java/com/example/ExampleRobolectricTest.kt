package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.BookingEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.local.entity.DiscountCodeEntity
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ReviewEntity
import com.example.data.local.entity.UserPreferenceEntity
import com.example.data.model.DeviceType
import com.example.data.repository.CatalogSyncStatus
import com.example.data.repository.FirebaseSyncRepository
import com.example.data.repository.FirestoreRemoteCatalogSource
import com.example.data.repository.InMemoryFirebaseRemoteCatalogSource
import com.example.data.repository.RepairRepository
import com.example.ui.AdminPanelViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class ExampleRobolectricTest {

    private lateinit var db: RepairDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RepairDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `verify app name resource`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("RepairDekho", appName)
    }

    @Test
    fun `verify Room booking persistence`() = runBlocking {
        val booking = BookingEntity(
            bookingId = "RD-TEST1",
            customerName = "Rahul Verma",
            customerPhone = "+91 99999 88888",
            address = "Sector 62, Noida",
            city = "Delhi NCR",
            deviceModelName = "iPhone 15 Pro Max",
            brandName = "Apple",
            issuesSummary = "Broken Screen / Display",
            scheduledDate = "Tomorrow",
            timeSlot = "2:00 PM - 4:00 PM",
            status = "Technician Assigned",
            isInspectionOnly = false,
            totalAmount = 3499,
            technicianName = "Vikram"
        )
        db.bookingDao().insertBooking(booking)

        val count = db.bookingDao().getBookingCount()
        assertEquals(1, count)

        val retrieved = db.bookingDao().getAllBookings().first()
        assertEquals(1, retrieved.size)
        assertEquals("RD-TEST1", retrieved.first().bookingId)
    }

    @Test
    fun `verify Room user preferences persistence`() = runBlocking {
        val prefs = UserPreferenceEntity(
            id = 1,
            lastSelectedCategory = "PHONE",
            lastSelectedBrandId = "samsung",
            lastSelectedModelId = "m_s24u",
            savedName = "Amit Singh",
            savedPhone = "+91 91234 56789",
            savedAddress = "Indirapuram, Ghaziabad",
            savedCity = "Delhi NCR"
        )
        db.userPreferenceDao().savePreferences(prefs)

        val retrieved = db.userPreferenceDao().getUserPreferences()
        assertNotNull(retrieved)
        assertEquals("samsung", retrieved?.lastSelectedBrandId)
        assertEquals("Amit Singh", retrieved?.savedName)
    }

    @Test
    fun `verify repository filters and selection`() {
        val repository = RepairRepository()

        // Apple models filter
        val appleModels = repository.getFilteredModels(brandId = "apple", deviceType = DeviceType.PHONE, query = "")
        assertTrue(appleModels.isNotEmpty())
        assertTrue(appleModels.any { it.name == "iPhone 15 Pro Max" && it.modelNumber == "S/N: A3106" })

        // Search query filter
        val searchResults = repository.getFilteredModels(brandId = "apple", deviceType = DeviceType.PHONE, query = "A3106")
        assertEquals(1, searchResults.size)
        assertEquals("iPhone 15 Pro Max", searchResults.first().name)

        // Universal cross-brand search (e.g. typing S24 even when Apple brand is active)
        val crossBrandResults = repository.getFilteredModels(brandId = "apple", deviceType = DeviceType.PHONE, query = "S24")
        assertTrue(crossBrandResults.isNotEmpty())
        assertTrue(crossBrandResults.any { it.name.contains("Galaxy S24") })

        // Booking creation
        val booking = repository.createBooking(
            customerName = "Nishant Jaat",
            phone = "+91 98765 43210",
            address = "Noida Sector 100",
            scheduledDate = "Tomorrow",
            timeSlot = "2:00 PM - 4:00 PM",
            isInspectionOnly = false
        )
        assertNotNull(booking.bookingId)
        assertTrue(repository.bookings.value.any { it.bookingId == booking.bookingId })
    }

    @Test
    fun `verify ServiceableAreaDao persistence and active filtering`() = runBlocking {
        val area1 = com.example.data.local.entity.ServiceableAreaEntity(
            pincode = "201301",
            areaName = "Sector 100, Noida",
            city = "Delhi NCR",
            isActive = true,
            minOrderValue = 149
        )
        val area2 = com.example.data.local.entity.ServiceableAreaEntity(
            pincode = "302001",
            areaName = "Jaipur City",
            city = "Rajasthan",
            isActive = false,
            minOrderValue = 199
        )

        db.serviceableAreaDao().insertAreas(listOf(area1, area2))

        val count = db.serviceableAreaDao().getAreaCount()
        assertEquals(2, count)

        val retrievedArea = db.serviceableAreaDao().getAreaByPincode("201301")
        assertNotNull(retrievedArea)
        assertEquals("Sector 100, Noida", retrievedArea?.areaName)

        val activeList = db.serviceableAreaDao().getActiveAreas().first()
        assertEquals(1, activeList.size)
        assertEquals("201301", activeList.first().pincode)
    }

    @Test
    fun `verify location permission gating logic for pricing`() {
        val repository = RepairRepository()

        // Initially permission not granted
        repository.setLocationPermissionGranted(false)
        assertEquals(false, repository.isLocationPermissionGranted.value)

        // Grant permission
        repository.setLocationPermissionGranted(true)
        assertEquals(true, repository.isLocationPermissionGranted.value)
    }

    @Test
    fun `verify onboarding serviceability check rules`() {
        val repository = RepairRepository()

        // Test serviceable pincode 201301 (Noida)
        val serviceableResult = repository.completeOnboarding(
            name = "Nishant Jaat",
            phone = "9876543210",
            address = "Sector 100, Noida",
            pincode = "201301"
        )
        assertTrue("Noida 201301 should be serviceable", serviceableResult)
        assertEquals(true, repository.hasCompletedOnboarding.value)
        assertEquals(true, repository.isCurrentAreaServiceable.value)

        // Test unserviceable pincode 302001 (Jaipur)
        val unserviceableResult = repository.completeOnboarding(
            name = "Test User",
            phone = "9876543210",
            address = "Jaipur City",
            pincode = "302001"
        )
        assertEquals("302001 should not be in default NCR serviceable areas", false, unserviceableResult)
        assertEquals(false, repository.isCurrentAreaServiceable.value)
    }

    @Test
    fun `verify admin panel dynamic area addition and toggle in shared database`() = runBlocking {
        val repository = RepairRepository(database = db)

        // Admin adds new pincode 110025 (Okhla)
        repository.addServiceableArea(
            pincode = "110025",
            areaName = "Okhla Phase 3",
            city = "South Delhi",
            minOrder = 149
        )

        // Check if area is immediately registered
        assertTrue(repository.serviceableAreas.value.any { it.pincode == "110025" && it.isActive })

        // Admin toggles area inactive
        repository.toggleAreaStatus("110025", false)
        val updated = repository.serviceableAreas.value.first { it.pincode == "110025" }
        assertEquals(false, updated.isActive)

        // Admin deletes area
        repository.deleteArea("110025")
        assertTrue(repository.serviceableAreas.value.none { it.pincode == "110025" })
    }

    @Test
    fun `verify end to end customer booking with multi-issue descriptions and admin synchronization`() = runBlocking {
        val repository = RepairRepository(database = db)

        // 1. Customer User creates a comprehensive booking
        val screenIssue = repository.repairIssues.first { it.id == "issue_screen" }
        val batteryIssue = repository.repairIssues.first { it.id == "issue_battery" }
        val issuesList = listOf(screenIssue, batteryIssue)

        val booking = repository.createBooking(
            customerName = "Nishant Jaat",
            phone = "+91 98765 43210",
            address = "Flat 402, Lotus Tower",
            scheduledDate = "Tomorrow",
            timeSlot = "2:00 PM - 4:00 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 15 Pro Max",
            customIssues = issuesList,
            customerNote = "Call before ringing doorbell, baby sleeping",
            alternatePhone = "+91 91234 56789",
            landmark = "Opposite Metro Pillar 128",
            issuesDetails = "Screen: Green line on display | Battery: Draining fast in 2 hours"
        )

        // 2. Verify Booking correctly stored in DB
        assertNotNull(booking.bookingId)
        val storedBookings = repository.bookings.value
        val retrieved = storedBookings.find { it.bookingId == booking.bookingId }
        assertNotNull(retrieved)
        assertEquals("Nishant Jaat", retrieved?.customerName)
        assertEquals("+91 98765 43210", retrieved?.customerPhone)
        assertEquals("+91 91234 56789", retrieved?.alternatePhone)
        assertEquals("Opposite Metro Pillar 128", retrieved?.landmark)
        assertEquals("Call before ringing doorbell, baby sleeping", retrieved?.customerNote)
        assertEquals("Screen: Green line on display | Battery: Draining fast in 2 hours", retrieved?.issuesDetails)
        assertEquals(2, retrieved?.selectedIssues?.size)
        assertEquals(0, retrieved?.callCount)

        // 3. Admin user opens Admin Panel, logs a call contact
        repository.logCustomerContact(
            bookingId = booking.bookingId,
            note = "Called primary phone, customer confirmed 3 PM visit at Gate 2"
        )

        val updatedAfterCall = repository.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(1, updatedAfterCall.callCount)
        assertEquals("Called primary phone, customer confirmed 3 PM visit at Gate 2", updatedAfterCall.lastContactNote)

        // 4. Admin assigns technician and updates status
        val tech = repository.technicians.first()
        repository.assignTechnician(booking.bookingId, tech)
        repository.updateBookingStatus(booking.bookingId, com.example.data.model.BookingStatus.OUT_FOR_SERVICE, tech.name)

        val updatedAfterDispatch = repository.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.OUT_FOR_SERVICE, updatedAfterDispatch.status)
        assertEquals(tech.name, updatedAfterDispatch.technicianName)

        // 5. Customer submits rating upon completion
        repository.updateBookingStatus(booking.bookingId, com.example.data.model.BookingStatus.COMPLETED, tech.name)
        repository.submitRating(booking.bookingId, 5)

        val completedBooking = repository.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.COMPLETED, completedBooking.status)
        assertEquals(5, completedBooking.rating)
    }

    @Test
    fun `verify customer booking cancellation with reason`() = runBlocking {
        val repository = RepairRepository(database = db)

        val booking = repository.createBooking(
            customerName = "Rahul Sharma",
            phone = "+91 99887 76655",
            address = "Sector 18, Noida",
            scheduledDate = "Today",
            timeSlot = "5:00 PM - 7:00 PM",
            isInspectionOnly = true
        )

        // Customer cancels booking
        repository.cancelBooking(booking.bookingId, "Travelling out of city urgently")

        val cancelled = repository.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.CANCELLED, cancelled.status)
        assertEquals("Travelling out of city urgently", cancelled.cancellationReason)
    }

    @Test
    fun `verify booking sheet minimize and persistent bottom bar lifecycle`() {
        val repository = RepairRepository(database = db)
        repository.setLocationPermissionGranted(true)
        val viewModel = com.example.ui.RepairViewModel(repository = repository)

        // 1. Initial State: No wizard active
        assertEquals(false, viewModel.isWizardActive.value)
        assertEquals(false, viewModel.isWizardMinimized.value)
        assertEquals(false, viewModel.showWizardSheet.value)

        // 2. User opens booking wizard (e.g. from Home or model click)
        viewModel.openWizard(inspectionOnly = false)
        assertEquals(true, viewModel.isWizardActive.value)
        assertEquals(false, viewModel.isWizardMinimized.value)
        assertEquals(true, viewModel.showWizardSheet.value)

        // User advances to Step 4 and adds a note
        viewModel.updateWizardStep(4)
        viewModel.updateWizardCustomerNote("Please ring bell twice")
        assertEquals(4, viewModel.wizardStep.value)
        assertEquals("Please ring bell twice", viewModel.wizardCustomerNote.value)

        // 3. User swipes/scrolls down the bottom sheet -> Sheet minimizes instead of closing
        viewModel.closeWizard() // triggers minimizeWizard()
        assertEquals(true, viewModel.isWizardActive.value)
        assertEquals(true, viewModel.isWizardMinimized.value)
        assertEquals(false, viewModel.showWizardSheet.value)

        // 4. User navigates to other tabs (Accessories, My Repairs, Profile)
        viewModel.setTab(com.example.ui.AppTab.ACCESSORIES)
        assertEquals(com.example.ui.AppTab.ACCESSORIES, viewModel.currentTab.value)
        // Minimized bar remains active so customer sees it across any page
        assertEquals(true, viewModel.isWizardActive.value)
        assertEquals(true, viewModel.isWizardMinimized.value)

        // 5. User taps "Resume" on minimized bar -> Re-expands with Step 4 & note intact
        viewModel.expandWizard()
        assertEquals(true, viewModel.showWizardSheet.value)
        assertEquals(false, viewModel.isWizardMinimized.value)
        assertEquals(4, viewModel.wizardStep.value)
        assertEquals("Please ring bell twice", viewModel.wizardCustomerNote.value)

        // 6. User clicks explicit close ('X') button -> Closes completely
        viewModel.closeWizardCompletely()
        assertEquals(false, viewModel.isWizardActive.value)
        assertEquals(false, viewModel.isWizardMinimized.value)
        assertEquals(false, viewModel.showWizardSheet.value)
    }

    @Test
    fun `verify Room dynamic DeviceModel persistence and CRUD`() = runBlocking {
        val model = com.example.data.local.entity.DeviceModelEntity(
            id = "test_ip16pm",
            brandId = "apple",
            name = "iPhone 16 Pro Max",
            modelNumber = "A3296",
            deviceType = "PHONE",
            startingPrice = 3999,
            isActive = true
        )

        db.deviceModelDao().insertModel(model)
        assertEquals(1, db.deviceModelDao().getModelCount())

        val retrieved = db.deviceModelDao().getAllModels().first()
        assertEquals(1, retrieved.size)
        assertEquals("iPhone 16 Pro Max", retrieved.first().name)
        assertEquals(3999, retrieved.first().startingPrice)

        // Update price
        db.deviceModelDao().updatePrice("test_ip16pm", 4499)
        val updated = db.deviceModelDao().getAllModels().first()
        assertEquals(4499, updated.first().startingPrice)

        // Toggle active
        db.deviceModelDao().updateActiveStatus("test_ip16pm", false)
        val activeList = db.deviceModelDao().getActiveModels().first()
        assertTrue(activeList.isEmpty())

        // Delete
        db.deviceModelDao().deleteModelById("test_ip16pm")
        assertEquals(0, db.deviceModelDao().getModelCount())
    }

    @Test
    fun `verify Room dynamic RepairIssue persistence and CRUD`() = runBlocking {
        val issue = com.example.data.local.entity.RepairIssueEntity(
            id = "test_motherboard",
            title = "Motherboard Chip Repair",
            subtitle = "Short circuit and power IC diagnostics",
            tagText = "Advanced Fix",
            warrantyText = "6 Months Warranty",
            estimatedCost = 2499,
            turnaroundMinutes = 45,
            iconKey = "motherboard",
            isActive = true
        )

        db.repairIssueDao().insertIssue(issue)
        assertEquals(1, db.repairIssueDao().getIssueCount())

        val retrieved = db.repairIssueDao().getAllIssues().first()
        assertEquals(1, retrieved.size)
        assertEquals("Motherboard Chip Repair", retrieved.first().title)
        assertEquals(2499, retrieved.first().estimatedCost)

        // Update cost
        db.repairIssueDao().updateCost("test_motherboard", 2799)
        val updated = db.repairIssueDao().getAllIssues().first()
        assertEquals(2799, updated.first().estimatedCost)

        // Toggle active
        db.repairIssueDao().updateActiveStatus("test_motherboard", false)
        val activeList = db.repairIssueDao().getActiveIssues().first()
        assertTrue(activeList.isEmpty())

        // Delete
        db.repairIssueDao().deleteIssueById("test_motherboard")
        assertEquals(0, db.repairIssueDao().getIssueCount())
    }

    @Test
    fun `verify dynamic models and services in RepairRepository and booking flow`() = runBlocking {
        val repository = RepairRepository(database = db)

        // Add custom model in admin
        repository.addCustomModel(
            name = "OnePlus 13 Pro",
            brandId = "oneplus",
            modelNumber = "CPH2609",
            startingPrice = 2899,
            deviceType = DeviceType.PHONE
        )

        val models = repository.allModelsFlow.value
        assertTrue(models.any { it.name == "OnePlus 13 Pro" && it.startingPrice == 2899 })

        // Add custom service in admin
        repository.addCustomService(
            title = "OLED Burn-in Removal",
            subtitle = "Calibrated panel restoration",
            tagText = "Express",
            warrantyText = "1 Year Warranty",
            cost = 1799,
            turnaroundMinutes = 30,
            iconKey = "screen"
        )

        val services = repository.repairIssuesFlow.value
        assertTrue(services.any { it.title == "OLED Burn-in Removal" && it.estimatedCost == 1799 })

        // Book repair with the new dynamic model & service
        val bookedModel = models.first { it.name == "OnePlus 13 Pro" }
        val bookedService = services.first { it.title == "OLED Burn-in Removal" }

        val booking = repository.createBooking(
            customerName = "Nishant Jaat",
            phone = "+91 98765 43210",
            address = "Cyber City, Gurugram",
            scheduledDate = "Tomorrow",
            timeSlot = "10:00 AM - 12:00 PM",
            isInspectionOnly = false,
            customBrandName = "OnePlus",
            customModelName = bookedModel.name,
            customIssues = listOf(bookedService)
        )

        assertNotNull(booking.bookingId)
        assertEquals("OnePlus 13 Pro", booking.deviceModelName)
        assertEquals("OLED Burn-in Removal", booking.selectedIssues.first().title)
        assertEquals(1799, booking.totalAmount)

        // Verify in repository reactive StateFlow
        assertTrue(repository.bookings.value.any { it.bookingId == booking.bookingId && it.deviceModelName == "OnePlus 13 Pro" })

        // Allow background coroutine to complete Room insert
        kotlinx.coroutines.delay(200)

        // Verify stored in Room database
        val savedEntities = db.bookingDao().getAllBookings().first()
        assertTrue(savedEntities.any { it.bookingId == booking.bookingId && it.deviceModelName == "OnePlus 13 Pro" })
    }

    @Test
    fun `verify DiscountCodeDao Room CRUD and repository integration`() = runBlocking {
        // Insert sample discount codes
        val coupon1 = DiscountCodeEntity(
            code = "MEGA500",
            title = "Mega Repair Savings",
            description = "Flat ₹500 off on total order over ₹1999",
            discountAmount = 500,
            discountType = "FLAT",
            minOrderValue = 1999,
            isActive = true
        )
        val coupon2 = DiscountCodeEntity(
            code = "DIWALI20",
            title = "Diwali Festive Offer",
            description = "20% off on all screen replacements",
            discountAmount = 20,
            discountType = "PERCENTAGE",
            minOrderValue = 999,
            isActive = false
        )
        db.discountCodeDao().insertCodes(listOf(coupon1, coupon2))

        val count = db.discountCodeDao().getDiscountCodeCount()
        assertEquals(2, count)

        // Query active codes
        val activeCodes = db.discountCodeDao().getActiveDiscountCodes().first()
        assertEquals(1, activeCodes.size)
        assertEquals("MEGA500", activeCodes.first().code)

        // Update discount code details
        db.discountCodeDao().updateCodeDetails("MEGA500", 600, "Updated ₹600 off")
        val updated = db.discountCodeDao().getDiscountCodeByCode("MEGA500")
        assertNotNull(updated)
        assertEquals(600, updated?.discountAmount)
        assertEquals("Updated ₹600 off", updated?.description)

        // Toggle active status
        db.discountCodeDao().updateActiveStatus("DIWALI20", true)
        val activeAfterToggle = db.discountCodeDao().getActiveDiscountCodes().first()
        assertEquals(2, activeAfterToggle.size)

        // Delete code
        db.discountCodeDao().deleteCode("MEGA500")
        assertEquals(1, db.discountCodeDao().getDiscountCodeCount())
    }

    @Test
    fun `verify DeviceServiceDao Room CRUD and associated services`() = runBlocking {
        // Insert device service associations for iPhone 15 Pro
        val deviceServices = listOf(
            DeviceServiceEntity(
                id = "ds_m_ip15p_screen",
                deviceModelId = "m_ip15p",
                serviceId = "issue_screen",
                serviceTitle = "OLED Screen & Display Replacement",
                serviceSubtitle = "Original Super Retina XDR",
                tagText = "Popular Fix",
                warrantyText = "6 Months Warranty",
                cost = 3299,
                turnaroundMinutes = 30,
                iconKey = "screen",
                isActive = true
            ),
            DeviceServiceEntity(
                id = "ds_m_ip15p_battery",
                deviceModelId = "m_ip15p",
                serviceId = "issue_battery",
                serviceTitle = "High Health Battery Replacement",
                serviceSubtitle = "100% Battery health cycle",
                tagText = "Express Doorstep",
                warrantyText = "3 Months Warranty",
                cost = 1999,
                turnaroundMinutes = 30,
                iconKey = "battery",
                isActive = true
            )
        )
        db.deviceServiceDao().insertDeviceServices(deviceServices)

        val count = db.deviceServiceDao().getDeviceServiceCount()
        assertEquals(2, count)

        // Query services for specific device
        val forIphone = db.deviceServiceDao().getActiveServicesForDevice("m_ip15p").first()
        assertEquals(2, forIphone.size)
        assertTrue(forIphone.any { it.serviceId == "issue_screen" && it.cost == 3299 })
        assertTrue(forIphone.any { it.serviceId == "issue_battery" && it.cost == 1999 })

        // Update cost for screen repair
        db.deviceServiceDao().updateCost("ds_m_ip15p_screen", 2999)
        val updatedServices = db.deviceServiceDao().getActiveServicesForDevice("m_ip15p").first()
        val screenFix = updatedServices.first { it.id == "ds_m_ip15p_screen" }
        assertEquals(2999, screenFix.cost)

        // Toggle active status
        db.deviceServiceDao().updateActiveStatus("ds_m_ip15p_battery", false)
        val activeOnly = db.deviceServiceDao().getActiveServicesForDevice("m_ip15p").first()
        assertEquals(1, activeOnly.size)
        assertEquals("issue_screen", activeOnly.first().serviceId)

        // Delete association
        db.deviceServiceDao().deleteDeviceServiceById("ds_m_ip15p_screen")
        assertEquals(1, db.deviceServiceDao().getDeviceServiceCount())
    }

    @Test
    fun `verify coupon code discount calculation and custom price persistence in customer booking`() = runBlocking {
        val repository = RepairRepository(database = db)

        val screenIssue = repository.repairIssues.first { it.id == "issue_screen" }
        val rawTotal = screenIssue.estimatedCost
        val couponDiscount = 200
        val finalPrice = rawTotal - couponDiscount

        val booking = repository.createBooking(
            customerName = "Nishant Jaat",
            phone = "+91 98765 43210",
            address = "Sector 100, Noida",
            scheduledDate = "Tomorrow",
            timeSlot = "2:00 PM - 4:00 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 15 Pro",
            customIssues = listOf(screenIssue),
            customPrice = rawTotal,
            appliedCouponCode = "SAVE200",
            discountAmount = couponDiscount
        )

        assertNotNull(booking.bookingId)
        assertEquals(finalPrice, booking.totalAmount)
        assertTrue(booking.issuesDetails?.contains("Coupon: SAVE200 (-₹200)") == true)

        // Allow background coroutine to persist to Room with retry loop
        var savedBooking: BookingEntity? = null
        for (i in 0..10) {
            savedBooking = db.bookingDao().getAllBookings().first().find { it.bookingId == booking.bookingId }
            if (savedBooking != null) break
            kotlinx.coroutines.delay(100)
        }
        assertNotNull(savedBooking)
        assertEquals(finalPrice, savedBooking?.totalAmount)
    }

    @Test
    fun `verify customer profile update persists to Room user_preferences and StateFlow`() = runBlocking {
        val repository = RepairRepository(database = db)

        repository.updateCustomerProfile(
            name = "Nishant Sharma",
            phone = "+91 99999 77777",
            address = "Flat 801, Express Zenith, Sector 77, Noida"
        )

        assertEquals("Nishant Sharma", repository.savedCustomerName.value)
        assertEquals("+91 99999 77777", repository.savedCustomerPhone.value)
        assertEquals("Flat 801, Express Zenith, Sector 77, Noida", repository.savedAddress.value)

        // Allow background Room write to complete with retry loop
        var savedPrefs: UserPreferenceEntity? = null
        for (i in 0..10) {
            savedPrefs = db.userPreferenceDao().getUserPreferences()
            if (savedPrefs != null) break
            kotlinx.coroutines.delay(100)
        }
        assertNotNull(savedPrefs)
        assertEquals("Nishant Sharma", savedPrefs?.savedName)
        assertEquals("+91 99999 77777", savedPrefs?.savedPhone)
        assertEquals("Flat 801, Express Zenith, Sector 77, Noida", savedPrefs?.savedAddress)
    }

    @Test
    fun `verify unobstructed navigation and booking access without location lock`() {
        val repository = RepairRepository(database = db)
        val viewModel = com.example.ui.RepairViewModel(repository = repository)

        // Location lock is removed per user request: customer can freely navigate tabs
        viewModel.setTab(com.example.ui.AppTab.ACCESSORIES)
        assertEquals(com.example.ui.AppTab.ACCESSORIES, viewModel.currentTab.value)

        viewModel.setTab(com.example.ui.AppTab.PROFILE)
        assertEquals(com.example.ui.AppTab.PROFILE, viewModel.currentTab.value)

        // Customer can open Booking Wizard freely
        viewModel.openWizard(inspectionOnly = false)
        assertEquals(true, viewModel.isWizardActive.value)
        assertEquals(true, viewModel.showWizardSheet.value)
    }

    @Test
    fun `verify admin panel dynamic serviceable area rule controls customer booking serviceability`() = runBlocking {
        val repository = RepairRepository(database = db)

        // By default, 201301 (Noida) is active and serviceable
        assertTrue(repository.isPincodeServiceable("201301"))

        // Pincode 560001 (Bangalore) is NOT in admin serviceable list initially
        assertEquals(false, repository.isPincodeServiceable("560001"))

        // Admin adds 560001 (MG Road, Bangalore) via Admin Panel
        repository.addServiceableArea(
            pincode = "560001",
            areaName = "MG Road",
            city = "Bangalore",
            minOrder = 199
        )

        // Instantly available in Customer App via shared Room database
        assertTrue(repository.isPincodeServiceable("560001"))

        // Admin toggles 560001 to inactive
        repository.toggleAreaStatus("560001", false)
        assertEquals(false, repository.isPincodeServiceable("560001"))

        // Admin deletes 560001
        repository.deleteArea("560001")
        assertEquals(false, repository.isPincodeServiceable("560001"))
    }

    @Test
    fun `verify Step 4 explicit pincode validation rejects unserviceable and accepts admin active areas`() {
        val repository = RepairRepository(database = db)
        val activeAreas = repository.serviceableAreas.value

        // Helper check for Step 4 booking sheet rule
        val unserviceablePincode = "110099" // Unserviceable
        val isUnserviceableAllowed = activeAreas.any { it.pincode == unserviceablePincode && it.isActive }
        assertEquals(false, isUnserviceableAllowed)

        val serviceablePincode = "201301" // Active Noida zone
        val isServiceableAllowed = activeAreas.any { it.pincode == serviceablePincode && it.isActive }
        assertTrue(isServiceableAllowed)

        // Verify LocationHelper basic functionality
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hasPerm = com.example.util.LocationHelper.hasLocationPermission(context)
        // In Robolectric test context without runtime permission granted, returns false
        assertEquals(false, hasPerm)
    }

    @Test
    fun `verify Fused Location and service eligibility logic checks serviceable areas without locking wizard`() = runBlocking {
        val repository = RepairRepository(database = db)
        val viewModel = com.example.ui.RepairViewModel(repository = repository)

        // 1. Initial location setup
        repository.setLocationPermissionGranted(true)
        repository.setCustomerPincode("201301")
        assertTrue(repository.isPincodeServiceable("201301"))

        // Booking opens successfully
        viewModel.openWizard(inspectionOnly = false)
        assertTrue(viewModel.showWizardSheet.value)
        viewModel.closeWizardCompletely()

        // 2. Unserviceable pincode check in repository
        assertEquals(false, repository.isPincodeServiceable("560001"))

        // 3. Admin authorizes 560001 in Admin Panel
        repository.addServiceableArea("560001", "MG Road Hub", "Bangalore", 149)
        assertTrue(repository.isPincodeServiceable("560001"))
    }

    @Test
    fun `verify DeviceModel and RepairService Room entities and DAOs CRUD`() = runBlocking {
        // 1. DeviceModel DAO tests
        val model1 = DeviceModel(
            id = "m_test_nord4",
            name = "OnePlus Nord 4 5G",
            brandId = "oneplus",
            modelNumber = "CPH2661",
            startingPrice = 1899,
            deviceType = "PHONE",
            isActive = true,
            lastUpdated = System.currentTimeMillis()
        )
        val model2 = DeviceModel(
            id = "m_test_pixel9",
            name = "Google Pixel 9 Pro",
            brandId = "google",
            modelNumber = "G4S1M",
            startingPrice = 2499,
            deviceType = "PHONE",
            isActive = false,
            lastUpdated = System.currentTimeMillis()
        )
        db.deviceModelDao().insertModels(listOf(model1, model2))

        val retrievedModels = db.deviceModelDao().getAllModels().first()
        assertEquals(2, retrievedModels.size)

        val oneplusModels = db.deviceModelDao().getModelsByBrand("oneplus").first()
        assertEquals(1, oneplusModels.size)
        assertEquals("OnePlus Nord 4 5G", oneplusModels.first().name)

        // Update price
        db.deviceModelDao().updatePrice("m_test_nord4", 1999)
        val updatedModel = db.deviceModelDao().getModelById("m_test_nord4")
        assertEquals(1999, updatedModel?.startingPrice)

        // 2. RepairService DAO tests
        val service1 = RepairService(
            id = "srv_test_screen",
            title = "OLED Screen Replacement",
            description = "OEM Glass + Digitizer Assembly",
            tagText = "Most Popular",
            cost = 2499,
            turnaroundMinutes = 45,
            warrantyMonths = 6,
            iconKey = "display",
            isActive = true,
            lastUpdated = System.currentTimeMillis()
        )
        val service2 = RepairService(
            id = "srv_test_battery",
            title = "High-Capacity Battery Replacement",
            description = "Grade-A 5000mAh Cell",
            tagText = "Same Day",
            cost = 1299,
            turnaroundMinutes = 30,
            warrantyMonths = 3,
            iconKey = "battery",
            isActive = true,
            lastUpdated = System.currentTimeMillis()
        )
        db.repairServiceDao().insertRepairServices(listOf(service1, service2))

        val allServices = db.repairServiceDao().getAllRepairServices().first()
        assertEquals(2, allServices.size)

        // Update cost
        db.repairServiceDao().updateServiceCost("srv_test_screen", 2299)
        val updatedService = db.repairServiceDao().getRepairServiceById("srv_test_screen")
        assertEquals(2299, updatedService?.cost)

        // Toggle active
        db.repairServiceDao().updateActiveStatus("srv_test_battery", false)
        val activeServices = db.repairServiceDao().getActiveRepairServices().first()
        assertEquals(1, activeServices.size)
        assertEquals("srv_test_screen", activeServices.first().id)

        // Delete service
        db.repairServiceDao().deleteRepairServiceById("srv_test_battery")
        val remainingServices = db.repairServiceDao().getAllRepairServices().first()
        assertEquals(1, remainingServices.size)
    }

    @Test
    fun `verify FirebaseSyncRepository bidirectional sync and timestamp conflict resolution`() = runBlocking {
        val remoteSource = InMemoryFirebaseRemoteCatalogSource()
        val syncRepo = FirebaseSyncRepository(
            database = db,
            remoteSource = remoteSource
        )

        // 1. Initial sync with remote catalog
        val result = syncRepo.synchronizeWithRemoteFirebase()
        assertTrue(result.isSuccess)
        val status = syncRepo.syncStatus.value
        assertTrue(status is CatalogSyncStatus.Success)

        // Verify models and services were populated in Room from remote
        val localModels = db.deviceModelDao().getAllModels().first()
        assertTrue(localModels.isNotEmpty())
        val localServices = db.repairServiceDao().getAllRepairServices().first()
        assertTrue(localServices.isNotEmpty())

        // 2. Add local model and sync to remote
        val localModel = DeviceModel(
            id = "m_local_custom",
            name = "Nothing Phone (2a) Plus",
            brandId = "nothing",
            modelNumber = "A065P",
            startingPrice = 1799,
            deviceType = "PHONE",
            isActive = true,
            lastUpdated = System.currentTimeMillis() + 1000
        )
        db.deviceModelDao().insertModel(localModel)
        syncRepo.addOrUpdateDeviceModel(localModel)

        val remoteModels = remoteSource.fetchRemoteModels()
        assertTrue(remoteModels.any { it.id == "m_local_custom" })

        // 3. Add local service and sync to remote
        val localService = RepairService(
            id = "srv_local_mic",
            title = "Microphone & Speaker Mesh Cleaning",
            description = "Deep ultrasonic sound cleaning",
            tagText = "Quick Fix",
            cost = 399,
            turnaroundMinutes = 20,
            warrantyMonths = 1,
            iconKey = "audio",
            isActive = true,
            lastUpdated = System.currentTimeMillis() + 1000
        )
        db.repairServiceDao().insertRepairService(localService)
        syncRepo.addOrUpdateRepairService(localService)

        val remoteServices = remoteSource.fetchRemoteServices()
        assertTrue(remoteServices.any { it.id == "srv_local_mic" })

        // 4. Verify conflict resolution favors newer remote updates
        val remoteUpdatedService = localService.copy(
            cost = 499,
            lastUpdated = System.currentTimeMillis() + 5000
        )
        remoteSource.pushService(remoteUpdatedService)

        val secondSync = syncRepo.synchronizeWithRemoteFirebase()
        assertTrue(secondSync.isSuccess)

        val mergedService = db.repairServiceDao().getRepairServiceById("srv_local_mic")
        assertNotNull(mergedService)
        assertEquals(499, mergedService?.cost)
    }

    @Test
    fun `verify RepairRepository syncCatalogWithFirebase updates status and merges entities`() = runBlocking {
        val repository = RepairRepository(database = db)

        // Verify initial state
        val initialStatus = repository.catalogSyncStatus.value
        assertNotNull(initialStatus)

        // Perform synchronization
        val syncResult = repository.syncCatalogWithFirebase()
        assertTrue(syncResult.isSuccess)

        // Check catalog sync status is Success
        val completedStatus = repository.catalogSyncStatus.value
        assertTrue(completedStatus is CatalogSyncStatus.Success)

        // Verify repair services catalog flow contains items from Room & Firebase
        val servicesList = repository.repairServicesCatalog.value
        assertTrue(servicesList.isNotEmpty())
    }

    @Test
    fun `verify extended DeviceModelDao and RepairServiceDao update and delete methods`() = runBlocking {
        // 1. Extended DeviceModelDao batch update and delete
        val m1 = DeviceModel("m_test_batch1", "apple", "iPhone 14", "A2882", "PHONE", 2999, true, System.currentTimeMillis())
        val m2 = DeviceModel("m_test_batch2", "apple", "iPhone 14 Plus", "A2886", "PHONE", 3299, true, System.currentTimeMillis())
        val m3 = DeviceModel("m_test_batch3", "samsung", "Galaxy A55", "SM-A556B", "PHONE", 1599, true, System.currentTimeMillis())
        db.deviceModelDao().insertModels(listOf(m1, m2, m3))

        // Update details
        db.deviceModelDao().updateModelDetails(
            id = "m_test_batch1",
            name = "iPhone 14 (Refurbished)",
            brandId = "apple",
            modelNumber = "A2882-R",
            price = 2499,
            deviceType = "PHONE",
            isActive = true
        )
        val updatedM1 = db.deviceModelDao().getModelById("m_test_batch1")
        assertEquals("iPhone 14 (Refurbished)", updatedM1?.name)
        assertEquals(2499, updatedM1?.startingPrice)

        // Delete models by brand
        db.deviceModelDao().deleteModelsByBrand("apple")
        val appleModelsRemaining = db.deviceModelDao().getModelsByBrand("apple").first()
        assertEquals(0, appleModelsRemaining.size)

        val samsungRemaining = db.deviceModelDao().getModelById("m_test_batch3")
        assertNotNull(samsungRemaining)

        // 2. Extended RepairServiceDao batch update and delete
        val s1 = RepairService("s_cam_glass", "Camera Glass Fix", "Outer lens crack", 699, 20, 3, "camera", "Quick", "camera", true)
        val s2 = RepairService("s_cam_sensor", "Main Camera Sensor", "Blurry sensor", 1899, 45, 6, "camera", "OEM", "camera", true)
        val s3 = RepairService("s_port_clean", "Charging Port Cleaning", "Lint removal", 299, 15, 1, "charging", "Express", "charging", true)
        db.repairServiceDao().insertRepairServices(listOf(s1, s2, s3))

        // Update service details
        db.repairServiceDao().updateServiceDetails(
            id = "s_cam_glass",
            title = "Sapphire Camera Glass Fix",
            description = "Scratch-resistant outer lens",
            cost = 799,
            turnaround = 25,
            warranty = 6,
            category = "camera",
            tagText = "Premium Sapphire",
            iconKey = "camera",
            isActive = true
        )
        val updatedS1 = db.repairServiceDao().getRepairServiceById("s_cam_glass")
        assertEquals("Sapphire Camera Glass Fix", updatedS1?.title)
        assertEquals(799, updatedS1?.cost)

        // Delete services by category
        db.repairServiceDao().deleteRepairServicesByCategory("camera")
        val cameraServices = db.repairServiceDao().getRepairServicesByCategory("camera").first()
        assertEquals(0, cameraServices.size)

        val portService = db.repairServiceDao().getRepairServiceById("s_port_clean")
        assertNotNull(portService)
    }

    @Test
    fun `verify AdminPanelViewModel state management and entity submission`() = runBlocking {
        val repository = RepairRepository(database = db)
        val viewModel = AdminPanelViewModel(repository = repository)

        // Initial real-time flows
        val models = viewModel.allModels.value
        assertTrue(models.isNotEmpty())

        // 1. Test search query filter
        viewModel.onModelSearchQueryChanged("iPhone 15")
        val filtered = viewModel.filteredModels.first { it.isNotEmpty() && it.all { m -> m.name.contains("iPhone 15", ignoreCase = true) } }
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.name.contains("iPhone 15", ignoreCase = true) })
        viewModel.onModelSearchQueryChanged("")

        // 2. Test brand filter
        viewModel.onBrandFilterChanged("samsung")
        val samsungModels = viewModel.filteredModels.first { it.isNotEmpty() && it.all { m -> m.brandId.equals("samsung", ignoreCase = true) } }
        assertTrue(samsungModels.isNotEmpty())
        assertTrue(samsungModels.all { it.brandId.equals("samsung", ignoreCase = true) })
        viewModel.onBrandFilterChanged("all")

        // 3. Test Device Model Form input and submission
        viewModel.updateModelNameInput("Xiaomi 14 Ultra")
        viewModel.updateModelBrandInput("xiaomi")
        viewModel.updateModelNumberInput("24030PN60G")
        viewModel.updateModelPriceInput("3999")
        viewModel.updateModelDeviceType(DeviceType.PHONE)

        var modelAdded = false
        viewModel.submitDeviceModel(onSuccess = { modelAdded = true })

        val formState = viewModel.addModelForm.value
        assertNotNull(formState.successMessage)
        assertTrue(repository.allModelsFlow.value.any { it.name == "Xiaomi 14 Ultra" })

        // 4. Test Repair Service Form input and submission
        viewModel.updateServiceTitleInput("Haptic Engine Vibration Motor Repair")
        viewModel.updateServiceDescriptionInput("Unresponsive vibration feedback or strange buzzing noise")
        viewModel.updateServiceCostInput("899")
        viewModel.updateServiceTurnaroundInput("30")
        viewModel.updateServiceWarrantyInput("3")
        viewModel.updateServiceCategoryInput("general")

        var serviceAdded = false
        viewModel.submitRepairService(onSuccess = { serviceAdded = true })

        val serviceFormState = viewModel.addServiceForm.value
        assertNotNull(serviceFormState.successMessage)
        assertTrue(repository.repairIssuesFlow.value.any { it.title == "Haptic Engine Vibration Motor Repair" })

        val persistedHaptic = withTimeout(5_000L) {
            db.repairServiceDao().getAllRepairServices().first { list ->
                list.any { it.serviceName == "Haptic Engine Vibration Motor Repair" }
            }.first { it.serviceName == "Haptic Engine Vibration Motor Repair" }
        }
        assertEquals("general", persistedHaptic.repairCategory)
        assertEquals(899, persistedHaptic.estimatedPrice)
        assertEquals(3, persistedHaptic.warrantyMonths)
    }

    @Test
    fun `verify RepairService semantic catalog fields and DAO category queries`() = runBlocking {
        val displayService = RepairService(
            id = "srv_catalog_oled",
            serviceName = "AMOLED Display Replacement",
            description = "OEM replacement for cracked glass and dead touch zones",
            estimatedPrice = 3499,
            repairCategory = "screen"
        )
        val batteryService = RepairService(
            id = "srv_catalog_battery",
            serviceName = "High-Capacity Battery Swap",
            description = "Fixes rapid discharge and battery swelling",
            estimatedPrice = 1599,
            repairCategory = "battery"
        )
        val inactiveScreenService = RepairService(
            id = "srv_catalog_lcd_legacy",
            title = "Legacy LCD Assembly",
            description = "Discontinued display assembly",
            cost = 1999,
            category = "screen",
            isActive = false
        )

        db.repairServiceDao().insertRepairServices(listOf(displayService, batteryService, inactiveScreenService))

        val loadedDisplay = db.repairServiceDao().getRepairServiceById("srv_catalog_oled")
        assertNotNull(loadedDisplay)
        assertEquals("AMOLED Display Replacement", loadedDisplay?.serviceName)
        assertEquals("OEM replacement for cracked glass and dead touch zones", loadedDisplay?.description)
        assertEquals(3499, loadedDisplay?.estimatedPrice)
        assertEquals("screen", loadedDisplay?.repairCategory)

        val activeScreenServices = db.repairServiceDao().getActiveRepairServicesByCategory("screen").first()
        assertEquals(listOf("srv_catalog_oled"), activeScreenServices.map { it.id })

        val distinctCategories = db.repairServiceDao().getAllRepairCategories().first()
        assertTrue(distinctCategories.containsAll(listOf("battery", "screen")))

        val searchResults = db.repairServiceDao().searchCatalogServices(query = "cracked", category = "screen").first()
        assertEquals(listOf("srv_catalog_oled"), searchResults.map { it.id })
    }

    @Test
    fun `verify FirestoreRemoteCatalogSource push and fetch synchronization logic`() = runBlocking {
        val remoteSource = FirestoreRemoteCatalogSource()

        // 1. Fetch remote catalog (uses safe fallback with seeds)
        val models = remoteSource.fetchRemoteModels()
        assertTrue(models.isNotEmpty())

        val services = remoteSource.fetchRemoteServices()
        assertTrue(services.isNotEmpty())

        // 2. Push local model to Firestore remote source
        val testModel = DeviceModel(
            id = "m_cloud_test",
            brandId = "apple",
            name = "iPhone 16",
            modelNumber = "A3287",
            deviceType = "PHONE",
            startingPrice = 3999,
            isActive = true,
            lastUpdated = System.currentTimeMillis()
        )
        val pushModelResult = remoteSource.pushModel(testModel)
        assertTrue(pushModelResult)

        // 3. Push local service to Firestore remote source
        val testService = RepairService(
            id = "s_cloud_test",
            title = "MagSafe Coil Replacement",
            description = "Fix wireless inductive charging",
            cost = 999,
            turnaroundMinutes = 35,
            warrantyMonths = 6,
            category = "charging",
            tagText = "Fast Wireless",
            iconKey = "charging",
            isActive = true,
            lastUpdated = System.currentTimeMillis()
        )
        val pushServiceResult = remoteSource.pushService(testService)
        assertTrue(pushServiceResult)

        // 4. Delete model and service from Firestore remote source
        val deleteModelResult = remoteSource.deleteModel("m_cloud_test")
        assertTrue(deleteModelResult)

        val deleteServiceResult = remoteSource.deleteService("s_cloud_test")
        assertTrue(deleteServiceResult)
    }

    @Test
    fun `verify customer app and admin panel end to end integration flow`() = runBlocking {
        val repository = RepairRepository(database = db)
        val customerViewModel = com.example.ui.RepairViewModel(repository = repository)
        val adminViewModel = com.example.ui.AdminPanelViewModel(repository = repository)

        // 1. Customer initiates and books a repair for Samsung Galaxy S24 Ultra screen
        val initialBookingCount = repository.bookings.value.size

        customerViewModel.confirmWizardBooking(
            brandName = "Samsung",
            modelName = "Galaxy S24 Ultra",
            selectedIssues = listOf(
                com.example.data.model.RepairIssueItem(
                    id = "issue_s24_screen",
                    title = "AMOLED 2X Display Replacement",
                    subtitle = "120Hz LTPO • 6M",
                    tagText = "Flagship Quality",
                    warrantyText = "6 Months Warranty",
                    estimatedCost = 4999,
                    turnaroundMinutes = 45,
                    iconKey = "broken_screen"
                )
            ),
            isInspection = false,
            name = "Aman Kumar",
            phone = "+91 98111 22233",
            address = "Tower C, Cyber Hub, DLF Phase 2, Gurugram",
            date = "Today (Express)",
            slot = "3:00 PM - 5:00 PM",
            customerNote = "Security gate requires call before entry",
            alternatePhone = "+91 99111 44455",
            landmark = "Opposite Metro Pillar 42",
            issuesDetails = "Vertical line after mild drop",
            customPrice = 4999,
            appliedCouponCode = "REPAIR200",
            discountAmount = 200
        )

        // Verify booking created and visible in repository
        val newBookings = repository.bookings.value
        assertEquals(initialBookingCount + 1, newBookings.size)
        val customerBooking = newBookings.first { it.customerName == "Aman Kumar" }
        assertEquals("Samsung", customerBooking.brandName)
        assertEquals("Galaxy S24 Ultra", customerBooking.deviceModelName)
        assertEquals(4799, customerBooking.totalAmount) // 4999 - 200 discount
        assertEquals(com.example.data.model.BookingStatus.SCHEDULED, customerBooking.status)

        // Verify brand-new SCHEDULED booking defaults to Awaiting Assignment
        assertEquals("Awaiting Assignment", customerBooking.technicianName)
        assertEquals("", customerBooking.technicianPhone)

        // 2. Admin receives the booking in Admin Panel and assigns a non-default technician (Priya)
        val tech = repository.technicians.first { it.name.contains("Priya") }
        adminViewModel.assignTechnician(customerBooking.bookingId, tech)

        var updatedBooking = repository.bookings.value.first { it.bookingId == customerBooking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.ASSIGNED, updatedBooking.status)
        assertEquals(tech.name, updatedBooking.technicianName)
        assertEquals(tech.phone, updatedBooking.technicianPhone)

        // Wait for async Room write and verify SQLite directly persists BOTH technicianName AND technicianPhone
        var persistedInDb: BookingEntity? = null
        for (attempt in 0..40) {
            val row = db.bookingDao().getAllBookings().first().firstOrNull { it.bookingId == customerBooking.bookingId }
            if (row != null && row.technicianName == tech.name && row.technicianPhone == tech.phone) {
                persistedInDb = row
                break
            }
            kotlinx.coroutines.delay(50)
        }
        assertNotNull("Expected BookingDao SQLite row to persist assigned technicianPhone", persistedInDb)
        assertEquals(tech.name, persistedInDb?.technicianName)
        assertEquals(tech.phone, persistedInDb?.technicianPhone)

        // 3. Admin transitions status: OUT_FOR_SERVICE -> COMPLETED while keeping technicianPhone intact
        adminViewModel.updateBookingStatus(customerBooking.bookingId, com.example.data.model.BookingStatus.OUT_FOR_SERVICE, tech.name)
        updatedBooking = repository.bookings.value.first { it.bookingId == customerBooking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.OUT_FOR_SERVICE, updatedBooking.status)
        assertEquals(tech.phone, updatedBooking.technicianPhone)

        adminViewModel.updateBookingStatus(customerBooking.bookingId, com.example.data.model.BookingStatus.COMPLETED, tech.name)
        updatedBooking = repository.bookings.value.first { it.bookingId == customerBooking.bookingId }
        assertEquals(com.example.data.model.BookingStatus.COMPLETED, updatedBooking.status)
        assertEquals(tech.phone, updatedBooking.technicianPhone)

        // 4. Admin adds a new custom mobile model to the catalog
        val initialModelsCount = repository.allModelsFlow.value.size
        repository.addCustomModel(
            name = "Google Pixel 9 Pro Fold",
            brandId = "google",
            modelNumber = "G24-FOLD",
            startingPrice = 7999,
            deviceType = com.example.data.model.DeviceType.PHONE
        )

        val updatedModels = repository.allModelsFlow.value
        assertEquals(initialModelsCount + 1, updatedModels.size)
        val addedModel = updatedModels.first { it.modelNumber == "G24-FOLD" }
        assertEquals("Google Pixel 9 Pro Fold", addedModel.name)
        assertEquals(7999, addedModel.startingPrice)

        // Customer searches for the new model -> Immediately visible and selectable
        customerViewModel.repository.setSearchQuery("Fold")
        customerViewModel.repository.selectBrand("google")
        val filtered = repository.getFilteredModels("google", com.example.data.model.DeviceType.PHONE, "Fold")
        assertTrue(filtered.any { it.modelNumber == "G24-FOLD" })

        // 5. Admin adds a new Serviceable Area (Pincode)
        val initialAreaCount = repository.serviceableAreas.value.size
        repository.addServiceableArea("122002", "DLF Cyber City Hub", "Gurugram", 199)

        val updatedAreas = repository.serviceableAreas.value
        assertEquals(initialAreaCount + 1, updatedAreas.size)
        val addedArea = updatedAreas.first { it.pincode == "122002" }
        assertEquals("DLF Cyber City Hub", addedArea.areaName)
        assertEquals("Gurugram", addedArea.city)
        assertTrue(addedArea.isActive)
    }

    @Test
    fun `verify Room ReviewEntity persistence and helpful upvoting`() = runBlocking {
        val review = ReviewEntity(
            id = "test_rev_1",
            customerName = "Nishant Jaat",
            location = "Sector 100, Noida",
            deviceModelId = "m_ip15p",
            deviceModelName = "iPhone 15 Pro",
            brandId = "apple",
            serviceId = "issue_screen",
            serviceTitle = "OLED Screen & Display Replacement",
            rating = 5,
            reviewText = "Amazing 25-min doorstep service. TrueTone calibration checked in front of me.",
            dateText = "Today",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 25,
            helpfulCount = 10
        )
        db.reviewDao().insertReview(review)

        val count = db.reviewDao().getReviewCount()
        assertEquals(1, count)

        val retrieved = db.reviewDao().getAllReviews().first()
        assertEquals(1, retrieved.size)
        assertEquals("test_rev_1", retrieved.first().id)
        assertEquals(10, retrieved.first().helpfulCount)

        // Increment helpful votes
        db.reviewDao().incrementHelpful("test_rev_1")
        val updated = db.reviewDao().getAllReviews().first()
        assertEquals(11, updated.first().helpfulCount)
    }

    @Test
    fun `verify customer review submission and model-specific filtering`() = runBlocking {
        val repository = RepairRepository(database = db)

        // Submit review for iPhone 15 Pro
        repository.submitCustomerReview(
            customerName = "Priya Sharma",
            location = "Cyber City, Gurugram",
            deviceModelId = "m_ip15p",
            deviceModelName = "iPhone 15 Pro",
            brandId = "apple",
            serviceId = "issue_battery",
            serviceTitle = "High-Health Battery Replacement",
            rating = 5,
            reviewText = "Original battery replaced at doorstep, battery health back to 100%!"
        )

        val reviewsForModel = repository.getReviewsForModel("m_ip15p")
        assertTrue(reviewsForModel.isNotEmpty())
        assertTrue(reviewsForModel.any { it.customerName == "Priya Sharma" })

        // Check service specific filtering
        val batteryReviews = repository.getReviewsForModelAndService("m_ip15p", "issue_battery")
        assertTrue(batteryReviews.isNotEmpty())
        assertTrue(batteryReviews.any { it.customerName == "Priya Sharma" })
    }

    @Test
    fun `verify Wikipedia AI knowledge generation for device models`() {
        val repository = RepairRepository()
        val iphone15p = repository.allModels.first { it.id == "m_ip15p" }
        val s24u = repository.allModels.first { it.id == "m_s24u" }

        val appleWiki = repository.getWikiInfoForModel(iphone15p)
        assertEquals("iPhone 15 Pro", appleWiki.modelName)
        assertTrue(appleWiki.displayTech.contains("Super Retina XDR OLED"))
        assertTrue(appleWiki.oemStandardCertification.contains("TrueTone"))
        assertTrue(appleWiki.seoAiKnowledgeSnippets.isNotEmpty())

        val samsungWiki = repository.getWikiInfoForModel(s24u)
        assertEquals("Galaxy S24 Ultra", samsungWiki.modelName)
        assertTrue(samsungWiki.displayTech.contains("Dynamic AMOLED 2X"))
        assertTrue(samsungWiki.seoAiKnowledgeSnippets.isNotEmpty())
    }

    @Test
    fun `verify RepairViewModel wizard service selection and coupon prefill flows`() = runBlocking {
        val repository = RepairRepository(database = db)
        val viewModel = com.example.ui.RepairViewModel(repository = repository)
        val s24u = repository.allModels.first { it.id == "m_s24u" }

        // Open and minimize an initial wizard
        viewModel.openWizard(inspectionOnly = false)
        assertTrue(viewModel.wizardBrandId.value.isNotBlank())
        viewModel.minimizeWizard()
        assertTrue(viewModel.isWizardActive.value)

        // Switching to a specific service & model routes cleanly to the unified Submit Repair Request screen with shared state
        viewModel.openWizardForService(s24u, "issue_battery")
        assertEquals("samsung", viewModel.wizardBrandId.value)
        assertEquals(s24u.id, viewModel.wizardModel.value?.id)
        assertEquals(s24u.id, repository.selectedModel.value?.id)
        assertTrue(viewModel.wizardIssueIds.value.isNotEmpty())
        assertEquals(viewModel.wizardIssueIds.value, repository.selectedIssueIds.value)
        assertEquals(com.example.ui.AppTab.SUBMIT_REQUEST, viewModel.currentTab.value)

        // Applying an offer coupon sets wizardCouponCode + submitRequestCouponCode and opens unified booking screen
        viewModel.closeWizardCompletely()
        viewModel.applyCouponAndOpenWizard("REPAIR200")
        assertEquals("REPAIR200", viewModel.wizardCouponCode.value)
        assertEquals("REPAIR200", viewModel.submitRequestCouponCode.value)
        assertEquals(com.example.ui.AppTab.SUBMIT_REQUEST, viewModel.currentTab.value)
    }

    @Test
    fun `verify calibrated pricing respects device_services overrides and single coupon deduction`() {
        val repository = RepairRepository()
        val iphone15p = repository.allModels.first { it.id == "m_ip15p" }
        val screenIssue = repository.repairIssues.first { it.id == "issue_screen" }

        // Default calibrated cost matches model.startingPrice for screen replacement
        val calibrated = com.example.ui.dialogs.getCalibratedIssueCost(screenIssue, iphone15p, emptyList())
        assertEquals(iphone15p.startingPrice, calibrated)

        // Device-specific AssociatedServiceItem override takes precedence
        val overrideService = com.example.data.model.AssociatedServiceItem(
            id = "ds_m_ip15p_issue_screen",
            deviceModelId = iphone15p.id,
            serviceId = screenIssue.id,
            title = screenIssue.title,
            subtitle = screenIssue.subtitle,
            tagText = screenIssue.tagText,
            warrantyText = screenIssue.warrantyText,
            cost = 4199,
            turnaroundMinutes = 30,
            iconKey = "screen",
            isActive = true
        )
        val overriddenCost = com.example.ui.dialogs.getCalibratedIssueCost(screenIssue, iphone15p, listOf(overrideService))
        assertEquals(4199, overriddenCost)

        // Pre-discount subtotal passed to createBooking deducts coupon exactly once
        val booking = repository.createBooking(
            customerName = "Pricing Tester",
            phone = "+91 98111 22233",
            address = "Sector 62, Noida",
            scheduledDate = "Tomorrow",
            timeSlot = "2:00 PM - 4:00 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = iphone15p.name,
            customIssues = listOf(screenIssue.copy(estimatedCost = overriddenCost)),
            customPrice = overriddenCost,
            appliedCouponCode = "REPAIR200",
            discountAmount = 200
        )
        assertEquals(3999, booking.totalAmount)
    }

    @Test
    fun `verify no fake 201301 fallback in LocationHelper or blank onboarding and explicit pincode eligibility`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val locResult = com.example.util.LocationHelper.detectLocationSilently(context)
        assertEquals("", locResult.pincode)
        assertEquals(false, locResult.isAddressResolved)

        val repository = RepairRepository(database = db)
        assertEquals("", repository.currentPincode.value)
        assertEquals(false, repository.isCurrentAreaServiceable.value)
        assertTrue(repository.serviceEligibility.value is com.example.data.model.ServiceEligibility.PermissionRequired)

        // Completing onboarding with blank pincode must not spoof 201301
        val blankOnboardingResult = repository.completeOnboarding(
            name = "Ravi Kumar",
            phone = "9876501234",
            address = "",
            pincode = ""
        )
        assertEquals(false, blankOnboardingResult)
        assertEquals("", repository.currentPincode.value)
        assertTrue(repository.serviceEligibility.value is com.example.data.model.ServiceEligibility.PermissionRequired)

        // Setting an unserviceable pincode without GPS marks ServiceEligibility.Unsupported
        repository.setCustomerPincode("302001")
        assertEquals(false, repository.isCurrentAreaServiceable.value)
        assertTrue(repository.serviceEligibility.value is com.example.data.model.ServiceEligibility.Unsupported)

        // Setting an active admin pincode marks ServiceEligibility.Eligible even without GPS
        repository.setCustomerPincode("201301")
        assertEquals(true, repository.isCurrentAreaServiceable.value)
        assertTrue(repository.serviceEligibility.value is com.example.data.model.ServiceEligibility.Eligible)
    }

    @Test
    fun `verify admin discount coupon CRUD persists to Room and updates customer offers flow`() = runBlocking {
        val repository = RepairRepository(database = db)

        // 1. Add a new coupon from Admin
        repository.addDiscountCode(
            code = "festive350",
            title = "Festive ₹350 Off",
            description = "Valid on display replacements",
            discountAmount = 350,
            minOrderValue = 1299
        )

        val added = repository.discountCodesFlow.value.firstOrNull { it.couponCode == "FESTIVE350" }
        assertNotNull(added)
        assertEquals(350, added?.discountAmount)
        assertEquals(true, added?.isActive)

        // Verify Room persistence with brief wait for background IO insert
        var dbCoupon: com.example.data.local.entity.DiscountCodeEntity? = null
        for (i in 0..10) {
            dbCoupon = db.discountCodeDao().getDiscountCodeByCode("FESTIVE350")
            if (dbCoupon != null) break
            kotlinx.coroutines.delay(100)
        }
        assertNotNull(dbCoupon)
        assertEquals(350, dbCoupon?.discountAmount)

        // 2. Update coupon discount & description
        repository.updateDiscountCode("FESTIVE350", 400, "Updated festive offer")
        val updated = repository.discountCodesFlow.value.firstOrNull { it.couponCode == "FESTIVE350" }
        assertEquals(400, updated?.discountAmount)
        assertEquals("Updated festive offer", updated?.description)

        // 3. Toggle coupon inactive
        repository.toggleDiscountCodeActive("FESTIVE350", false)
        assertEquals(false, repository.discountCodesFlow.value.first { it.couponCode == "FESTIVE350" }.isActive)

        // 4. Delete coupon
        repository.deleteDiscountCode("FESTIVE350")
        assertTrue(repository.discountCodesFlow.value.none { it.couponCode == "FESTIVE350" })
    }

    @Test
    fun `verify model-specific review filtering excludes global and cross-service leakage and infers review tags`() = runBlocking {
        val repository = RepairRepository(database = db)

        // Seed Room directly with a 'global' review, an iPhone 15 Pro Max screen review, and an iPhone 15 Pro screen review
        val globalReview = ReviewEntity(
            id = "rev_global_noise",
            customerName = "Noise User",
            location = "Delhi",
            deviceModelId = "global",
            deviceModelName = "Smartphone",
            brandId = "other",
            serviceId = "issue_screen",
            serviceTitle = "OLED Screen & Display Replacement",
            rating = 5,
            reviewText = "Generic review that should not pollute specific models",
            dateText = "Today"
        )
        val maxModelReview = ReviewEntity(
            id = "rev_max_only",
            customerName = "Max User",
            location = "Noida",
            deviceModelId = "m_ip15pm",
            deviceModelName = "iPhone 15 Pro Max",
            brandId = "apple",
            serviceId = "issue_battery",
            serviceTitle = "Certified High-Health Battery Replacement",
            rating = 5,
            reviewText = "Battery replaced for Pro Max",
            dateText = "Today"
        )
        db.reviewDao().insertReview(globalReview)
        db.reviewDao().insertReview(maxModelReview)

        // DAO SQL must strictly exclude 'global'
        val s24DaoReviews = db.reviewDao().getReviewsForModel("m_s24u").first()
        assertTrue(s24DaoReviews.none { it.deviceModelId == "global" })

        // Submit a global-like review in repository memory too and confirm strict isolation
        repository.submitCustomerReview(
            customerName = "Global Leak Check",
            location = "Delhi",
            deviceModelId = "global",
            deviceModelName = "Any Phone",
            brandId = "other",
            serviceId = "issue_screen",
            serviceTitle = "OLED Display",
            rating = 5,
            reviewText = "Should never appear under iPhone 15 Pro"
        )

        val ip15pReviews = repository.getReviewsForModel("m_ip15p")
        assertTrue(ip15pReviews.isNotEmpty())
        assertTrue(ip15pReviews.none { it.deviceModelId == "global" })
        assertTrue(ip15pReviews.none { it.deviceModelId == "m_ip15pm" })

        val ip15pBatteryOnly = repository.getReviewsForModelAndService("m_ip15p", "issue_battery")
        assertTrue(ip15pBatteryOnly.isNotEmpty())
        assertTrue(ip15pBatteryOnly.all { it.serviceId == "issue_battery" })

        // Verify resolveModelAndBrandForReview ignores mismatched fallback selectedModel
        val ip15pModel = repository.allModels.first { it.id == "m_ip15p" }
        val (resolvedS24Id, resolvedS24Brand) = repository.resolveModelAndBrandForReview("Galaxy S24 Ultra", fallbackModel = ip15pModel)
        assertEquals("m_s24u", resolvedS24Id)
        assertEquals("samsung", resolvedS24Brand)

        val (customId, customBrand) = repository.resolveModelAndBrandForReview("Pixel 9 Pro Fold", fallbackModel = ip15pModel)
        assertTrue(customId != "global" && customId.startsWith("custom_"))
        assertEquals("google", customBrand)

        // Verify inferServiceIdFromTitle maps accurately without defaulting to issue_screen
        assertEquals("issue_battery", repository.inferServiceIdFromTitle("Certified High-Health Battery Replacement"))
        assertEquals("issue_charging", repository.inferServiceIdFromTitle("Original USB Type-C / Lightning Port Repair"))
        assertEquals("issue_camera", repository.inferServiceIdFromTitle("Rear Camera Module & Optical Lens Repair"))
        assertEquals("issue_back_panel", repository.inferServiceIdFromTitle("Laser Back Glass Panel Replacement"))
        assertEquals("issue_speaker", repository.inferServiceIdFromTitle("Earpiece Speaker & Mic Module Service"))
        assertEquals("issue_screen", repository.inferServiceIdFromTitle("OLED Screen & Display Replacement"))
        assertEquals("issue_other", repository.inferServiceIdFromTitle("Custom Motherboard Check"))
    }
}
