package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.RepairService
import com.example.data.repository.RepairRepository
import com.example.ui.AppTab
import com.example.ui.RepairViewModel
import com.example.ui.screens.SubmitRepairRequestScreen
import com.example.ui.theme.RepairDekhoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubmitRepairRequestRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private suspend fun withTestViewModel(
        block: suspend (db: RepairDatabase, repository: RepairRepository, viewModel: RepairViewModel) -> Unit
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
        val viewModel = RepairViewModel(repository = repository)
        try {
            withTimeout(10_000L) {
                while (repository.allModelsFlow.value.isEmpty() || repository.repairServicesCatalog.value.isEmpty()) {
                    delay(20)
                }
            }
            block(db, repository, viewModel)
        } finally {
            repository.close()
            repoJob.cancelAndJoin()
            db.close()
        }
    }

    @Test
    fun repairViewModel_openSubmitRequestScreenSwitchesTab() = runBlocking {
        withTestViewModel { _, _, viewModel ->
            assertEquals(AppTab.HOME, viewModel.currentTab.value)
            viewModel.openSubmitRequestScreen()
            assertEquals(AppTab.SUBMIT_REQUEST, viewModel.currentTab.value)
        }
    }

    @Test
    fun submitRepairRequestScreen_selectsRoomModelAndServiceAndPersistsBooking() = runBlocking {
        withTestViewModel { db, repository, viewModel ->
            val customModel = DeviceModel(
                id = "m_pixel_9_pro",
                brandId = "google",
                name = "Pixel 9 Pro",
                modelNumber = "GEC77",
                deviceType = "PHONE",
                startingPrice = 4299,
                isActive = true
            )
            val customService = RepairService(
                id = "srv_back_panel_custom",
                title = "Titanium Frame & Back Glass",
                description = "Cracked back glass replacement with waterproof seal",
                cost = 1899,
                turnaroundMinutes = 40,
                warrantyMonths = 6,
                category = "back_panel",
                tagText = "OEM Seal",
                iconKey = "back_panel",
                isActive = true
            )
            db.deviceModelDao().insertModel(customModel)
            db.repairServiceDao().insertRepairService(customService)

            withTimeout(10_000L) {
                while (
                    repository.allModelsFlow.value.none { it.id == "m_pixel_9_pro" } ||
                    repository.repairServicesCatalog.value.none { it.id == "srv_back_panel_custom" }
                ) {
                    delay(20)
                }
            }

            composeRule.setContent {
                val models by viewModel.allModelsFlow.collectAsState()
                val services by viewModel.repairServicesCatalogFlow.collectAsState()
                val fallbackIssues by viewModel.repairIssuesFlow.collectAsState()
                val deviceServices by viewModel.deviceServicesFlow.collectAsState()
                val coupons by viewModel.discountCodesFlow.collectAsState()
                val areas by viewModel.repository.serviceableAreas.collectAsState()

                RepairDekhoTheme {
                    SubmitRepairRequestScreen(
                        brands = viewModel.repository.brands,
                        allModels = models,
                        roomServices = services,
                        fallbackIssues = fallbackIssues,
                        deviceServices = deviceServices,
                        discountCodes = coupons,
                        serviceableAreas = areas,
                        onBackClick = { viewModel.setTab(AppTab.HOME) },
                        onSubmitRequest = { brandName, modelName, selectedIssues, isInspection, name, phone, address, date, slot, customerNote, landmark, issuesDetails, customPrice, appliedCouponCode, discountAmount, paymentMethod, paymentReference ->
                            viewModel.confirmWizardBooking(
                                brandName = brandName,
                                modelName = modelName,
                                selectedIssues = selectedIssues,
                                isInspection = isInspection,
                                name = name,
                                phone = phone,
                                address = address,
                                date = date,
                                slot = slot,
                                customerNote = customerNote,
                                alternatePhone = "",
                                landmark = landmark,
                                issuesDetails = issuesDetails,
                                customPrice = customPrice,
                                appliedCouponCode = appliedCouponCode,
                                discountAmount = discountAmount,
                                paymentMethod = paymentMethod,
                                paymentReference = paymentReference
                            )
                        }
                    )
                }
            }
            composeRule.waitForIdle()

            // 1. Search and select the Room-backed device model
            composeRule.onNodeWithTag("request_model_search_input").performTextInput("Pixel 9 Pro")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_model_card_m_pixel_9_pro"))
            composeRule.onNodeWithTag("request_model_card_m_pixel_9_pro").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_selected_model_banner"))
            composeRule.onNodeWithText("Selected Device: Google Pixel 9 Pro", useUnmergedTree = true).assertIsDisplayed()

            // 2. Scroll to and select the Room-backed repair service + enter custom details
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_service_card_srv_back_panel_custom"))
            composeRule.onNodeWithTag("request_service_card_srv_back_panel_custom").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Est. ₹1899").assertIsDisplayed()

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_custom_service_input"))
            composeRule.onNodeWithTag("request_custom_service_input")
                .performTextInput("Back glass hairline crack near camera bar")

            // 3. Enter customer doorstep details (Noida 201301 is active serviceable hub)
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_name_input"))
            composeRule.onNodeWithTag("request_name_input").performTextClearance()
            composeRule.onNodeWithTag("request_name_input").performTextInput("Nishant Chaudhary")

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_phone_input"))
            composeRule.onNodeWithTag("request_phone_input").performTextClearance()
            composeRule.onNodeWithTag("request_phone_input").performTextInput("9811223344")

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_address_input"))
            composeRule.onNodeWithTag("request_address_input").performTextClearance()
            composeRule.onNodeWithTag("request_address_input").performTextInput("Sector 18 Market, Noida")

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_pincode_input"))
            composeRule.onNodeWithTag("request_pincode_input").performTextClearance()
            composeRule.onNodeWithTag("request_pincode_input").performTextInput("201301")

            // 4. Submit repair request
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("submit_repair_request_button"))
            composeRule.onNodeWithTag("submit_repair_request_button").performClick()
            composeRule.waitForIdle()

            assertEquals(AppTab.MY_REPAIRS, viewModel.currentTab.value)

            var persisted = emptyList<com.example.data.local.entity.BookingEntity>()
            withTimeout(10_000L) {
                while (persisted.none { it.deviceModelName == "Pixel 9 Pro" }) {
                    persisted = db.bookingDao().getAllBookings().first()
                    delay(20)
                }
            }
            val booking = persisted.first { it.deviceModelName == "Pixel 9 Pro" }
            assertEquals("Google", booking.brandName)
            assertTrue(booking.issuesSummary.contains("Titanium Frame & Back Glass"))
            assertTrue(booking.issuesDetails.contains("Back glass hairline crack near camera bar"))
            assertEquals(1899, booking.totalAmount)
        }
    }

    @Test
    fun submitRepairRequestScreen_validatesMissingServiceAndSupportsCustomSpecOnly() = runBlocking {
        withTestViewModel { db, _, viewModel ->
            composeRule.setContent {
                val models by viewModel.allModelsFlow.collectAsState()
                val services by viewModel.repairServicesCatalogFlow.collectAsState()
                val fallbackIssues by viewModel.repairIssuesFlow.collectAsState()
                val areas by viewModel.repository.serviceableAreas.collectAsState()

                RepairDekhoTheme {
                    SubmitRepairRequestScreen(
                        brands = viewModel.repository.brands,
                        allModels = models,
                        roomServices = services,
                        fallbackIssues = fallbackIssues,
                        serviceableAreas = areas,
                        savedCustomerName = "Aman Verma",
                        savedCustomerPhone = "9876543210",
                        savedAddress = "Block C, Sector 62, Noida",
                        savedPincode = "201301",
                        onBackClick = {},
                        onSubmitRequest = { brandName, modelName, selectedIssues, isInspection, name, phone, address, date, slot, customerNote, landmark, issuesDetails, customPrice, appliedCouponCode, discountAmount, paymentMethod, paymentReference ->
                            viewModel.confirmWizardBooking(
                                brandName = brandName,
                                modelName = modelName,
                                selectedIssues = selectedIssues,
                                isInspection = isInspection,
                                name = name,
                                phone = phone,
                                address = address,
                                date = date,
                                slot = slot,
                                customerNote = customerNote,
                                alternatePhone = "",
                                landmark = landmark,
                                issuesDetails = issuesDetails,
                                customPrice = customPrice,
                                appliedCouponCode = appliedCouponCode,
                                discountAmount = discountAmount,
                                paymentMethod = paymentMethod,
                                paymentReference = paymentReference
                            )
                        }
                    )
                }
            }
            composeRule.waitForIdle()

            // Attempt submit without selecting a service or entering custom specification
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("submit_repair_request_button"))
            composeRule.onNodeWithTag("submit_repair_request_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_validation_error"))
            composeRule.onNodeWithTag("request_validation_error").assertIsDisplayed()

            // Specify a custom service description directly and submit
            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("request_custom_service_input"))
            composeRule.onNodeWithTag("request_custom_service_input")
                .performTextInput("Side volume flex cable replacement")

            composeRule.onNodeWithTag("submit_repair_request_list")
                .performScrollToNode(hasTestTag("submit_repair_request_button"))
            composeRule.onNodeWithTag("submit_repair_request_button").performClick()
            composeRule.waitForIdle()

            var persisted = emptyList<com.example.data.local.entity.BookingEntity>()
            withTimeout(10_000L) {
                while (persisted.none { it.issuesSummary.contains("Side volume flex cable replacement") }) {
                    persisted = db.bookingDao().getAllBookings().first()
                    delay(20)
                }
            }
            val booking = persisted.first { it.issuesSummary.contains("Side volume flex cable replacement") }
            assertEquals("Aman Verma", booking.customerName)
        }
    }
}
