package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.model.BookingStatus
import com.example.data.model.RepairIssueItem
import com.example.data.model.TechnicianItem
import com.example.data.remote.FirestoreBooking
import com.example.data.repository.BookingDetailSyncState
import com.example.data.repository.BookingSyncRepository
import com.example.data.repository.RepairRepository
import com.example.ui.TechnicianViewModel
import com.example.ui.screens.TechnicianBookingDetailScreen
import com.example.ui.screens.TechnicianPanelScreen
import com.example.ui.theme.RepairDekhoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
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
@Config(sdk = [36])
class TechnicianBookingSyncRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private val openedRepos = mutableListOf<RepairRepository>()

    private fun newUnconfinedRepo(): RepairRepository {
        return RepairRepository(
            database = db,
            coroutineScope = CoroutineScope(repoJob + Dispatchers.Unconfined),
            firestore = null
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
    fun migration11To12AddsSelectedAccessoriesAndSyncTimestampPreservingBookings() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_11_12_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `repair_bookings` (
                            `bookingId` TEXT NOT NULL,
                            `customerName` TEXT NOT NULL,
                            `customerPhone` TEXT NOT NULL,
                            `alternatePhone` TEXT NOT NULL,
                            `address` TEXT NOT NULL,
                            `landmark` TEXT NOT NULL,
                            `city` TEXT NOT NULL,
                            `deviceModelName` TEXT NOT NULL,
                            `brandName` TEXT NOT NULL,
                            `issuesSummary` TEXT NOT NULL,
                            `issuesDetails` TEXT NOT NULL,
                            `customerNote` TEXT NOT NULL,
                            `scheduledDate` TEXT NOT NULL,
                            `timeSlot` TEXT NOT NULL,
                            `status` TEXT NOT NULL,
                            `isInspectionOnly` INTEGER NOT NULL,
                            `totalAmount` INTEGER NOT NULL,
                            `technicianName` TEXT NOT NULL,
                            `technicianPhone` TEXT NOT NULL,
                            `callCount` INTEGER NOT NULL,
                            `lastContactNote` TEXT NOT NULL,
                            `rating` INTEGER NOT NULL,
                            `cancellationReason` TEXT NOT NULL,
                            `bookingTimestamp` INTEGER NOT NULL,
                            `technicianUid` TEXT NOT NULL,
                            `technicianNotes` TEXT NOT NULL,
                            `proofPhotoUris` TEXT NOT NULL,
                            `paymentCollectionStatus` TEXT NOT NULL,
                            `completionOtp` TEXT NOT NULL,
                            `paymentMethod` TEXT NOT NULL,
                            `paymentReference` TEXT NOT NULL,
                            `completedAtMillis` INTEGER NOT NULL,
                            `warrantyMonths` INTEGER NOT NULL,
                            PRIMARY KEY(`bookingId`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `repair_bookings` VALUES (
                            'RD-11001', 'Aarav Patel', '+91 9876500112', '', 'Sector 18, Noida',
                            '', 'Delhi NCR', 'iPhone 15 Pro', 'Apple', 'OLED Screen Replacement',
                            'Cracked glass', 'Call at gate', 'Tomorrow', '2 PM - 4 PM',
                            'Technician Assigned', 0, 3999, 'Vikram Malhotra', '+91 9811234567',
                            0, '', 0, '', 1700000000000, 'vikram_uid', '', '', 'Pending',
                            '4821', 'Pay After Service', '', 0, 6
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_11_12.migrate(rawDb)

        rawDb.query(
            "SELECT customerNote, selectedAccessories, lastSyncedAtMillis FROM repair_bookings WHERE bookingId='RD-11001'"
        ).use { cursor ->
            assertTrue("Existing v11 booking row must survive v11->v12 migration", cursor.moveToFirst())
            assertEquals("Call at gate", cursor.getString(0))
            assertEquals("", cursor.getString(1))
            assertEquals(0L, cursor.getLong(2))
        }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun bookingSyncRepositoryPersistsNotesAndAccessoriesToRoomForOfflineAccess() = runBlocking {
        val onlineSyncRepo = BookingSyncRepository(
            bookingDao = db.bookingDao(),
            firestoreRepo = null,
            resolveIssues = { summary, _, total, _ ->
                if (summary.isBlank()) emptyList()
                else listOf(
                    RepairIssueItem(
                        id = "srv_oled",
                        title = summary,
                        subtitle = "OEM replacement",
                        warrantyText = "6 Months Warranty",
                        estimatedCost = total,
                        turnaroundMinutes = 30,
                        iconKey = "screen"
                    )
                )
            }
        )

        val remoteBooking = FirestoreBooking(
            id = "RD-55201",
            userId = "cust_1",
            customerName = "Meera Krishnan",
            customerPhone = "+91 98999 77888",
            alternatePhone = "+91 98111 66555",
            address = "B-14, Hauz Khas Enclave, New Delhi",
            landmark = "Near Main Market",
            city = "New Delhi",
            deviceModelName = "iPhone 15 Pro",
            brandName = "Apple",
            issuesSummary = "OLED Screen & Display Replacement",
            issuesDetails = "Vertical green line near top bezel",
            customerNote = "Please carry anti-dust case & call on arrival",
            scheduledDate = "Tomorrow",
            timeSlot = "4 PM - 6 PM",
            status = BookingStatus.ASSIGNED.displayName,
            isInspectionOnly = false,
            totalAmount = 4499L,
            technicianName = "Vikram Malhotra",
            technicianPhone = "+91 98112 34567",
            technicianUid = "vikram_uid",
            completionOtp = "7712",
            warrantyMonths = 6L,
            selectedAccessories = listOf("MagSafe Protective Case", "9D Tempered Glass")
        )

        val persisted = onlineSyncRepo.persistRemoteBookingToRoom(
            dto = remoteBooking,
            syncedAtMillis = 1_750_000_000_000L
        )
        assertEquals(listOf("MagSafe Protective Case", "9D Tempered Glass"), persisted.selectedAccessories)
        assertEquals(1_750_000_000_000L, persisted.lastSyncedAtMillis)

        // Verify raw Room entity persisted serialized accessories, customer note, and sync timestamp
        val roomEntity = db.bookingDao().getBookingByIdSync("RD-55201")
        assertNotNull(roomEntity)
        assertEquals("MagSafe Protective Case|||9D Tempered Glass", roomEntity?.selectedAccessories)
        assertEquals("Please carry anti-dust case & call on arrival", roomEntity?.customerNote)
        assertEquals(1_750_000_000_000L, roomEntity?.lastSyncedAtMillis)

        // Simulate offline technician access using a new BookingSyncRepository with no Firestore
        val offlineState = withTimeout(3_000L) {
            onlineSyncRepo.observeBookingDetail("RD-55201", hasCloudSession = false)
                .first { it !is BookingDetailSyncState.Loading }
                as BookingDetailSyncState.Ready
        }
        assertEquals(false, offlineState.isLiveFromFirestore)
        assertEquals("Meera Krishnan", offlineState.booking.customerName)
        assertEquals(
            listOf("MagSafe Protective Case", "9D Tempered Glass"),
            offlineState.booking.selectedAccessories
        )
        assertEquals("Please carry anti-dust case & call on arrival", offlineState.booking.customerNote)
        assertEquals("Vertical green line near top bezel", offlineState.booking.issuesDetails)
        assertEquals(1_750_000_000_000L, offlineState.lastSyncedAtMillis)
    }

    @Test
    fun dashboardActiveJobSummaryAndFirestoreDetailScreenDisplayServicesAccessoriesAndNotes() {
        val repo = newUnconfinedRepo()
        val repairIssue = RepairIssueItem(
            id = "issue_screen",
            title = "OLED Screen & Display Replacement",
            subtitle = "Cracked front glass",
            warrantyText = "6 Months Warranty",
            estimatedCost = 3499,
            turnaroundMinutes = 30,
            iconKey = "screen"
        )
        val booking = repo.createBooking(
            customerName = "Siddharth Verma",
            phone = "+91 98100 11223",
            address = "Tower B-704, Noida Sector 100",
            scheduledDate = "Today",
            timeSlot = "2 PM - 4 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 14 Pro",
            customIssues = listOf(repairIssue),
            customerNote = "Deliver 9D Tempered Glass and test Face ID",
            issuesDetails = "Corner crack; customer requested spare charger check",
            selectedAccessories = listOf("9D Tempered Glass", "25W Fast Charger")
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

        val viewModel = TechnicianViewModel(
            repository = repo,
            activeTechnicianUid = "vikram_uid",
            activeTechnicianName = "Vikram Malhotra",
            isFleetLead = false
        )

        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianPanelScreen(
                    viewModel = viewModel,
                    hasNotificationPermission = true,
                    onRequestNotificationPermission = {},
                    onOpenCustomerApp = {},
                    onExitTechnicianPortal = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Requirement 2: Dashboard active-job summary highlights customer name, primary service, and notes
        composeRule.onNodeWithTag("tech_active_job_summary_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_active_job_customer_name", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Siddharth Verma", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tech_active_job_primary_service", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Primary Service: OLED Screen & Display Replacement", useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tech_active_job_notes_preview", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Special Note: Deliver 9D Tempered Glass and test Face ID", useUnmergedTree = true)
            .assertIsDisplayed()

        // Navigate to Requirement 1 Detail Screen via dashboard View Details button
        composeRule.onNodeWithTag("tech_active_job_open_details_btn").performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("tech_booking_detail_screen", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Requirement 1: Detailed screen displays sync banner, booked services, selected accessories, and customer notes
        composeRule.onNodeWithTag("tech_detail_sync_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_booked_services_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("OLED Screen & Display Replacement", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tech_selected_accessories_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Selected Accessories (2)", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("9D Tempered Glass", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("25W Fast Charger", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_customer_requirements_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_issues_details_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tech_customer_note_box").performScrollTo().assertIsDisplayed()

        // Return to technician dashboard
        composeRule.onNodeWithTag("tech_detail_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_active_job_summary_card").assertIsDisplayed()
    }

    @Test
    fun technicianBookingDetailScreenRendersLoadingAndErrorRetryStates() {
        var retried = false
        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianBookingDetailScreen(
                    bookingId = "RD-99900",
                    detailState = BookingDetailSyncState.Error("Firestore network timeout"),
                    isRefreshing = false,
                    onBack = {},
                    onRefreshFromFirestore = { retried = true },
                    onAdvanceStatus = { _, _ -> },
                    onSaveNotesAndPayment = { _, _, _ -> },
                    onAddProofPhoto = { _, _ -> },
                    onRemoveProofPhoto = { _, _ -> },
                    onCompleteWithOtp = { _, _, _, _ -> false }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tech_detail_error").assertIsDisplayed()
        composeRule.onNodeWithText("Firestore network timeout").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_detail_retry_btn").performClick()
        assertTrue(retried)
    }
}
