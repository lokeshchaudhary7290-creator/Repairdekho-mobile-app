package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAccessChecker
import com.example.auth.AdminAccessState
import com.example.auth.CustomerAccessChecker
import com.example.auth.CustomerAccessState
import com.example.data.remote.FirestoreTechnician
import com.example.data.remote.FirestoreTechnicianInvite
import com.example.ui.dialogs.QuickActionNavigationSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.RepairDekhoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Problem8RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manifestDisablesAutoBackupAndRegistersOnlyCustomerLauncherActivity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackupEnabled =
            (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse(
            "android:allowBackup must be false in AndroidManifest.xml",
            allowBackupEnabled
        )

        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }
        val launcherActivities = pm.queryIntentActivities(launcherIntent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
        assertEquals(
            "Customer APK must declare ONLY MainActivity as LAUNCHER",
            listOf("com.example.MainActivity"),
            launcherActivities
        )
    }

    @Test
    fun profileScreenDoesNotExposeAdminControlPanelEntryPoint() {
        composeRule.setContent {
            RepairDekhoTheme {
                ProfileScreen(
                    customerName = "Test Customer",
                    customerPhone = "+91 98765 43210",
                    customerAddress = "Sector 62, Noida",
                    userEmail = "customer@example.com",
                    selectedCity = "Delhi NCR",
                    onCityClick = {},
                    onViewMyRepairsClick = {}
                )
            }
        }

        composeRule.onNodeWithText("My Profile & Support").assertIsDisplayed()
        composeRule.onNodeWithText("Admin Control Panel (Management)").assertDoesNotExist()
        composeRule.onNodeWithText("Edit Profile & Address").assertIsDisplayed()
    }

    @Test
    fun quickActionNavigationSheetDoesNotExposeAdminControlPanelCard() {
        composeRule.setContent {
            RepairDekhoTheme {
                QuickActionNavigationSheet(
                    selectedCity = "Delhi NCR",
                    onDismiss = {},
                    onBookRepair = {},
                    onViewMyRepairs = {},
                    onViewAccessories = {},
                    onOpenOffers = {},
                    onSelectCity = {},
                    onOpenProfile = {}
                )
            }
        }

        composeRule.onNodeWithTag("quick_menu_admin_button").assertDoesNotExist()
        composeRule.onNodeWithText("Admin Control Panel").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_menu_book_repair").assertIsDisplayed()
    }

    @Test
    fun customerAccessDeniedScreenRendersAndInvokesSignOutCallbacks() {
        var signOutClicked = false
        var guestClicked = false

        composeRule.setContent {
            RepairDekhoTheme {
                CustomerAccessDeniedScreen(
                    accountEmail = "tech@gmail.com",
                    conflictingRole = "Field Technician",
                    reason = "Technician Gmail accounts can only be used in RepairDekho Tech.",
                    onSignOutAndSwitch = { signOutClicked = true },
                    onBrowseAsGuest = { guestClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("customer_access_denied_card").assertIsDisplayed()
        composeRule.onNodeWithText("Restricted to Field Technician App").assertIsDisplayed()
        composeRule.onNodeWithTag("customer_denied_sign_out_button").performClick()
        assertTrue(signOutClicked)
        composeRule.onNodeWithTag("customer_denied_guest_button").performClick()
        assertTrue(guestClicked)
    }

    @Test
    fun adminAccessChecker_nullUserReturnsUnauthenticated() = runBlocking {
        val result = AdminAccessChecker.verifyAdminAccess(
            user = null,
            firestore = null
        )
        assertEquals(AdminAccessState.Unauthenticated, result)
    }

    @Test
    fun customerAccessCheckerRejectsAdminAndTechnicianGmails() = runBlocking {
        val adminRejected = CustomerAccessChecker.verifyCustomerAccessByIdentity(
            uid = "uid_admin",
            email = AdminAccessChecker.PRIMARY_ADMIN_EMAIL,
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { null }
        )
        assertTrue(adminRejected is CustomerAccessState.Denied)

        val techRejected = CustomerAccessChecker.verifyCustomerAccessByIdentity(
            uid = "uid_tech",
            email = "ramesh.tech@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { FirestoreTechnician(uid = "uid_tech", isActive = true) },
            fetchRemoteInviteByEmail = { null }
        )
        assertTrue(techRejected is CustomerAccessState.Denied)

        val inviteRejected = CustomerAccessChecker.verifyCustomerAccessByIdentity(
            uid = "uid_tech2",
            email = "invited.tech@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { FirestoreTechnicianInvite(inviteId = "inv_1", emailLower = "invited.tech@gmail.com", isActive = true) }
        )
        assertTrue(inviteRejected is CustomerAccessState.Denied)

        val customerAllowed = CustomerAccessChecker.verifyCustomerAccessByIdentity(
            uid = "uid_cust",
            email = "customer@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { null }
        )
        assertTrue(customerAllowed is CustomerAccessState.Authorized)
    }

    @Test
    fun switchingAccountOrEnteringGuestModeClearsPreviousUserPiiFromRoomCache() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("repairdekho_session_meta", Context.MODE_PRIVATE)
            .edit().clear().commit()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.local.RepairDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            // Seed User A session via RepairRepository(currentUserId = "uid_user_a")
            val userARepo = com.example.data.repository.RepairRepository(
                database = db,
                firestore = null,
                currentUserId = "uid_user_a",
                currentUserEmail = "usera@gmail.com",
                context = context
            )
            val created = userARepo.createBooking(
                customerName = "Alice Private",
                phone = "+91 98765 00001",
                address = "Private Flat 99, Noida",
                scheduledDate = "Tomorrow",
                timeSlot = "2 PM - 4 PM",
                isInspectionOnly = false
            )
            kotlinx.coroutines.delay(250L)
            assertTrue(db.bookingDao().getBookingCount() >= 1)
            assertEquals("Alice Private", db.userPreferenceDao().getUserPreferences()?.savedName)
            userARepo.close()

            // Switch to Guest Mode ("") -> User A bookings and preferences must be purged cleanly
            val guestRepo = com.example.data.repository.RepairRepository(
                database = db,
                firestore = null,
                currentUserId = "",
                currentUserEmail = "",
                context = context
            )
            kotlinx.coroutines.delay(250L)
            assertEquals(0, db.bookingDao().getBookingCount())
            assertEquals("", guestRepo.savedCustomerName.value)
            assertEquals("", guestRepo.savedCustomerPhone.value)
            assertEquals("", guestRepo.savedAddress.value)
            assertTrue(guestRepo.bookings.value.none { it.bookingId == created.bookingId })
            // Catalog remains intact for Guest browsing
            assertTrue(guestRepo.allModels.isNotEmpty())
            guestRepo.close()
        } finally {
            db.close()
        }
    }
}
