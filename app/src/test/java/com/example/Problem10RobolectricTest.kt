package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.local.entity.WarrantyClaimEntity
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.PaymentMethodOption
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import com.example.data.model.WarrantyClaimItem
import com.example.data.model.WarrantyClaimStatus
import com.example.data.repository.RepairRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.MyRepairsScreen
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.ProofPhotoStorageHelper
import com.example.util.RepairInvoiceHelper
import com.example.util.RepairPaymentHelper
import com.example.util.RepairWarrantyHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Problem10RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private suspend fun withTestRepository(
        block: suspend (db: RepairDatabase, repository: RepairRepository) -> Unit
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, RepairDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repoJob = SupervisorJob()
        val repoScope = CoroutineScope(repoJob + Dispatchers.IO)
        val repository = RepairRepository(
            database = db,
            firestore = null,
            coroutineScope = repoScope
        )
        try {
            block(db, repository)
        } finally {
            repository.close()
            repoJob.cancelAndJoin()
            db.close()
        }
    }

    @Test
    fun warrantyHelperCalculatesMonthsExpiryAndEligibility() {
        assertEquals(6, RepairWarrantyHelper.parseWarrantyMonthsFromText("6 Months Doorstep Warranty"))
        assertEquals(12, RepairWarrantyHelper.parseWarrantyMonthsFromText("1 Year Replacement Warranty"))
        assertEquals(0, RepairWarrantyHelper.parseWarrantyMonthsFromText("No warranty"))

        val now = System.currentTimeMillis()
        val recentCompletion = RepairBooking(
            bookingId = "RD-10001",
            customerName = "Rohan Sharma",
            customerPhone = "+91 98111 00001",
            address = "Sector 18, Noida",
            deviceModelName = "iPhone 15 Pro",
            brandName = "Apple",
            selectedIssues = listOf(
                RepairIssueItem(
                    id = "issue_screen",
                    title = "Screen & OLED Replacement",
                    subtitle = "Cracked screen",
                    warrantyText = "6 Months Warranty",
                    estimatedCost = 4999,
                    turnaroundMinutes = 30,
                    iconKey = "screen"
                )
            ),
            scheduledDate = "Today",
            timeSlot = "2 PM - 4 PM",
            status = BookingStatus.COMPLETED,
            isInspectionOnly = false,
            totalAmount = 4999,
            completedAtMillis = now - 5L * 24L * 60L * 60L * 1000L,
            warrantyMonths = 6
        )

        val summary = RepairWarrantyHelper.summarizeWarranty(recentCompletion, nowMillis = now)
        assertTrue(summary.isCompleted)
        assertTrue(summary.isEligibleForClaim)
        assertEquals(6, summary.warrantyMonths)
        assertTrue(summary.remainingDays > 150)

        val inspectionOnly = recentCompletion.copy(isInspectionOnly = true, warrantyMonths = 0)
        assertFalse(RepairWarrantyHelper.isWithinWarranty(inspectionOnly, nowMillis = now))

        val expiredBooking = recentCompletion.copy(
            completedAtMillis = now - 400L * 24L * 60L * 60L * 1000L,
            warrantyMonths = 6
        )
        assertFalse(RepairWarrantyHelper.isWithinWarranty(expiredBooking, nowMillis = now))
    }

    @Test
    fun invoiceHelperCalculatesInclusiveGstAndBuildsPdfBytes() {
        val gst = RepairInvoiceHelper.calculateInclusiveGst(1180)
        assertEquals("998714", gst.sacCode)
        assertEquals(1180, gst.grossTotal)
        assertEquals(1000.0, gst.taxableValue, 0.01)
        assertEquals(90.0, gst.cgstAmount, 0.01)
        assertEquals(90.0, gst.sgstAmount, 0.01)
        assertEquals(180.0, gst.totalGst, 0.01)

        val booking = RepairBooking(
            bookingId = "RD-77210",
            customerName = "Ananya Verma",
            customerPhone = "+91 98765 11223",
            address = "Indirapuram, Ghaziabad",
            deviceModelName = "Galaxy S24 Ultra",
            brandName = "Samsung",
            selectedIssues = emptyList(),
            issuesDetails = "Screen & Digitizer Fix",
            scheduledDate = "Yesterday",
            timeSlot = "4 PM - 6 PM",
            status = BookingStatus.COMPLETED,
            totalAmount = 1180,
            paymentMethod = PaymentMethodOption.UPI_PREPAY.displayName,
            paymentCollectionStatus = PaymentCollectionStatus.PAID_ONLINE.displayName,
            paymentReference = "UTR418293019284",
            completedAtMillis = System.currentTimeMillis(),
            warrantyMonths = 6
        )

        val pdfBytes = RepairInvoiceHelper.generateInvoicePdfBytes(booking)
        assertTrue("PDF byte stream must be non-empty", pdfBytes.size > 100)
        val header = String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }

    @Test
    fun paymentHelperBuildsUpiUriAndParsesResponses() {
        val uri = RepairPaymentHelper.buildUpiPaymentUri(
            amountInr = 2499,
            bookingRef = "RD-55112",
            note = "iPhone 15 Screen"
        )
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)
        assertEquals(RepairPaymentHelper.MERCHANT_VPA, uri.getQueryParameter("pa"))
        assertEquals("2499.00", uri.getQueryParameter("am"))
        assertEquals("INR", uri.getQueryParameter("cu"))
        assertEquals("RD-55112", uri.getQueryParameter("tr"))

        val successIntent = Intent().apply {
            putExtra("response", "txnId=TXN123&Status=SUCCESS&ApprovalRefNo=UTR99887766")
        }
        val parsedSuccess = RepairPaymentHelper.parseUpiResponse(successIntent)
        assertTrue(parsedSuccess.isSuccess)
        assertEquals("UTR99887766", parsedSuccess.transactionRef)

        val failedIntent = Intent().apply {
            putExtra("response", "Status=FAILURE")
        }
        val parsedFail = RepairPaymentHelper.parseUpiResponse(failedIntent)
        assertFalse(parsedFail.isSuccess)
        assertEquals("FAILURE", parsedFail.statusLabel)

        val submittedIntent = Intent().apply {
            putExtra("response", "Status=SUBMITTED&txnRef=UTR99887766")
        }
        val parsedSubmitted = RepairPaymentHelper.parseUpiResponse(submittedIntent)
        assertFalse("Unsettled SUBMITTED UPI status must not mark payment confirmed", parsedSubmitted.isSuccess)

        val missingRefSuccessIntent = Intent().apply {
            putExtra("response", "Status=SUCCESS")
        }
        val parsedMissingRef = RepairPaymentHelper.parseUpiResponse(missingRefSuccessIntent)
        assertFalse("SUCCESS without valid bank txnRef must be rejected", parsedMissingRef.isSuccess)
        assertEquals("MISSING_TXN_REF", parsedMissingRef.statusLabel)
    }

    @Test
    fun proofPhotoStorageHelperRejectsRemoteUrlsAndExternalPaths() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "https://attacker.example/pixel.png"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "http://attacker.example/pixel.png"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "javascript:alert(1)"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "data:image/png;base64,AAAA"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "file:///etc/passwd"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel(context, "/etc/passwd"))
        assertEquals(null, ProofPhotoStorageHelper.resolveDisplayModel("https://attacker.example/pixel.png"))
    }

    @Test
    fun repositoryPersistsUpiPrepayAndWarrantyClaimsLifecycle() = runBlocking {
        withTestRepository { db, repository ->
            val created = repository.createBooking(
                customerName = "Kabir Singh",
                phone = "+91 98222 33445",
                address = "Hauz Khas, New Delhi",
                scheduledDate = "Tomorrow",
                timeSlot = "10 AM - 12 PM",
                isInspectionOnly = false,
                customBrandName = "Apple",
                customModelName = "iPhone 15 Pro",
                customIssues = listOf(
                    RepairIssueItem(
                        id = "issue_screen",
                        title = "Broken Screen / Display",
                        subtitle = "Cracked OLED",
                        warrantyText = "6 Months Warranty",
                        estimatedCost = 4999,
                        turnaroundMinutes = 30,
                        iconKey = "screen"
                    )
                ),
                paymentMethod = PaymentMethodOption.UPI_PREPAY.displayName,
                paymentReference = "UTR8877665544"
            )

            assertEquals(PaymentMethodOption.UPI_PREPAY.displayName, created.paymentMethod)
            assertEquals("UTR8877665544", created.paymentReference)
            assertEquals(PaymentCollectionStatus.PAID_ONLINE.displayName, created.paymentCollectionStatus)

            repository.updateBookingStatus(created.bookingId, BookingStatus.COMPLETED, "Rajesh Kumar")
            val updatedBooking = repository.bookings.value.first { it.bookingId == created.bookingId }
            assertEquals(BookingStatus.COMPLETED, updatedBooking.status)
            assertTrue("completedAtMillis should be stamped on completion", updatedBooking.completedAtMillis > 0L)

            val (badOk, _) = repository.submitWarrantyClaim(created.bookingId, "ok")
            assertFalse("Short issue description should be rejected", badOk)

            val (ok, msg) = repository.submitWarrantyClaim(
                bookingId = created.bookingId,
                issueDescription = "TrueTone flicker observed near upper notch after display fit"
            )
            assertTrue("Valid warranty claim should succeed: $msg", ok)

            val claims = withTimeout(3000L) {
                db.warrantyClaimDao().getAllClaims().first { it.isNotEmpty() }
            }
            assertEquals(1, claims.size)
            val savedClaim = claims.first()
            assertEquals(created.bookingId, savedClaim.bookingId)
            assertEquals(WarrantyClaimStatus.SUBMITTED.displayName, savedClaim.status)

            repository.updateWarrantyClaimStatus(
                claimId = savedClaim.claimId,
                newStatus = WarrantyClaimStatus.APPROVED,
                resolutionNotes = "Senior technician assigned for free doorstep panel swap"
            )
            val afterUpdate = withTimeout(3000L) {
                db.warrantyClaimDao().getAllClaims().first { list ->
                    list.firstOrNull()?.status == WarrantyClaimStatus.APPROVED.displayName
                }
            }.first()
            assertEquals(WarrantyClaimStatus.APPROVED.displayName, afterUpdate.status)
            assertEquals("Senior technician assigned for free doorstep panel swap", afterUpdate.resolutionNotes)
        }
    }

    @Test
    fun migration10To11PreservesBookingsAndCreatesWarrantyClaimsTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_10_11_test.db"
        context.deleteDatabase(dbName)

        // Create a v10 SQLite database directly without v11 columns
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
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
                            PRIMARY KEY(`bookingId`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `repair_bookings` VALUES (
                            'RD-10999', 'Legacy User', '+91 9900011223', '', 'Sector 62, Noida',
                            '', 'Delhi NCR', 'iPhone 14', 'Apple', 'Screen Replacement', '', '',
                            'Tomorrow', '2 PM - 4 PM', 'Completed & Tested', 0, 3999,
                            'Vikram', '+91 9811234567', 0, '', 5, '', 1700000000000,
                            '', '', '', 'Cash Collected (COD)', '1234'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_10_11.migrate(rawDb)

        rawDb.query("SELECT paymentMethod, paymentReference, completedAtMillis, warrantyMonths FROM repair_bookings WHERE bookingId='RD-10999'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Pay After Service", cursor.getString(0))
                assertEquals("", cursor.getString(1))
                assertEquals(0L, cursor.getLong(2))
                assertEquals(6, cursor.getInt(3))
            }

        rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='warranty_claims'")
            .use { cursor ->
                assertTrue("warranty_claims table must exist after v10->v11 migration", cursor.moveToFirst())
            }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun customerMyRepairsScreenOpensInvoiceAndSubmitsWarrantyClaim() {
        val completedBooking = RepairBooking(
            bookingId = "RD-88201",
            customerName = "Priya Nair",
            customerPhone = "+91 98100 55443",
            address = "Saket, New Delhi",
            deviceModelName = "iPhone 15 Pro",
            brandName = "Apple",
            selectedIssues = listOf(
                RepairIssueItem(
                    id = "issue_screen",
                    title = "Screen Replacement",
                    subtitle = "Cracked OLED",
                    warrantyText = "6 Months Warranty",
                    estimatedCost = 4999,
                    turnaroundMinutes = 30,
                    iconKey = "screen"
                )
            ),
            scheduledDate = "Yesterday",
            timeSlot = "2 PM - 4 PM",
            status = BookingStatus.COMPLETED,
            isInspectionOnly = false,
            totalAmount = 4999,
            technicianName = "Rajesh Kumar",
            paymentMethod = PaymentMethodOption.UPI_PREPAY.displayName,
            paymentCollectionStatus = PaymentCollectionStatus.PAID_ONLINE.displayName,
            paymentReference = "UTR1234567890",
            completedAtMillis = System.currentTimeMillis() - 86_400_000L,
            warrantyMonths = 6
        )

        var submittedDesc: String? = null
        composeRule.setContent {
            RepairDekhoTheme {
                MyRepairsScreen(
                    bookings = listOf(completedBooking),
                    warrantyClaims = emptyList(),
                    onBookNewRepairClick = {},
                    onSubmitWarrantyClaim = { bookingId, desc ->
                        submittedDesc = "$bookingId:$desc"
                        true to "Warranty claim WC-99001 submitted!"
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("booking_warranty_RD-88201").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("View Invoice & Warranty").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("invoice_save_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_print_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_claim_warranty_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("warranty_claim_issue_input")
            .performTextInput("Ghost touch issue returned on top bezel")
        composeRule.onNodeWithTag("submit_warranty_claim_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("RD-88201:Ghost touch issue returned on top bezel", submittedDesc)
        composeRule.onNodeWithTag("warranty_claim_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun adminPanelClaimsTabUpdatesClaimStatusAndCatalogTabNavigates() {
        val sampleClaim = WarrantyClaimItem(
            claimId = "WC-40012",
            bookingId = "RD-88201",
            userId = "user_1",
            customerName = "Priya Nair",
            customerPhone = "+91 98100 55443",
            deviceModelName = "iPhone 15 Pro",
            brandName = "Apple",
            issueDescription = "Dead pixel cluster appeared after 10 days",
            status = WarrantyClaimStatus.SUBMITTED
        )

        var updatedTuple: Triple<String, WarrantyClaimStatus, String>? = null
        composeRule.setContent {
            RepairDekhoTheme {
                AdminPanelScreen(
                    serviceableAreas = emptyList(),
                    bookings = emptyList(),
                    warrantyClaims = listOf(sampleClaim),
                    onAddArea = { _, _, _, _ -> },
                    onToggleAreaStatus = { _, _ -> },
                    onDeleteArea = {},
                    onUpdateBookingStatus = { _, _, _ -> },
                    onUpdateWarrantyClaimStatus = { id, status, notes ->
                        updatedTuple = Triple(id, status, notes)
                    },
                    onExitAdmin = {},
                    onResetOnboardingForTesting = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Navigate to Claims tab
        composeRule.onNodeWithTag("admin_tab_claims").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_claims_list")
            .performScrollToNode(hasTestTag("admin_claim_card_WC-40012"))
        composeRule.onNodeWithTag("admin_claim_card_WC-40012").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_claim_update_WC-40012").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("admin_claim_status_option_RESOLVED").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_claim_notes_input")
            .performScrollTo()
            .performTextInput("Replaced OLED panel under warranty free of charge")
        composeRule.onNodeWithTag("admin_claim_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(
            Triple("WC-40012", WarrantyClaimStatus.RESOLVED, "Replaced OLED panel under warranty free of charge"),
            updatedTuple
        )

        // Verify Catalog navigation button remains accessible for Models & Services management
        composeRule.onNodeWithTag("admin_tab_catalog").performClick()
        composeRule.waitForIdle()
    }
}
