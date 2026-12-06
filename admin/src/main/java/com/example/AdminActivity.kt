package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.admin.R
import com.example.auth.AdminAccessChecker
import com.example.auth.AdminAccessState
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.data.local.RepairDatabase
import com.example.data.repository.RepairRepository
import com.example.ui.AdminPanelViewModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthSignInScreen
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.AndroidRepairNotificationDispatcher
import com.example.util.RepairRuntimeConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdminActivity : ComponentActivity() {
    private var pendingDeepLinkBookingId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        pendingDeepLinkBookingId = intent?.getStringExtra(AndroidRepairNotificationDispatcher.EXTRA_BOOKING_ID)
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val auth = remember { Firebase.auth }
            val currentUser by auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = auth.currentUser)

            val webClientId = remember(context) {
                runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
            }
            val databaseId = remember(context) {
                context.getString(R.string.firestore_database_id)
            }
            remember(databaseId, webClientId) {
                RepairRuntimeConfig.configure(
                    databaseId = databaseId,
                    defaultWebClientId = webClientId,
                    targetActivityClass = AdminActivity::class.java
                )
                true
            }

            var accessState by remember(currentUser?.uid) {
                mutableStateOf<AdminAccessState>(
                    if (currentUser == null) AdminAccessState.Unauthenticated else AdminAccessState.Verifying
                )
            }

            LaunchedEffect(Unit) {
                if (auth.currentUser == null) {
                    GoogleAuthHelper.attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = scope,
                        serverClientId = webClientId
                    )
                }
            }

            LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
                val user = currentUser
                if (user == null) {
                    accessState = AdminAccessState.Unauthenticated
                } else {
                    accessState = AdminAccessState.Verifying
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    accessState = AdminAccessChecker.verifyAdminAccess(
                        user = user,
                        firestore = firestore
                    )
                }
            }

            BackHandler {
                finish()
            }

            RepairDekhoTheme {
                when (val state = accessState) {
                    AdminAccessState.Unauthenticated -> {
                        AuthSignInScreen(
                            title = "RepairDekho Admin Sign-In",
                            subtitle = "Sign in with an authorized administrator Google account to manage bookings, catalog, and service hubs.",
                            onAuthSuccess = {},
                            serverClientId = webClientId
                        )
                    }

                    AdminAccessState.Verifying -> {
                        AdminVerifyingScreen(
                            onCancel = { finish() }
                        )
                    }

                    is AdminAccessState.Denied -> {
                        AdminAccessDeniedScreen(
                            accountEmail = state.email,
                            reason = state.reason,
                            onSignOutAndSwitch = {
                                scope.launch(Dispatchers.IO) {
                                    RepairRepository.clearUserSessionCache(
                                        RepairDatabase.getInstance(context),
                                        context
                                    )
                                }
                                GoogleAuthHelper.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            onOpenCustomerApp = {
                                if (RepairRuntimeConfig.launchCustomerApp(context)) {
                                    finish()
                                }
                            }
                        )
                    }

                    is AdminAccessState.Authorized -> {
                        val uid = state.uid
                        val email = state.email
                        key(uid) {
                            val adminViewModel: AdminPanelViewModel = viewModel(
                                key = "admin_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) {
                                            "APPLICATION_KEY missing from CreationExtras"
                                        }
                                        val database = RepairDatabase.getInstance(app)
                                        val appDbId = app.getString(R.string.firestore_database_id)
                                        val firestore = FirebaseFirestore.getInstance(appDbId)
                                        val repository = RepairRepository(
                                            database = database,
                                            firestore = firestore,
                                            currentUserId = uid,
                                            currentUserEmail = email,
                                            auth = auth,
                                            isAdminSession = true,
                                            notificationDispatcher = AndroidRepairNotificationDispatcher(
                                                context = app,
                                                targetActivityClass = AdminActivity::class.java
                                            ),
                                            context = app
                                        )
                                        AdminPanelViewModel(repository)
                                    }
                                }
                            )
                            val repository = adminViewModel.repository

                            val serviceableAreas by repository.serviceableAreas.collectAsState()
                            val bookings by repository.bookings.collectAsState()
                            val technicians by repository.techniciansFlow.collectAsState()
                            val brands by repository.brandsFlow.collectAsState()
                            val allBrandEntities by repository.allBrandEntitiesFlow.collectAsState()
                            val deviceServices by repository.deviceServicesFlow.collectAsState()
                            val repairServices by repository.repairServicesCatalog.collectAsState()
                            val models by repository.allModelsFlow.collectAsState()
                            val issues by repository.repairIssuesFlow.collectAsState()
                            val discountCodes by repository.discountCodesFlow.collectAsState()
                            val customerReviews by repository.customerReviewsFlow.collectAsState()
                            val warrantyClaims by repository.warrantyClaims.collectAsState()
                            val syncStatus by repository.catalogSyncStatus.collectAsState()

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                AdminPanelScreen(
                                    serviceableAreas = serviceableAreas,
                                    bookings = bookings,
                                    technicians = technicians,
                                    models = models,
                                    issues = issues,
                                    brands = brands,
                                    discountCodes = discountCodes,
                                    syncStatus = syncStatus,
                                    viewModel = adminViewModel,
                                    deepLinkBookingId = pendingDeepLinkBookingId,
                                    onDeepLinkConsumed = { pendingDeepLinkBookingId = null },
                                    deviceServices = deviceServices,
                                    allBrandEntities = allBrandEntities,
                                    repairServices = repairServices,
                                    onTriggerSync = {
                                        scope.launch {
                                            repository.syncCatalogWithFirebase()
                                        }
                                    },
                                    onAddArea = { pin, name, city, minOrder ->
                                        repository.addServiceableArea(pin, name, city, minOrder)
                                    },
                                    onToggleAreaStatus = { pin, active ->
                                        repository.toggleAreaStatus(pin, active)
                                    },
                                    onDeleteArea = { pin ->
                                        repository.deleteArea(pin)
                                    },
                                    onUpdateBookingStatus = { id, status, tech ->
                                        repository.updateBookingStatus(id, status, tech)
                                    },
                                    onAssignTechnician = { id, tech ->
                                        repository.assignTechnician(id, tech)
                                    },
                                    onLogContact = { id, note ->
                                        repository.logCustomerContact(id, note)
                                    },
                                    onAddModel = { name, brandId, modelNumber, price, deviceType ->
                                        repository.addCustomModel(name, brandId, modelNumber, price, deviceType)
                                    },
                                    onUpdateModelPrice = { id, newPrice ->
                                        repository.updateModelPrice(id, newPrice)
                                    },
                                    onToggleModelActive = { id, active ->
                                        repository.toggleModelActive(id, active)
                                    },
                                    onDeleteModel = { id ->
                                        repository.deleteModel(id)
                                    },
                                    onAddService = { title, subtitle, tagText, warrantyText, cost, turnaroundMinutes, iconKey ->
                                        val parsedMonths = Regex("\\d+").find(warrantyText)?.value?.toIntOrNull()?.coerceIn(0, 60) ?: 6
                                        repository.addCustomService(
                                            title = title,
                                            subtitle = subtitle,
                                            tagText = tagText,
                                            warrantyText = warrantyText,
                                            cost = cost,
                                            turnaroundMinutes = turnaroundMinutes,
                                            iconKey = iconKey,
                                            category = iconKey,
                                            warrantyMonths = parsedMonths
                                        )
                                    },
                                    onAddServiceWithDetails = { title, subtitle, tagText, warrantyText, cost, turnaroundMinutes, iconKey, category, warrantyMonths ->
                                        repository.addCustomService(
                                            title = title,
                                            subtitle = subtitle,
                                            tagText = tagText,
                                            warrantyText = warrantyText,
                                            cost = cost,
                                            turnaroundMinutes = turnaroundMinutes,
                                            iconKey = iconKey,
                                            category = category,
                                            warrantyMonths = warrantyMonths
                                        )
                                    },
                                    onUpdateServiceCost = { id, newCost ->
                                        repository.updateServiceCost(id, newCost)
                                    },
                                    onUpdateServiceDetails = { issueId, title, subtitle, cost, turnaroundMinutes, warrantyMonths, category, tagText, iconKey, isActive ->
                                        adminViewModel.updateServiceDetails(
                                            issueId = issueId,
                                            title = title,
                                            subtitle = subtitle,
                                            cost = cost,
                                            turnaroundMinutes = turnaroundMinutes,
                                            warrantyMonths = warrantyMonths,
                                            category = category,
                                            tagText = tagText,
                                            iconKey = iconKey,
                                            isActive = isActive
                                        )
                                    },
                                    onToggleServiceActive = { id, active ->
                                        repository.toggleServiceActive(id, active)
                                    },
                                    onDeleteService = { id ->
                                        repository.deleteService(id)
                                    },
                                    onAddOrUpdateBrand = { brandId, name, shortCode, colorHex, isActive ->
                                        adminViewModel.addOrUpdateBrand(
                                            brandId = brandId,
                                            name = name,
                                            shortCode = shortCode,
                                            brandColorHex = colorHex,
                                            isActive = isActive
                                        )
                                    },
                                    onToggleBrandActive = { brandId, isActive ->
                                        adminViewModel.toggleBrandActive(brandId, isActive)
                                    },
                                    onDeleteBrand = { brandId ->
                                        adminViewModel.deleteBrand(brandId)
                                    },
                                    onUpsertDeviceServiceRate = { modelId, serviceId, cost, isActive ->
                                        adminViewModel.upsertDeviceServiceRate(modelId, serviceId, cost, isActive)
                                    },
                                    onAddOrUpdateTechnician = { techUid, name, phone, techEmail, specialty, isActive, existingId ->
                                        adminViewModel.addOrUpdateTechnician(
                                            uid = techUid,
                                            name = name,
                                            phone = phone,
                                            email = techEmail,
                                            specialty = specialty,
                                            isActive = isActive,
                                            existingId = existingId
                                        )
                                    },
                                    onToggleTechnicianActive = { idOrUid, isActive ->
                                        adminViewModel.toggleTechnicianActive(idOrUid, isActive)
                                    },
                                    onDeleteTechnician = { idOrUid ->
                                        adminViewModel.deleteTechnician(idOrUid)
                                    },
                                    onAddDiscountCode = { code, title, desc, amount, minOrder ->
                                        repository.addDiscountCode(
                                            code = code,
                                            title = title,
                                            description = desc,
                                            discountAmount = amount,
                                            minOrderValue = minOrder
                                        )
                                    },
                                    onUpdateDiscountCode = { code, amount, desc ->
                                        repository.updateDiscountCode(code, amount, desc)
                                    },
                                    onToggleDiscountCodeActive = { code, active ->
                                        repository.toggleDiscountCodeActive(code, active)
                                    },
                                    onDeleteDiscountCode = { code ->
                                        repository.deleteDiscountCode(code)
                                    },
                                    customerReviews = customerReviews,
                                    onDeleteReview = { id ->
                                        repository.deleteCustomerReview(id)
                                    },
                                    warrantyClaims = warrantyClaims,
                                    onUpdateWarrantyClaimStatus = { claimId, newStatus, resolutionNotes ->
                                        adminViewModel.updateWarrantyClaimStatus(claimId, newStatus, resolutionNotes)
                                    },
                                    onOpenCustomerApp = {
                                        RepairRuntimeConfig.launchCustomerApp(context)
                                    },
                                    onExitAdmin = {
                                        finish()
                                    },
                                    onSignOut = {
                                        scope.launch(Dispatchers.IO) {
                                            RepairRepository.clearUserSessionCache(
                                                RepairDatabase.getInstance(context),
                                                context
                                            )
                                        }
                                        GoogleAuthHelper.signOut(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    },
                                    onResetOnboardingForTesting = {
                                        scope.launch {
                                            repository.resetOnboardingForTesting()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkBookingId = intent.getStringExtra(AndroidRepairNotificationDispatcher.EXTRA_BOOKING_ID)
    }
}

@Composable
fun AdminVerifyingScreen(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1329), Color(0xFF1E293B))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(RepairDekhoOrange.copy(alpha = 0.16f), CircleShape)
                    .border(1.5.dp, RepairDekhoOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Verifying Admin",
                    tint = RepairDekhoOrange,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                color = RepairDekhoOrange,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("admin_verifying_progress")
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Verifying Administrator Access",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Checking server-side role authorization...",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, Color(0xFF475569)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("admin_verifying_cancel_button")
            ) {
                Text("Cancel", color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AdminAccessDeniedScreen(
    accountEmail: String,
    reason: String,
    onSignOutAndSwitch: () -> Unit,
    onOpenCustomerApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_access_denied_card"),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color(0xFFFEE2E2), CircleShape)
                        .border(1.5.dp, Color(0xFFFCA5A5), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GppBad,
                        contentDescription = "Admin Access Restricted",
                        tint = BrandRed,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Admin Access Restricted",
                    color = BrandDarkNavy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = accountEmail.ifBlank { "Signed-in Google Account" },
                        color = BrandDarkNavy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = reason,
                    color = Color(0xFF475569),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onSignOutAndSwitch,
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_denied_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out & Switch Account",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenCustomerApp,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("admin_denied_customer_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = BrandDarkNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Return to Customer App",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
