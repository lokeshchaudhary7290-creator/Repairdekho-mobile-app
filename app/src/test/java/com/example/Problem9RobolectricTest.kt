package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.TechnicianAccessChecker
import com.example.auth.TechnicianAccessState
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import com.example.data.model.TechnicianItem
import com.example.data.repository.RepairRepository
import com.example.ui.TechnicianViewModel
import com.example.ui.screens.MyRepairsScreen
import com.example.ui.screens.TechnicianPanelScreen
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.RepairNotificationDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class RecordingNotificationDispatcher : RepairNotificationDispatcher {
    val customerNotifications = mutableListOf<Triple<String, String, String>>()
    val technicianNotifications = mutableListOf<Triple<String, String, String>>()

    override fun notifyCustomerBookingUpdate(bookingId: String, title: String, message: String) {
        customerNotifications.add(Triple(bookingId, title, message))
    }

    override fun notifyTechnicianDispatch(bookingId: String, title: String, message: String) {
        technicianNotifications.add(Triple(bookingId, title, message))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Problem9RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private val openedRepos = mutableListOf<RepairRepository>()

    private fun newUnconfinedRepo(dispatcher: RecordingNotificationDispatcher): RepairRepository {
        return RepairRepository(
            database = db,
            coroutineScope = CoroutineScope(repoJob + Dispatchers.Unconfined),
            firestore = null,
            notificationDispatcher = dispatcher
        ).also { openedRepos.add(it) }
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
    fun roomV10PersistsTechnicianFieldsNotesProofPhotosAndOtp() = runBlocking {
        val entity = BookingEntity(
            bookingId = "RD-99101",
            customerName = "Aarav Mehta",
            customerPhone = "+91 98111 22333",
            address = "Sector 100, Noida",
            deviceModelName = "iPhone 15 Pro",
            brandName = "Apple",
            issuesSummary = "Broken Screen / Display",
            scheduledDate = "Tomorrow",
            timeSlot = "2 PM - 4 PM",
            status = BookingStatus.ASSIGNED.displayName,
            isInspectionOnly = false,
            totalAmount = 3299,
            technicianName = "Vikram Malhotra",
            technicianPhone = "+91 98112 34567",
            technicianUid = "tech_uid_1",
            technicianNotes = "OLED panel ready",
            proofPhotoUris = "content://media/picker/photo_1,content://media/picker/photo_2",
            paymentCollectionStatus = PaymentCollectionStatus.CASH_COLLECTED.displayName,
            completionOtp = "7392"
        )
        db.bookingDao().insertBooking(entity)

        val loaded = db.bookingDao().getAllBookings().first()
        assertEquals(1, loaded.size)
        val row = loaded.first()
        assertEquals("tech_uid_1", row.technicianUid)
        assertEquals("OLED panel ready", row.technicianNotes)
        assertEquals("content://media/picker/photo_1,content://media/picker/photo_2", row.proofPhotoUris)
        assertEquals("Cash Collected (COD)", row.paymentCollectionStatus)
        assertEquals("7392", row.completionOtp)
    }

    @Test
    fun assignTechnicianFiresNotificationsAndOtpVerificationGatesCompletion() {
        val dispatcher = RecordingNotificationDispatcher()
        val repo = newUnconfinedRepo(dispatcher)
        val booking = repo.createBooking(
            customerName = "Neha Kapoor",
            phone = "+91 98765 12345",
            address = "DLF Cyber City, Gurugram",
            scheduledDate = "Tomorrow",
            timeSlot = "2 PM - 4 PM",
            isInspectionOnly = false
        )
        assertEquals(4, booking.completionOtp.length)

        val tech = TechnicianItem(
            id = "t_1",
            name = "Vikram Malhotra",
            phone = "+91 98112 34567",
            rating = 4.9f,
            specialty = "Apple & Flagship Specialist",
            completedJobs = 342,
            uid = "tech_uid_vikram"
        )
        repo.assignTechnician(booking.bookingId, tech)

        assertTrue(dispatcher.technicianNotifications.any { it.first == booking.bookingId })
        assertTrue(dispatcher.customerNotifications.any { it.first == booking.bookingId && it.second.contains("Technician Assigned") })

        // Wrong OTP fails completion
        val (wrongOk, _) = repo.completeTechnicianJobWithOtp(
            bookingId = booking.bookingId,
            enteredOtp = "0000",
            technicianNotes = "Done",
            proofPhotoUris = listOf("content://media/picker/1"),
            paymentCollectionStatus = PaymentCollectionStatus.UPI_COLLECTED.displayName
        )
        assertFalse("Wrong OTP must fail completion", wrongOk)

        // Pending payment fails completion even with correct OTP
        val (pendingPayOk, _) = repo.completeTechnicianJobWithOtp(
            bookingId = booking.bookingId,
            enteredOtp = booking.completionOtp,
            technicianNotes = "Done",
            proofPhotoUris = listOf("content://media/picker/1"),
            paymentCollectionStatus = PaymentCollectionStatus.PENDING.displayName
        )
        assertFalse("Pending payment must block job completion", pendingPayOk)

        // Correct OTP + UPI Collected succeeds and notifies customer
        val (validOk, _) = repo.completeTechnicianJobWithOtp(
            bookingId = booking.bookingId,
            enteredOtp = booking.completionOtp,
            technicianNotes = "TrueTone calibrated and tested",
            proofPhotoUris = listOf("content://media/picker/1"),
            paymentCollectionStatus = PaymentCollectionStatus.UPI_COLLECTED.displayName
        )
        assertTrue("Valid OTP and payment should complete job", validOk)

        val completed = repo.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(BookingStatus.COMPLETED, completed.status)
        assertEquals("UPI Collected", completed.paymentCollectionStatus)
        assertEquals("TrueTone calibrated and tested", completed.technicianNotes)
        assertEquals(listOf("content://media/picker/1"), completed.proofPhotoUris)
        assertTrue(dispatcher.customerNotifications.any { it.first == booking.bookingId && it.second.contains("Completed") })
    }

    @Test
    fun technicianAccessChecker_nullUserReturnsUnauthenticated() = runBlocking {
        val state = TechnicianAccessChecker.verifyTechnicianAccess(
            user = null,
            firestore = null
        )
        assertEquals(TechnicianAccessState.Unauthenticated, state)
    }

    @Test
    fun technicianPanelScreenAndJobDetailSheetCompleteAssignedJobWithOtp() {
        val dispatcher = RecordingNotificationDispatcher()
        val repo = newUnconfinedRepo(dispatcher)
        val booking = repo.createBooking(
            customerName = "Rohan Verma",
            phone = "+91 98100 55443",
            address = "Sector 62, Noida",
            scheduledDate = "Tomorrow",
            timeSlot = "10 AM - 12 PM",
            isInspectionOnly = false
        )
        repo.assignTechnician(
            bookingId = booking.bookingId,
            tech = TechnicianItem(
                id = "t_1",
                name = "Vikram Malhotra",
                phone = "+91 98112 34567",
                rating = 4.9f,
                specialty = "Apple Specialist",
                completedJobs = 342,
                uid = "vikram_uid"
            )
        )

        val techViewModel = TechnicianViewModel(
            repository = repo,
            activeTechnicianUid = "vikram_uid",
            activeTechnicianName = "Vikram Malhotra",
            isFleetLead = false
        )

        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianPanelScreen(
                    viewModel = techViewModel,
                    hasNotificationPermission = true,
                    onRequestNotificationPermission = {},
                    onOpenCustomerApp = {},
                    onExitTechnicianPortal = {}
                )
            }
        }

        composeRule.onNodeWithTag("tech_job_card_${booking.bookingId}").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_manage_job_btn_${booking.bookingId}")
            .performScrollTo()
            .performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
        assertEquals(
            "Clicking Manage Job should set selectedBookingId",
            booking.bookingId,
            techViewModel.selectedBookingId.value
        )
        org.junit.Assert.assertNotNull(
            "selectedBooking should resolve from repository.bookings",
            techViewModel.selectedBooking.value
        )

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("tech_detail_close_btn", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tech_detail_close_btn", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tech_stage_enroute_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tech_notes_input").performScrollTo().performTextInput("Seal replaced")
        composeRule.onNodeWithTag("tech_payment_cash_collected").performScrollTo().performClick()
        composeRule.onNodeWithTag("tech_otp_input").performScrollTo().performTextInput(booking.completionOtp)
        composeRule.onNodeWithTag("tech_complete_job_btn").performScrollTo().performClick()

        composeRule.waitForIdle()
        val updated = repo.bookings.value.first { it.bookingId == booking.bookingId }
        assertEquals(BookingStatus.COMPLETED, updated.status)
        assertEquals("Cash Collected (COD)", updated.paymentCollectionStatus)
    }

    @Test
    fun myRepairsScreenDisplaysHandoverOtpAndTechnicianFieldUpdates() {
        val booking = RepairBooking(
            bookingId = "RD-77221",
            customerName = "Priya Nair",
            customerPhone = "+91 98222 11100",
            address = "Connaught Place, Delhi",
            deviceModelName = "Galaxy S24 Ultra",
            brandName = "Samsung",
            selectedIssues = emptyList(),
            scheduledDate = "Tomorrow",
            timeSlot = "2 PM - 4 PM",
            status = BookingStatus.OUT_FOR_SERVICE,
            totalAmount = 3799,
            technicianName = "Rahul Sharma",
            technicianPhone = "+91 98223 45678",
            technicianNotes = "Carrying OEM AMOLED module",
            proofPhotoUris = listOf("content://media/picker/sample_1"),
            paymentCollectionStatus = PaymentCollectionStatus.PENDING.displayName,
            completionOtp = "6149"
        )

        composeRule.setContent {
            RepairDekhoTheme {
                MyRepairsScreen(
                    bookings = listOf(booking),
                    onBookNewRepairClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("booking_otp_RD-77221").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("6149").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("booking_tech_updates_RD-77221").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Carrying OEM AMOLED module").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun technicianAppDisplaysBookedServicesCustomerNotesAndNavigateButton() {
        val dispatcher = RecordingNotificationDispatcher()
        val repo = newUnconfinedRepo(dispatcher)
        val customServiceIssue = RepairIssueItem(
            id = "service_screen_oled",
            title = "OLED Screen & Display Replacement",
            subtitle = "Cracked glass or black display",
            warrantyText = "6 Months Warranty",
            estimatedCost = 3248,
            turnaroundMinutes = 30,
            iconKey = "screen"
        )
        val booking = repo.createBooking(
            customerName = "Repair Dekho",
            phone = "+91 87878 70966",
            address = "hslsb169jso, Pincode: 201301",
            scheduledDate = "Tomorrow (Nov 21)",
            timeSlot = "2 PM - 4 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 13 Pro",
            customIssues = listOf(customServiceIssue),
            customerNote = "Please bring tempered glass and call before arriving",
            alternatePhone = "+91 99110 22334",
            landmark = "Opposite Sector 18 Gate",
            issuesDetails = "Screen flicker after drop; Face ID working",
            customPrice = 3248
        )
        repo.assignTechnician(
            bookingId = booking.bookingId,
            tech = TechnicianItem(
                id = "t_1",
                name = "Vikram Malhotra",
                phone = "+91 98112 34567",
                rating = 4.9f,
                specialty = "Apple Specialist",
                completedJobs = 342,
                uid = "vikram_uid"
            )
        )

        // Verify Room mapping preserved the non-default RepairService in selectedIssues and issuesSummary
        val reloaded = repo.bookings.value.first { it.bookingId == booking.bookingId }
        assertTrue(
            "selectedIssues should retain custom/catalog services after Room round-trip",
            reloaded.selectedIssues.any { it.title == "OLED Screen & Display Replacement" }
        )
        assertEquals("OLED Screen & Display Replacement", reloaded.issuesSummary)

        val techViewModel = TechnicianViewModel(
            repository = repo,
            activeTechnicianUid = "vikram_uid",
            activeTechnicianName = "Vikram Malhotra",
            isFleetLead = false
        )

        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianPanelScreen(
                    viewModel = techViewModel,
                    hasNotificationPermission = true,
                    onRequestNotificationPermission = {},
                    onOpenCustomerApp = {},
                    onExitTechnicianPortal = {}
                )
            }
        }

        composeRule.waitForIdle()

        // Verify Job Card shows service summary & customer note preview before opening modal
        composeRule.onNodeWithTag("tech_card_services_${booking.bookingId}", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Services: OLED Screen & Display Replacement", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tech_card_note_${booking.bookingId}", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Open Job Detail Sheet and check booked services, customer notes, fault details, and Navigate button text
        composeRule.onNodeWithTag("tech_manage_job_btn_${booking.bookingId}")
            .performScrollTo()
            .performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("tech_booked_services_card", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Navigate", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_booked_services_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Booked Services (1)", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_customer_requirements_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_issues_details_box", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Screen flicker after drop; Face ID working", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_customer_note_box", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("\"Please bring tempered glass and call before arriving\"", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun technicianAppDisplaysOrderedAccessoriesAndDeliveryNote() {
        val dispatcher = RecordingNotificationDispatcher()
        val repo = newUnconfinedRepo(dispatcher)
        val booking = repo.createBooking(
            customerName = "Ankit Verma",
            phone = "+91 98111 44556",
            address = "Flat 301, Noida",
            scheduledDate = "Today (Express 2-hr)",
            timeSlot = "Immediate Doorstep",
            isInspectionOnly = false,
            customBrandName = "Genuine Accessories",
            customModelName = "2 Items",
            customIssues = emptyList(),
            customerNote = "Accessories delivery: 9D Tempered Glass, 25W Fast Charger",
            issuesDetails = "Accessories Ordered: 9D Tempered Glass, 25W Fast Charger",
            customPrice = 848
        )
        repo.assignTechnician(
            bookingId = booking.bookingId,
            tech = TechnicianItem(
                id = "t_1",
                name = "Vikram Malhotra",
                phone = "+91 98112 34567",
                rating = 4.9f,
                specialty = "Apple Specialist",
                completedJobs = 342,
                uid = "vikram_uid"
            )
        )

        val techViewModel = TechnicianViewModel(
            repository = repo,
            activeTechnicianUid = "vikram_uid",
            activeTechnicianName = "Vikram Malhotra",
            isFleetLead = false
        )

        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianPanelScreen(
                    viewModel = techViewModel,
                    hasNotificationPermission = true,
                    onRequestNotificationPermission = {},
                    onOpenCustomerApp = {},
                    onExitTechnicianPortal = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Accessories: 9D Tempered Glass, 25W Fast Charger", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("tech_manage_job_btn_${booking.bookingId}")
            .performScrollTo()
            .performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("tech_booked_services_card", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Accessories Ordered (2)", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("9D Tempered Glass", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("25W Fast Charger", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_issues_details_box", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_customer_note_box", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }
}
