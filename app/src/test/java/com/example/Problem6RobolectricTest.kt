package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.RepairDatabase
import com.example.data.repository.RepairRepository
import com.example.ui.RepairViewModel
import com.example.util.BookingScheduleHelper
import com.example.util.InputValidator
import com.example.util.SupportContacts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Problem6RobolectricTest {

    private lateinit var db: RepairDatabase
    private lateinit var repoJob: Job
    private lateinit var repoScope: CoroutineScope
    private val openedRepos = mutableListOf<RepairRepository>()

    private fun newRepository(): RepairRepository {
        return RepairRepository(database = db, coroutineScope = repoScope).also {
            openedRepos.add(it)
        }
    }

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RepairDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repoJob = SupervisorJob()
        repoScope = CoroutineScope(repoJob + Dispatchers.IO)
    }

    @After
    fun closeDb() = runBlocking {
        openedRepos.forEach { it.close() }
        openedRepos.clear()
        repoJob.cancelAndJoin()
        db.close()
    }

    @Test
    fun verifyDynamicBookingScheduleDefaultsAndSlotAlignment() = runBlocking {
        val repository = newRepository()
        val viewModel = RepairViewModel(repository = repository)

        val generatedDates = BookingScheduleHelper.generateBookingDates()
        assertEquals(4, generatedDates.size)
        assertTrue(generatedDates[0].startsWith("Today ("))
        assertTrue(generatedDates[1].startsWith("Tomorrow ("))
        assertTrue(generatedDates.none { it.contains("Oct 23") })

        assertTrue(!viewModel.wizardDate.value.contains("Oct 23"))
        assertEquals(generatedDates[1], viewModel.wizardDate.value)
        assertTrue(BookingScheduleHelper.slotOptions.contains(viewModel.wizardSlot.value))
        assertEquals("2 PM - 4 PM", viewModel.wizardSlot.value)

        // Legacy date/slot values resolve cleanly to valid active options
        assertEquals(
            generatedDates[1],
            BookingScheduleHelper.resolveDateSelection("Tomorrow (Oct 23)", generatedDates)
        )
        assertEquals(
            "2 PM - 4 PM",
            BookingScheduleHelper.resolveSlotSelection("2:00 PM - 4:00 PM")
        )
    }

    @Test
    fun verifyStrictPhonePincodeNameValidationAndProfileHardening() = runBlocking {
        assertEquals(false, InputValidator.isValidIndianMobile("          "))
        assertEquals(false, InputValidator.isValidIndianMobile("1234567890"))
        assertEquals(false, InputValidator.isValidIndianMobile("98765"))
        assertEquals(false, InputValidator.isValidIndianMobile("987654321a"))

        assertEquals(true, InputValidator.isValidIndianMobile("9876543210"))
        assertEquals(true, InputValidator.isValidIndianMobile("+91 98765 43210"))
        assertEquals(true, InputValidator.isValidIndianMobile("09876543210"))
        assertEquals("+91 98765 43210", InputValidator.formatIndianMobile("09876543210"))

        assertEquals(false, InputValidator.isValidPincode("20130"))
        assertEquals(false, InputValidator.isValidPincode("20130a"))
        assertEquals(true, InputValidator.isValidPincode("201301"))

        assertEquals(false, InputValidator.isValidCustomerName("A"))
        assertEquals(false, InputValidator.isValidCustomerName("12345"))
        assertEquals(true, InputValidator.isValidCustomerName("Rohan Sharma"))

        assertEquals(false, InputValidator.isValidAddress("123"))
        assertEquals(true, InputValidator.isValidAddress("Sector 62, Noida"))

        val repository = newRepository()
        val originalName = repository.savedCustomerName.value
        val originalPhone = repository.savedCustomerPhone.value

        // Blank/invalid updates must be rejected
        assertEquals(false, repository.updateCustomerProfile(" ", "1234567890", "Flat 101"))
        assertEquals(originalName, repository.savedCustomerName.value)
        assertEquals(originalPhone, repository.savedCustomerPhone.value)

        // Valid update normalizes and persists phone cleanly
        assertEquals(true, repository.updateCustomerProfile("Rohan Sharma", "9811122233", "Sector 62, Noida"))
        assertEquals("Rohan Sharma", repository.savedCustomerName.value)
        assertEquals("+91 98111 22233", repository.savedCustomerPhone.value)
        assertEquals("Sector 62, Noida", repository.savedAddress.value)
    }

    @Test
    fun verifyAccessoriesCartPersistsAcrossRepositoryRecreationAndClearsOnCheckout() = runBlocking {
        val repo1 = newRepository()
        for (i in 0..20) {
            if (db.userPreferenceDao().getUserPreferences() != null) break
            kotlinx.coroutines.delay(50)
        }

        val firstAccId = repo1.accessories[0].id
        val secondAccId = repo1.accessories[1].id

        repo1.toggleCart(firstAccId)
        repo1.toggleCart(secondAccId)
        assertTrue(repo1.cartItemIds.value.containsAll(listOf(firstAccId, secondAccId)))

        for (i in 0..20) {
            val saved = db.userPreferenceDao().getUserPreferences()?.savedCartItemIds ?: ""
            if (saved.contains(firstAccId) && saved.contains(secondAccId)) break
            kotlinx.coroutines.delay(50)
        }

        // Recreate repository on the same Room DB to simulate app restart
        val repo2 = newRepository()
        for (i in 0..20) {
            if (repo2.cartItemIds.value.containsAll(listOf(firstAccId, secondAccId))) break
            kotlinx.coroutines.delay(50)
        }
        assertEquals(setOf(firstAccId, secondAccId), repo2.cartItemIds.value)

        // Checkout clears cart both in memory and in Room
        repo2.clearCart()
        assertTrue(repo2.cartItemIds.value.isEmpty())
        for (i in 0..20) {
            val saved = db.userPreferenceDao().getUserPreferences()?.savedCartItemIds ?: ""
            if (saved.isBlank()) break
            kotlinx.coroutines.delay(50)
        }
        assertEquals("", db.userPreferenceDao().getUserPreferences()?.savedCartItemIds)
    }

    @Test
    fun verifySupportContactsUnifiedHelplineAndSafeIntentWrappers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("+919999988888", SupportContacts.HELPLINE_NUMBER_RAW)
        assertEquals("919999988888", SupportContacts.WHATSAPP_NUMBER_DIGITS)
        assertTrue(!SupportContacts.WHATSAPP_NUMBER_DIGITS.contains("9876543210"))

        // Safe execution without uncaught ActivityNotFoundException
        SupportContacts.openDialer(context)
        SupportContacts.openWhatsAppSupport(context)
    }
}
