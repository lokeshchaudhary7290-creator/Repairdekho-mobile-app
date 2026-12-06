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
class AdminIsolationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manifestRegistersOnlyAdminLauncherAndDisablesBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackupEnabled =
            (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false", allowBackupEnabled)

        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }
        val launcherActivities = pm.queryIntentActivities(launcherIntent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
        assertEquals(
            "Admin APK must declare ONLY AdminActivity as LAUNCHER",
            listOf("com.example.AdminActivity"),
            launcherActivities
        )
        val label = context.packageManager.getApplicationLabel(context.applicationInfo).toString()
        assertEquals("RepairDekho Admin", label)
        assertTrue(label.length <= 30)
    }

    @Test
    fun adminAccessDeniedScreenRendersAndInvokesNavigationCallbacks() {
        var signOutClicked = false
        var customerAppClicked = false

        composeRule.setContent {
            RepairDekhoTheme {
                AdminAccessDeniedScreen(
                    accountEmail = "customer@example.com",
                    reason = "This Google account does not have administrator permissions.",
                    onSignOutAndSwitch = { signOutClicked = true },
                    onOpenCustomerApp = { customerAppClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("admin_access_denied_card").assertIsDisplayed()
        composeRule.onNodeWithText("Admin Access Restricted").assertIsDisplayed()
        composeRule.onNodeWithText("customer@example.com").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_denied_sign_out_button").performClick()
        assertTrue(signOutClicked)

        composeRule.onNodeWithTag("admin_denied_customer_app_button").performClick()
        assertTrue(customerAppClicked)
    }

    @Test
    fun adminAccessChecker_nullUserReturnsUnauthenticated() = runBlocking {
        val result = AdminAccessChecker.verifyAdminAccess(user = null, firestore = null)
        assertEquals(AdminAccessState.Unauthenticated, result)
    }
}
