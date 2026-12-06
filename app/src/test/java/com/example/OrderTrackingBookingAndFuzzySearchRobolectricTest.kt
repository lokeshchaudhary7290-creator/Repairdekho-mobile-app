package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.model.SimpleRepairOrderStatus
import com.example.data.repository.RepairRepository
import com.example.ui.AppTab
import com.example.ui.RepairViewModel
import com.example.ui.screens.BookMobileRepairScreen
import com.example.ui.screens.MobileRepairServicesScreen
import com.example.ui.screens.RepairOrderStatusScreen
import com.example.ui.theme.RepairDekhoTheme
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
class OrderTrackingBookingAndFuzzySearchRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private val openedRepos = mutableListOf<RepairRepository>()

    private fun newRepo(): RepairRepository {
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
    fun migration15To16CreatesMobileRepairOrdersAndStatusHistoryTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_15_16_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(15) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `device_brands` (
                            `id` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `shortCode` TEXT NOT NULL,
                            `brandColorHex` INTEGER NOT NULL,
                            `textColorHex` INTEGER NOT NULL,
                            `sortOrder` INTEGER NOT NULL,
                            `isActive` INTEGER NOT NULL,
                            `lastUpdated` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `device_brands` VALUES ('apple', 'Apple', 'APL', 4278190080, 4294967295, 0, 1, 1750000000000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_15_16.migrate(rawDb)

        rawDb.query("SELECT name FROM device_brands WHERE id='apple'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Apple", cursor.getString(0))
        }

        rawDb.execSQL(
            """
            INSERT INTO `mobile_repair_orders` (
                `orderId`, `bookingId`, `deviceBrand`, `deviceModel`, `issueDescription`,
                `preferredAppointmentTime`, `customerName`, `customerPhone`, `customerAddress`,
                `selectedServiceTitle`, `estimatedPrice`, `status`, `createdAtMillis`, `updatedAtMillis`
            ) VALUES (
                'RD-90001', 'RD-90001', 'Apple', 'iPhone 15 Pro', 'Broken OLED display',
                'Tomorrow • 10 AM - 12 PM', 'Aarav', '+91 9811112222', 'Noida Sector 18',
                'OLED Screen Replacement', 3299, 'Requested', 1750000000000, 1750000000000
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            INSERT INTO `repair_order_status_history` (
                `orderId`, `previousStatus`, `newStatus`, `statusNote`, `updatedBy`, `changedAtMillis`
            ) VALUES (
                'RD-90001', '', 'Requested', 'Initial request saved', 'Customer', 1750000000000
            )
            """.trimIndent()
        )

        rawDb.query("SELECT deviceBrand, status FROM mobile_repair_orders WHERE orderId='RD-90001'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Apple", cursor.getString(0))
            assertEquals("Requested", cursor.getString(1))
        }
        rawDb.query("SELECT newStatus FROM repair_order_status_history WHERE orderId='RD-90001'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Requested", cursor.getString(0))
        }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun fuzzySearchRoomQueryMatchesBrandModelKeywordTyposAndSubsequences() = runBlocking {
        val repo = newRepo()
        val viewModel = RepairViewModel(repo)

        withTimeout(5_000L) {
            while (viewModel.categorizedServicesCatalogFlow.value.isEmpty()) {
                delay(25L)
            }
        }

        // 1. Typo brand fuzzy search in Room ("samung" -> Samsung)
        val samsungTypoCatalog = withTimeout(3_000L) {
            repo.searchCatalogInRoom("samung").first { it.isNotEmpty() }
        }
        assertTrue(samsungTypoCatalog.any { it.brand.id == "samsung" })
        assertTrue(samsungTypoCatalog.none { it.brand.id == "apple" })

        // 2. Compact subsequence query in Room ("ip15p" -> iPhone 15 Pro)
        val subsequenceCatalog = withTimeout(3_000L) {
            repo.searchCatalogInRoom("ip15p").first { it.isNotEmpty() }
        }
        assertTrue(
            subsequenceCatalog.flatMap { it.modelsWithServices }.any { it.model.id == "m_ip15p" }
        )

        // 3. UI Search bar connected to Room fuzzy search stream
        composeRule.setContent {
            val activeSearchQuery by viewModel.catalogSearchQueryFlow.collectAsStateWithLifecycle()
            val fullCatalog by viewModel.categorizedServicesCatalogFlow.collectAsStateWithLifecycle()
            val searchedCatalog by viewModel.searchedCategorizedCatalogFlow.collectAsStateWithLifecycle()
            val brands by viewModel.brandsFlow.collectAsStateWithLifecycle()
            val models by viewModel.allModelsFlow.collectAsStateWithLifecycle()
            val deviceServices by viewModel.deviceServicesFlow.collectAsStateWithLifecycle()

            RepairDekhoTheme {
                MobileRepairServicesScreen(
                    categorizedCatalog = if (activeSearchQuery.isNotBlank()) searchedCatalog else fullCatalog,
                    fallbackBrands = brands,
                    fallbackModels = models,
                    fallbackDeviceServices = deviceServices,
                    searchQuery = activeSearchQuery,
                    onSearchQueryChange = { viewModel.updateCatalogSearchQuery(it) },
                    onBookService = { _, _ -> },
                    onBackClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("services_catalog_search_input").performTextInput("iphne 15 pro")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_model_section_m_ip15p"))
        composeRule.onNodeWithTag("services_model_section_m_ip15p").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("services_brand_section_samsung").fetchSemanticsNodes().isEmpty())
        Unit
    }

    @Test
    fun bookMobileRepairScreenCapturesDetailsPersistsInRoomAndTracksStatusTransitions() = runBlocking {
        val repo = newRepo()
        val viewModel = RepairViewModel(repo)

        withTimeout(5_000L) {
            while (viewModel.allModelsFlow.value.isEmpty()) {
                delay(25L)
            }
        }

        // Part A: Book a mobile repair service via Jetpack Compose form
        composeRule.setContent {
            val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
            val brands by viewModel.brandsFlow.collectAsStateWithLifecycle()
            val models by viewModel.allModelsFlow.collectAsStateWithLifecycle()
            val orders by viewModel.mobileRepairOrdersFlow.collectAsStateWithLifecycle()

            RepairDekhoTheme {
                if (currentTab == AppTab.ORDER_TRACKING) {
                    RepairOrderStatusScreen(
                        orders = orders,
                        onUpdateOrderStatus = { orderId, nextStatus, note ->
                            viewModel.updateRepairOrderSimpleStatus(orderId, nextStatus, note)
                        },
                        onBookNewRepairClick = { viewModel.openBookRepairForm() },
                        onBackClick = {}
                    )
                } else {
                    BookMobileRepairScreen(
                        brands = brands,
                        models = models,
                        savedCustomerName = "Rohan Sharma",
                        savedCustomerPhone = "9876543210",
                        savedCustomerAddress = "Sector 18 Noida, 201301",
                        onBackClick = {},
                        onConfirmBooking = { brand, model, issueDesc, appointmentTime, name, phone, address, serviceTitle, price ->
                            viewModel.submitMobileRepairOrder(
                                deviceBrand = brand,
                                deviceModel = model,
                                issueDescription = issueDesc,
                                preferredAppointmentTime = appointmentTime,
                                customerName = name,
                                customerPhone = phone,
                                customerAddress = address,
                                selectedServiceTitle = serviceTitle,
                                estimatedPrice = price
                            )
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Validate missing issue description shows error
        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_submit_btn"))
        composeRule.onNodeWithTag("book_repair_submit_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_error_banner"))
        composeRule.onNodeWithTag("book_repair_error_banner").assertIsDisplayed()

        // Enter Brand, Model, Issue Description, and Preferred Appointment Time
        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_brand_input"))
        composeRule.onNodeWithTag("book_repair_brand_input").performTextClearance()
        composeRule.onNodeWithTag("book_repair_brand_input").performTextInput("OnePlus")

        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_model_input"))
        composeRule.onNodeWithTag("book_repair_model_input").performTextClearance()
        composeRule.onNodeWithTag("book_repair_model_input").performTextInput("OnePlus 12")

        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_issue_input"))
        composeRule.onNodeWithTag("book_repair_issue_input")
            .performTextInput("Battery draining fast and heating during charging")

        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_slot_chip_1"))
        composeRule.onNodeWithTag("book_repair_slot_chip_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("book_repair_form_list")
            .performScrollToNode(hasTestTag("book_repair_submit_btn"))
        composeRule.onNodeWithTag("book_repair_submit_btn").performClick()
        composeRule.waitForIdle()

        // Should transition to Order Status Tracking screen
        assertEquals(AppTab.ORDER_TRACKING, viewModel.currentTab.value)
        composeRule.onNodeWithTag("order_status_tracking_screen").assertIsDisplayed()

        // Wait for Room persistence
        val ordersWithHistory = withTimeout(5_000L) {
            db.mobileRepairOrderDao().observeOrdersWithStatusHistory().first { it.isNotEmpty() }
        }
        val createdBundle = ordersWithHistory.first()
        val orderId = createdBundle.order.orderId
        assertEquals("OnePlus", createdBundle.order.deviceBrand)
        assertEquals("OnePlus 12", createdBundle.order.deviceModel)
        assertEquals("Battery draining fast and heating during charging", createdBundle.order.issueDescription)
        assertEquals("Requested", createdBundle.order.status)
        assertEquals(1, createdBundle.statusHistory.size)
        assertEquals("Requested", createdBundle.statusHistory.first().newStatus)

        // Part B: Verify Customer tracker is read-only (stage advance button hidden, live read-only pill shown),
        // then advance statuses via staff/repo (Requested -> In Progress -> Repaired -> Delivered)
        composeRule.onNodeWithTag("order_status_list")
            .performScrollToNode(hasTestTag("order_status_readonly_info_$orderId"))
        composeRule.onNodeWithTag("order_status_readonly_info_$orderId").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("order_status_advance_btn_$orderId").fetchSemanticsNodes().isEmpty()
        )

        repo.updateRepairOrderSimpleStatus(orderId, SimpleRepairOrderStatus.IN_PROGRESS, "Technician started repair")
        composeRule.waitForIdle()
        repo.updateRepairOrderSimpleStatus(orderId, SimpleRepairOrderStatus.REPAIRED, "Device tested and repaired")
        composeRule.waitForIdle()
        repo.updateRepairOrderSimpleStatus(orderId, SimpleRepairOrderStatus.DELIVERED, "Handed over to customer")
        composeRule.waitForIdle()

        // Verify all 4 Room state-change history entries are persisted in Room
        val finalBundle = withTimeout(5_000L) {
            db.mobileRepairOrderDao().observeOrderWithHistory(orderId).first {
                it != null && it.order.status == SimpleRepairOrderStatus.DELIVERED.label && it.statusHistory.size == 4
            }!!
        }
        assertEquals(
            listOf("Requested", "In Progress", "Repaired", "Delivered"),
            finalBundle.statusHistory.sortedBy { it.id }.map { it.newStatus }
        )
        composeRule.onNodeWithTag("order_status_list")
            .performScrollToNode(hasTestTag("order_status_badge_$orderId"))
        composeRule.onNodeWithTag("order_status_badge_$orderId").assertIsDisplayed()
        composeRule.onNode(
            hasAnyAncestor(hasTestTag("order_status_badge_$orderId")) and hasText("Delivered"),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("order_status_list")
            .performScrollToNode(hasTestTag("order_status_history_$orderId"))
        composeRule.onNodeWithTag("order_status_history_$orderId")
            .assertExists()
            .assertIsDisplayed()
        Unit
    }
}
