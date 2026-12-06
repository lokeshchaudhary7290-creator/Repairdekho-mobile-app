package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AdminAccessChecker
import com.example.auth.TechnicianAccessChecker
import com.example.auth.TechnicianAccessState
import com.example.data.remote.FirestoreTechnician
import com.example.data.remote.FirestoreTechnicianInvite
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
class TechnicianIsolationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manifestRegistersOnlyTechnicianActivityAndCompliesWithPlayMediaPolicy() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowBackupEnabled =
            (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        assertFalse("android:allowBackup must be false", allowBackupEnabled)

        val pm = context.packageManager
        val techActivity = pm.getActivityInfo(
            ComponentName(context, TechnicianActivity::class.java),
            PackageManager.GET_META_DATA
        )
        assertTrue("TechnicianActivity must be exported for launcher entry", techActivity.exported)
        val label = techActivity.loadLabel(pm).toString()
        assertEquals("RepairDekho Tech", label)
        assertTrue("Launcher title must stay <= 30 chars for Play policy", label.length <= 30)

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }
        val launcherActivities = pm.queryIntentActivities(launcherIntent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
        assertEquals(
            "Tech APK must declare ONLY TechnicianActivity as LAUNCHER",
            listOf("com.example.TechnicianActivity"),
            launcherActivities
        )

        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("POST_NOTIFICATIONS must be declared", Manifest.permission.POST_NOTIFICATIONS in requested)
        assertFalse("Must use PickVisualMedia instead of READ_MEDIA_IMAGES", Manifest.permission.READ_MEDIA_IMAGES in requested)
        assertFalse("Must not request legacy READ_EXTERNAL_STORAGE", Manifest.permission.READ_EXTERNAL_STORAGE in requested)
    }

    @Test
    fun technicianAccessDeniedScreenDisplaysReasonAndActions() {
        var customerClicked = false
        composeRule.setContent {
            RepairDekhoTheme {
                TechnicianAccessDeniedScreen(
                    accountEmail = "customer@gmail.com",
                    reason = "Not registered as an active field technician.",
                    onSignOutAndSwitch = {},
                    onOpenCustomerApp = { customerClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("tech_access_denied_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tech_denied_customer_app_button").performClick()
        assertTrue(customerClicked)
    }

    @Test
    fun technicianAccessCheckerRejectsAdminAndSelfClaimsActiveInvite() = runBlocking {
        // Admin fallback removed: Admin email must be rejected in Tech app
        val adminRejected = TechnicianAccessChecker.verifyTechnicianAccessByIdentity(
            uid = "admin_uid",
            email = AdminAccessChecker.PRIMARY_ADMIN_EMAIL,
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { null },
            claimTechnicianFromInvite = { _, _, _ -> error("Should not claim for admin") }
        )
        assertTrue(adminRejected is TechnicianAccessState.Denied)

        // Uninvited user rejected
        val uninvitedRejected = TechnicianAccessChecker.verifyTechnicianAccessByIdentity(
            uid = "random_uid",
            email = "customer@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { null },
            claimTechnicianFromInvite = { _, _, _ -> error("Should not claim uninvited") }
        )
        assertTrue(uninvitedRejected is TechnicianAccessState.Denied)

        // Active Admin-invited Gmail self-claims /technicians/{uid} and authorizes as non-fleet-lead tech
        var claimedUid = ""
        val authorized = TechnicianAccessChecker.verifyTechnicianAccessByIdentity(
            uid = "tech_firebase_uid_1",
            email = "ramesh.tech@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = { null },
            fetchRemoteInviteByEmail = { emailLower ->
                FirestoreTechnicianInvite(
                    id = "inv_ramesh",
                    inviteId = "inv_ramesh",
                    techId = "t_1001",
                    emailLower = emailLower,
                    name = "Ramesh Kumar",
                    phone = "+91 98111 22334",
                    specialty = "Screen & Battery",
                    isActive = true
                )
            },
            claimTechnicianFromInvite = { uid, emailLower, invite ->
                claimedUid = uid
                FirestoreTechnician(
                    id = uid,
                    uid = uid,
                    techId = invite.techId,
                    inviteId = invite.inviteId,
                    name = invite.name,
                    phone = invite.phone,
                    email = emailLower,
                    specialty = invite.specialty,
                    isActive = true
                )
            }
        )
        assertTrue(authorized is TechnicianAccessState.Authorized)
        val authSuccess = authorized as TechnicianAccessState.Authorized
        assertEquals("tech_firebase_uid_1", claimedUid)
        assertEquals("t_1001", authSuccess.technicianId)
        assertEquals("Ramesh Kumar", authSuccess.technicianName)
        assertFalse(authSuccess.isFleetLead)

        // Returning active technician with unverified or mismatched email must be denied
        val unverifiedReturning = TechnicianAccessChecker.verifyTechnicianAccessByIdentity(
            uid = "tech_firebase_uid_1",
            email = "ramesh.tech@gmail.com",
            emailVerified = false,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = {
                FirestoreTechnician(
                    id = "tech_firebase_uid_1",
                    uid = "tech_firebase_uid_1",
                    techId = "t_1001",
                    name = "Ramesh Kumar",
                    email = "ramesh.tech@gmail.com",
                    isActive = true
                )
            },
            fetchRemoteInviteByEmail = { null },
            claimTechnicianFromInvite = { _, _, _ -> error("Should not claim") }
        )
        assertTrue(unverifiedReturning is TechnicianAccessState.Denied)

        val mismatchedReturning = TechnicianAccessChecker.verifyTechnicianAccessByIdentity(
            uid = "tech_firebase_uid_1",
            email = "attacker@gmail.com",
            emailVerified = true,
            checkRemoteAdminDoc = { false },
            fetchRemoteTechnician = {
                FirestoreTechnician(
                    id = "tech_firebase_uid_1",
                    uid = "tech_firebase_uid_1",
                    techId = "t_1001",
                    name = "Ramesh Kumar",
                    email = "ramesh.tech@gmail.com",
                    isActive = true
                )
            },
            fetchRemoteInviteByEmail = { null },
            claimTechnicianFromInvite = { _, _, _ -> error("Should not claim") }
        )
        assertTrue(mismatchedReturning is TechnicianAccessState.Denied)
    }
}
