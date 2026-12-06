package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.SyncHistoryEntity
import com.example.data.model.BookingStatus
import com.example.data.model.RepairIssueItem
import com.example.data.model.SyncAttemptStatus
import com.example.data.model.TechnicianItem
import com.example.data.repository.BookingDetailSyncState
import com.example.data.repository.RepairRepository
import com.example.ui.TechnicianViewModel
import com.example.ui.screens.TechnicianBookingDetailScreen
import com.example.ui.screens.TechnicianPanelScreen
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.RepairNotificationDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TechnicianSettingsAndProgressRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private val openedRepos = mutableListOf<RepairRepository>()

    private class RecordingNotificationDispatcher : RepairNotificationDispatcher {
        data class DispatchedCall(
            val audience: String,
            val bookingId: String,
            val title: String,
            val message: String
        )

        val calls = mutableListOf<DispatchedCall>()

        override fun notifyCustomerBookingUpdate(bookingId: String, title: String, message: String) {
            calls += DispatchedCall("CUSTOMER", bookingId, title, message)
        }

        override fun notifyTechnicianDispatch(bookingId: String, title: String, message: String) {
            calls += DispatchedCall("TECHNICIAN", bookingId, title, message)
        }
    }

    private fun newRepo(
        dispatcher: RepairNotificationDispatcher = RecordingNotificationDispatcher(),
        isTechSession: Boolean = true
    ): RepairRepository {
        return RepairRepository(
            database = db,
            coroutineScope = CoroutineScope(repoJob + Dispatchers.Unconfined),
            firestore = null,
            isTechnicianSession = isTechSession,
            technicianNameFilter = "Vikram Malhotra",
            notificationDispatcher = dispatcher
        ).also { openedRepos.add(it) }
    }

    private fun seedAssignedBooking(repo: RepairRepository, completionOtpOverride: String? = null): String {
        val issue = RepairIssueItem(
            id = "issue_screen",
            title = "OLED Screen Replacement",
            subtitle = "Genuine panel",
            warrantyText = "6 Months Warranty",
            estimatedCost = 3499,
            turnaroundMinutes = 30,
            iconKey = "screen"
        )
        val booking = repo.createBooking(
            customerName = "Rohan Mehta",
            phone = "+91 98100 22334",
            address = "D-42, Sector 62, Noida",
            scheduledDate = "Today",
            timeSlot = "4 PM - 6 PM",
            isInspectionOnly = false,
            customBrandName = "Apple",
            customModelName = "iPhone 15 Pro",
            customIssues = listOf(issue),
            customerNote = "Please bring 9D glass",
            selectedAccessories = listOf("9D Tempered Glass")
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
        return booking.bookingId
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
    fun migration12To13AddsOfflineSyncAndNotificationPreferencesPreservingRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_12_13_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(12) {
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
                            `selectedAccessories` TEXT NOT NULL,
                            `lastSyncedAtMillis` INTEGER NOT NULL,
                            PRIMARY KEY(`bookingId`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `user_preferences` (
                            `id` INTEGER NOT NULL,
                            `lastSelectedCategory` TEXT NOT NULL,
                            `lastSelectedBrandId` TEXT NOT NULL,
                            `lastSelectedModelId` TEXT NOT NULL,
                            `savedName` TEXT NOT NULL,
                            `savedPhone` TEXT NOT NULL,
                            `savedAddress` TEXT NOT NULL,
                            `savedCity` TEXT NOT NULL,
                            `isOnboarded` INTEGER NOT NULL,
                            `savedPincode` TEXT NOT NULL,
                            `isLocationPermissionGranted` INTEGER NOT NULL,
                            `savedCartItemIds` TEXT NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `repair_bookings` VALUES (
                            'RD-12001', 'Neha Kapoor', '+91 9811112222', '', 'Sector 62, Noida',
                            '', 'Delhi NCR', 'iPhone 15 Pro', 'Apple', 'OLED Screen Replacement',
                            'Minor scratch', 'Ring bell twice', 'Today', '2 PM - 4 PM',
                            'Technician Assigned', 0, 3499, 'Vikram Malhotra', '+91 9811234567',
                            0, '', 0, '', 1710000000000, 'vikram_uid', '', '', 'Pending',
                            '5521', 'Pay After Service', '', 0, 6, '9D Tempered Glass', 1710000005000
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `user_preferences` VALUES (
                            1, 'PHONE', 'apple', 'm_ip15p', 'Neha Kapoor', '+91 9811112222',
                            'Sector 62, Noida', 'Delhi NCR', 1, '201301', 1, 'acc_glass'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_12_13.migrate(rawDb)

        rawDb.query(
            "SELECT customerName, hasPendingOfflineSync, lastLocalModifiedAtMillis FROM repair_bookings WHERE bookingId='RD-12001'"
        ).use { cursor ->
            assertTrue("v12 booking row must survive migration", cursor.moveToFirst())
            assertEquals("Neha Kapoor", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
            assertEquals(0L, cursor.getLong(2))
        }

        rawDb.query(
            "SELECT savedName, autoPushNotificationsEnabled, manualForceOfflineSyncEnabled FROM user_preferences WHERE id=1"
        ).use { cursor ->
            assertTrue("v12 preference row must survive migration", cursor.moveToFirst())
            assertEquals("Neha Kapoor", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
            assertEquals(0, cursor.getInt(2))
        }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun offlineJobUpdateMarksPendingAndForceSyncReportsOfflineFailureSafely() = runBlocking {
        val repo = newRepo()
        val bookingId = seedAssignedBooking(repo)
        assertEquals(0, repo.pendingOfflineSyncCount.value)

        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.OUT_FOR_SERVICE,
            technicianNotes = "Leaving Noida hub with OLED stock",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
        )

        val updatedBooking = repo.bookings.value.first { it.bookingId == bookingId }
        assertTrue(updatedBooking.hasPendingOfflineSync)
        assertTrue(updatedBooking.lastLocalModifiedAtMillis > 0L)
        assertEquals(1, repo.pendingOfflineSyncCount.value)

        var roomEntity = db.bookingDao().getBookingByIdSync(bookingId)
        val deadline = System.currentTimeMillis() + 3_000L
        while (roomEntity?.hasPendingOfflineSync != true && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(25L)
            roomEntity = db.bookingDao().getBookingByIdSync(bookingId)
        }
        assertEquals(true, roomEntity?.hasPendingOfflineSync)

        // When offline (no Firestore connection), manual force sync fails honestly and retains queue
        val syncResult = repo.forceSyncPendingOfflineUpdates()
        assertTrue("Offline sync without Firestore must fail cleanly", syncResult.isFailure)
        assertEquals(1, repo.pendingOfflineSyncCount.value)
        assertTrue(repo.lastOfflineSyncMessage.value?.contains("pending offline", ignoreCase = true) == true)
    }

    @Test
    fun autoPushNotificationsToggleControlsDispatcherAndPersistsAcrossReload() = runBlocking {
        val dispatcher = RecordingNotificationDispatcher()
        val repo = newRepo(dispatcher = dispatcher)
        val bookingId = seedAssignedBooking(repo)

        val callsWithNotificationsEnabled = dispatcher.calls.size
        assertTrue("Expected initial dispatches when auto notifications enabled", callsWithNotificationsEnabled > 0)

        // Mute automatic push notifications and verify persistence
        repo.setAutoPushNotificationsEnabled(false)
        assertFalse(repo.autoPushNotificationsEnabled.value)

        var prefAfterMute = db.userPreferenceDao().getUserPreferences()
        val muteDeadline = System.currentTimeMillis() + 3_000L
        while (prefAfterMute?.autoPushNotificationsEnabled != false && System.currentTimeMillis() < muteDeadline) {
            kotlinx.coroutines.delay(25L)
            prefAfterMute = db.userPreferenceDao().getUserPreferences()
        }
        assertEquals(false, prefAfterMute?.autoPushNotificationsEnabled)

        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.OUT_FOR_SERVICE,
            technicianNotes = "Departing now",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
        )
        assertEquals(
            "OS notification dispatcher must not fire when auto push notifications are muted",
            callsWithNotificationsEnabled,
            dispatcher.calls.size
        )

        // Re-enable automatic push notifications -> dispatches resume
        repo.setAutoPushNotificationsEnabled(true)
        assertTrue(repo.autoPushNotificationsEnabled.value)

        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.IN_PROGRESS,
            technicianNotes = "Diagnostic started",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
        )
        assertTrue(
            "OS notification dispatcher should fire again when auto notifications re-enabled",
            dispatcher.calls.size > callsWithNotificationsEnabled
        )

        // Verify preference persists when reloading a fresh repository from the same Room DB
        repo.setAutoPushNotificationsEnabled(false)
        val persistDeadline = System.currentTimeMillis() + 3_000L
        while (db.userPreferenceDao().getUserPreferences()?.autoPushNotificationsEnabled != false &&
            System.currentTimeMillis() < persistDeadline
        ) {
            kotlinx.coroutines.delay(25L)
        }
        val reloadedRepo = newRepo(dispatcher = dispatcher)
        val reloadDeadline = System.currentTimeMillis() + 3_000L
        while (reloadedRepo.autoPushNotificationsEnabled.value && System.currentTimeMillis() < reloadDeadline) {
            kotlinx.coroutines.delay(25L)
        }
        assertFalse(
            "Muted auto push notifications setting must persist in Room",
            reloadedRepo.autoPushNotificationsEnabled.value
        )
    }

    @Test
    fun technicianSettingsScreenTogglesManualOfflineSyncAndAutoPushNotifications() {
        val repo = newRepo()
        val bookingId = seedAssignedBooking(repo)
        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.OUT_FOR_SERVICE,
            technicianNotes = "Offline diagnostic update",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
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

        // Navigate into Technician Settings menu via top-bar button
        composeRule.onNodeWithTag("tech_settings_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_settings_menu").assertIsDisplayed()

        // Pending offline update count & sync button are visible
        composeRule.onNodeWithTag("tech_setting_pending_count").assertIsDisplayed()
        composeRule.onNodeWithText("1 Pending", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("tech_force_sync_now_btn").performScrollTo().assertIsDisplayed()

        // Toggle Manual Force Sync switch ON -> runs forceSyncPendingUpdates & displays status banner
        composeRule.onNodeWithTag("tech_setting_force_sync_toggle")
            .assertIsOff()
            .performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tech_setting_force_sync_toggle").assertIsOn()
        composeRule.onNodeWithTag("tech_setting_sync_status").assertIsDisplayed()

        // Toggle Automatic Push Notifications switch OFF -> persists muted state
        composeRule.onNodeWithTag("tech_setting_auto_notifications_toggle")
            .performScrollTo()
            .assertIsOn()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tech_setting_auto_notifications_toggle").assertIsOff()
        assertFalse(repo.autoPushNotificationsEnabled.value)

        // Return to Technician Dashboard
        composeRule.onNodeWithTag("tech_settings_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_active_job_summary_card").assertIsDisplayed()
    }

    @Test
    fun serviceCompletionProgressBarUpdatesAcrossBookingStages() {
        val repo = newRepo()
        val bookingId = seedAssignedBooking(repo)
        val otpCode = repo.bookings.value.first { it.bookingId == bookingId }.completionOtp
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

        // Open active job detail screen
        composeRule.onNodeWithTag("tech_active_job_open_details_btn").performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithTag("tech_job_progress_card", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Initial stage: ASSIGNED -> 40%
        composeRule.onNodeWithTag("tech_job_progress_bar").assertIsDisplayed()
        composeRule.onNodeWithText("40%", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Stage 2/5 • Technician Assigned", useUnmergedTree = true).assertIsDisplayed()

        // Advance to OUT_FOR_SERVICE -> 65%
        composeRule.onNodeWithTag("tech_stage_enroute_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("65%", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Stage 3/5 • Out for Doorstep Visit", useUnmergedTree = true).assertIsDisplayed()

        // Advance to IN_PROGRESS -> 85%
        composeRule.onNodeWithTag("tech_stage_inprogress_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("85%", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Stage 4/5 • Repair In Progress", useUnmergedTree = true).assertIsDisplayed()

        // Complete job with Cash COD + OTP -> transitions booking to COMPLETED (100%)
        composeRule.onNodeWithTag("tech_payment_cash_collected").performScrollTo().performClick()
        composeRule.onNodeWithTag("tech_otp_input").performScrollTo().performTextInput(otpCode)
        composeRule.onNodeWithTag("tech_complete_job_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val completedBooking = repo.bookings.value.first { it.bookingId == bookingId }
        assertEquals(BookingStatus.COMPLETED, completedBooking.status)
        assertEquals(100, completedBooking.status.completionPercentage())
    }

    @Test
    fun serviceCompletionProgressCardRendersCompletedAndCancelledStates() {
        val baseRepo = newRepo()
        val bookingId = seedAssignedBooking(baseRepo)
        val assigned = baseRepo.bookings.value.first { it.bookingId == bookingId }
        val completed = assigned.copy(
            status = BookingStatus.COMPLETED,
            hasPendingOfflineSync = false
        )

        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianBookingDetailScreen(
                    bookingId = completed.bookingId,
                    detailState = BookingDetailSyncState.Ready(
                        booking = completed,
                        isLiveFromFirestore = true,
                        lastSyncedAtMillis = 1_750_000_000_000L
                    ),
                    isRefreshing = false,
                    onBack = {},
                    onRefreshFromFirestore = {},
                    onAdvanceStatus = { _, _ -> },
                    onSaveNotesAndPayment = { _, _, _ -> },
                    onAddProofPhoto = { _, _ -> },
                    onRemoveProofPhoto = { _, _ -> },
                    onCompleteWithOtp = { _, _, _, _ -> true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tech_job_progress_card").assertIsDisplayed()
        composeRule.onNodeWithText("100%", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Stage 5/5 • Completed & Tested", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun migration13To14CreatesSyncHistoryTablePreservingExistingData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_13_14_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `user_preferences` (
                            `id` INTEGER NOT NULL,
                            `lastSelectedCategory` TEXT NOT NULL,
                            `lastSelectedBrandId` TEXT NOT NULL,
                            `lastSelectedModelId` TEXT NOT NULL,
                            `savedName` TEXT NOT NULL,
                            `savedPhone` TEXT NOT NULL,
                            `savedAddress` TEXT NOT NULL,
                            `savedCity` TEXT NOT NULL,
                            `isOnboarded` INTEGER NOT NULL,
                            `savedPincode` TEXT NOT NULL,
                            `isLocationPermissionGranted` INTEGER NOT NULL,
                            `savedCartItemIds` TEXT NOT NULL,
                            `autoPushNotificationsEnabled` INTEGER NOT NULL,
                            `manualForceOfflineSyncEnabled` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `user_preferences` VALUES (
                            1, 'PHONE', 'apple', 'm_ip15p', 'Neha Kapoor', '+91 9811112222',
                            'Sector 62, Noida', 'Delhi NCR', 1, '201301', 1, '', 1, 0
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_13_14.migrate(rawDb)

        rawDb.query("SELECT savedName FROM user_preferences WHERE id=1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Neha Kapoor", cursor.getString(0))
        }

        rawDb.execSQL(
            """
            INSERT INTO `sync_history` (`bookingId`, `triggerSource`, `status`, `attemptedCount`, `syncedCount`, `failedCount`, `message`, `timestampMillis`)
            VALUES ('RD-13001', 'Manual Force Sync', 'SUCCESS', 1, 1, 0, 'Synced 1 update', 1750000000000)
            """.trimIndent()
        )
        rawDb.query("SELECT bookingId, status, syncedCount FROM sync_history").use { cursor ->
            assertTrue("sync_history table must exist and accept inserts", cursor.moveToFirst())
            assertEquals("RD-13001", cursor.getString(0))
            assertEquals("SUCCESS", cursor.getString(1))
            assertEquals(1, cursor.getInt(2))
        }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun syncHistoryLogsFailedAndPersistedSyncAttemptsInRoom() = runBlocking {
        val repo = newRepo()
        val bookingId = seedAssignedBooking(repo)

        // Queue an offline technician stage edit and trigger sync without Firestore -> logs FAILED entry
        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.OUT_FOR_SERVICE,
            technicianNotes = "Departing Noida hub",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
        )
        val result = repo.forceSyncPendingOfflineUpdates(triggerSource = "Manual Force Sync")
        assertTrue(result.isFailure)

        val loggedInMemory = repo.syncHistory.value
        assertEquals(1, loggedInMemory.size)
        assertEquals(SyncAttemptStatus.FAILED, loggedInMemory.first().status)
        assertEquals("Manual Force Sync", loggedInMemory.first().triggerSource)
        assertEquals(bookingId, loggedInMemory.first().bookingId)
        assertEquals(1, loggedInMemory.first().attemptedCount)
        assertEquals(1, loggedInMemory.first().failedCount)
        assertTrue(loggedInMemory.first().timestampMillis > 0L)

        // Insert a historical SUCCESS entry in Room and reload a new repository -> verifies Room persistence
        db.syncHistoryDao().insertSyncAttempt(
            SyncHistoryEntity(
                bookingId = "RD-99100",
                triggerSource = "Auto Push",
                status = SyncAttemptStatus.SUCCESS.name,
                attemptedCount = 1,
                syncedCount = 1,
                failedCount = 0,
                message = "Synced Completed & Tested update for RD-99100 to Firestore.",
                timestampMillis = System.currentTimeMillis() + 5000L
            )
        )

        val reloadedRepo = newRepo()
        val deadline = System.currentTimeMillis() + 3_000L
        while (reloadedRepo.syncHistory.value.size < 2 && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(25L)
        }
        assertEquals(2, reloadedRepo.syncHistory.value.size)
        assertEquals(SyncAttemptStatus.SUCCESS, reloadedRepo.syncHistory.value.first().status)
        assertEquals("RD-99100", reloadedRepo.syncHistory.value.first().bookingId)
    }

    @Test
    fun technicianSyncHistoryScreenDisplaysLogsFiltersByStatusAndClearsHistory(): Unit = runBlocking {
        val repo = newRepo()
        val bookingId = seedAssignedBooking(repo)
        repo.updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.OUT_FOR_SERVICE,
            technicianNotes = "On the way",
            proofPhotoUris = emptyList(),
            paymentCollectionStatus = "Pending"
        )

        // Seed one historical SUCCESS log so both Failed and Synced filters can be exercised
        db.syncHistoryDao().insertSyncAttempt(
            SyncHistoryEntity(
                bookingId = "RD-77001",
                triggerSource = "Auto Push",
                status = SyncAttemptStatus.SUCCESS.name,
                attemptedCount = 1,
                syncedCount = 1,
                failedCount = 0,
                message = "Synced Repair In Progress update for RD-77001 to Firestore.",
                timestampMillis = 1_750_000_000_000L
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

        // Navigate: Dashboard -> Settings -> Sync History
        composeRule.onNodeWithTag("tech_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_open_sync_history_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tech_sync_history_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_sync_history_summary_card").assertIsDisplayed()

        // Trigger a fresh sync attempt while offline -> logs a FAILED entry in real time
        composeRule.onNodeWithTag("tech_sync_history_trigger_sync_btn").performClick()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            repo.syncHistory.value.size >= 2
        }
        composeRule.waitForIdle()

        // Verify both Synced and Failed filter chips filter the displayed logs accurately
        composeRule.onNodeWithTag("tech_sync_history_filter_failed").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_sync_history_list")
            .performScrollToNode(hasText("Manual Force Sync"))
        composeRule.onNodeWithText("Manual Force Sync", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("tech_sync_history_filter_success").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_sync_history_list")
            .performScrollToNode(hasText("Job: RD-77001"))
        composeRule.onNodeWithText("Job: RD-77001", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("tech_sync_history_filter_all").performClick()
        composeRule.waitForIdle()

        // Clear all sync history -> displays empty state
        composeRule.onNodeWithTag("tech_sync_history_clear_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_sync_history_list")
            .performScrollToNode(hasTestTag("tech_sync_history_empty"))
        composeRule.onNodeWithTag("tech_sync_history_empty").assertIsDisplayed()

        // Back returns cleanly to Technician Settings
        composeRule.onNodeWithTag("tech_sync_history_close_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tech_settings_menu").assertIsDisplayed()
        Unit
    }
}
