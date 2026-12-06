package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.model.DeviceModelItem
import com.example.data.repository.RepairRepository
import com.example.ui.RepairViewModel
import com.example.ui.screens.MobileRepairServicesScreen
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
class MobileServicesCatalogRobolectricTest {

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
    fun migration14To15CreatesDeviceBrandsTableAndModelIndexPreservingExistingData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_14_15_test.db"
        context.deleteDatabase(dbName)

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `device_models` (
                            `id` TEXT NOT NULL,
                            `brandId` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `modelNumber` TEXT NOT NULL,
                            `deviceType` TEXT NOT NULL,
                            `startingPrice` INTEGER NOT NULL,
                            `isActive` INTEGER NOT NULL,
                            `lastUpdated` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `device_models` VALUES (
                            'm_test_1', 'apple', 'iPhone 15 Pro', 'S/N: A3102', 'PHONE', 3299, 1, 1750000000000
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val rawDb = helper.writableDatabase
        RepairDatabase.MIGRATION_14_15.migrate(rawDb)

        rawDb.query("SELECT name, startingPrice FROM device_models WHERE id='m_test_1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("iPhone 15 Pro", cursor.getString(0))
            assertEquals(3299, cursor.getInt(1))
        }

        rawDb.execSQL(
            """
            INSERT INTO `device_brands` (`id`, `name`, `shortCode`, `brandColorHex`, `textColorHex`, `sortOrder`, `isActive`, `lastUpdated`)
            VALUES ('apple', 'Apple', 'APL', 4278190080, 4294967295, 0, 1, 1750000000000)
            """.trimIndent()
        )
        rawDb.query("SELECT id, name FROM device_brands WHERE id='apple'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Apple", cursor.getString(1))
        }

        rawDb.close()
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun brandDaoRelationalAndJoinedQueriesReturnServicesCategorizedByBrandAndModel(): Unit = runBlocking {
        db.brandDao().insertBrands(
            listOf(
                BrandEntity("apple", "Apple", "APL", 0xFF000000, sortOrder = 0),
                BrandEntity("samsung", "Samsung", "SAM", 0xFF1428A0, sortOrder = 1)
            )
        )
        db.deviceModelDao().insertModels(
            listOf(
                DeviceModel("m_ip15p", "apple", "iPhone 15 Pro", "A3102", "PHONE", 3299),
                DeviceModel("m_s24u", "samsung", "Galaxy S24 Ultra", "SM-S928B", "PHONE", 3999)
            )
        )
        db.deviceServiceDao().insertDeviceServices(
            listOf(
                DeviceServiceEntity(
                    id = "ds_ip15p_screen",
                    deviceModelId = "m_ip15p",
                    serviceId = "issue_screen",
                    serviceTitle = "OLED Screen Replacement",
                    serviceSubtitle = "Genuine panel",
                    cost = 3299,
                    iconKey = "screen"
                ),
                DeviceServiceEntity(
                    id = "ds_ip15p_battery",
                    deviceModelId = "m_ip15p",
                    serviceId = "issue_battery",
                    serviceTitle = "Battery Replacement",
                    serviceSubtitle = "100% health cell",
                    cost = 1979,
                    iconKey = "battery"
                ),
                DeviceServiceEntity(
                    id = "ds_s24u_screen",
                    deviceModelId = "m_s24u",
                    serviceId = "issue_screen",
                    serviceTitle = "Dynamic AMOLED Display Fix",
                    serviceSubtitle = "120Hz assembly",
                    cost = 3999,
                    iconKey = "screen"
                )
            )
        )

        val hierarchy = withTimeout(3_000L) {
            db.brandDao().observeBrandsWithModelsAndServices().first { it.size == 2 }
        }
        val appleCatalog = hierarchy.first { it.brand.id == "apple" }
        assertEquals(1, appleCatalog.modelsWithServices.size)
        assertEquals("iPhone 15 Pro", appleCatalog.modelsWithServices.first().model.name)
        assertEquals(2, appleCatalog.modelsWithServices.first().services.size)

        val samsungModels = withTimeout(3_000L) {
            db.brandDao().observeModelsWithServicesByBrand("samsung").first { it.isNotEmpty() }
        }
        assertEquals("Galaxy S24 Ultra", samsungModels.first().model.name)
        assertEquals("Dynamic AMOLED Display Fix", samsungModels.first().services.first().serviceTitle)

        val joinedRows = withTimeout(3_000L) {
            db.brandDao().observeJoinedMobileRepairServices().first { it.size == 3 }
        }
        assertEquals(3, joinedRows.size)
        assertTrue(joinedRows.any { it.brandName == "Apple" && it.deviceModelName == "iPhone 15 Pro" && it.cost == 1979 })
        assertTrue(joinedRows.any { it.brandName == "Samsung" && it.deviceModelName == "Galaxy S24 Ultra" && it.cost == 3999 })
    }

    @Test
    fun mobileRepairServicesScreenListsCategorizedServicesFiltersByBrandModelAndBooksService(): Unit = runBlocking {
        val repo = newRepo()
        val viewModel = RepairViewModel(repo)

        val deadline = System.currentTimeMillis() + 5_000L
        while (
            viewModel.categorizedServicesCatalogFlow.value.none { brand ->
                brand.modelsWithServices.any { mw ->
                    mw.model.id == "m_ip15p" && mw.services.isNotEmpty()
                }
            } && System.currentTimeMillis() < deadline
        ) {
            kotlinx.coroutines.delay(25L)
        }
        assertTrue(
            "Room relational catalog should populate from seed data",
            viewModel.categorizedServicesCatalogFlow.value.any { brand ->
                brand.modelsWithServices.any { mw ->
                    mw.model.id == "m_ip15p" && mw.services.isNotEmpty()
                }
            }
        )

        var bookedModel: DeviceModelItem? = null
        var bookedServiceId: String? = null

        composeRule.setContent {
            RepairDekhoTheme {
                MobileRepairServicesScreen(
                    categorizedCatalog = viewModel.categorizedServicesCatalogFlow.value,
                    fallbackBrands = viewModel.brandsFlow.value,
                    fallbackModels = viewModel.allModelsFlow.value,
                    fallbackDeviceServices = viewModel.deviceServicesFlow.value,
                    onBookService = { model, serviceId ->
                        bookedModel = model
                        bookedServiceId = serviceId
                    },
                    onBackClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mobile_repair_services_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("services_catalog_summary_bar").assertIsDisplayed()

        // Filter by Apple brand -> iPhone 15 Pro model -> Battery category
        composeRule.onNodeWithTag("services_brand_filter_row")
            .performScrollToNode(hasTestTag("services_brand_chip_apple"))
        composeRule.onNodeWithTag("services_brand_chip_apple").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("services_model_filter_row")
            .performScrollToNode(hasTestTag("services_model_chip_m_ip15p"))
        composeRule.onNodeWithTag("services_model_chip_m_ip15p").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("services_category_filter_row")
            .performScrollToNode(hasTestTag("services_category_chip_battery"))
        composeRule.onNodeWithTag("services_category_chip_battery").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_model_section_m_ip15p"))
        composeRule.onNodeWithTag("services_model_section_m_ip15p").assertIsDisplayed()

        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_book_btn_ds_m_ip15p_issue_battery"))
        composeRule.onNodeWithTag("services_book_btn_ds_m_ip15p_issue_battery").performClick()
        composeRule.waitForIdle()

        assertNotNull(bookedModel)
        assertEquals("m_ip15p", bookedModel?.id)
        assertEquals("issue_battery", bookedServiceId)

        // Search nonexistent term -> empty state -> reset filters recovers list
        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_catalog_search_input"))
        composeRule.onNodeWithTag("services_catalog_search_input").performTextInput("ZzzNoSuchPhone")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_catalog_empty"))
        composeRule.onNodeWithTag("services_catalog_empty").assertIsDisplayed()

        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_reset_filters_btn"))
        composeRule.onNodeWithTag("services_reset_filters_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("services_catalog_list")
            .performScrollToNode(hasTestTag("services_brand_section_apple"))
        composeRule.onNodeWithTag("services_brand_section_apple").assertIsDisplayed()
        Unit
    }
}
