package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import com.example.auth.CustomerAccessChecker
import com.example.auth.CustomerAccessState
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.data.local.RepairDatabase
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.repository.RepairRepository
import com.example.ui.AppTab
import com.example.ui.RepairViewModel
import com.example.ui.components.BottomNavBarWithFab
import com.example.ui.dialogs.CitySelectorDialog
import com.example.ui.dialogs.LocationPermissionRationaleDialog
import com.example.ui.dialogs.OffersDialog
import com.example.ui.dialogs.QuickActionNavigationSheet
import com.example.ui.dialogs.SerialGuideDialog
import com.example.ui.dialogs.UnsupportedAreaNoticeDialog
import com.example.ui.screens.AccessoriesScreen
import com.example.ui.screens.AuthSignInScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MobileRepairServicesScreen
import com.example.ui.screens.MyRepairsScreen
import com.example.ui.screens.OnboardingGateScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RepairOrderStatusScreen
import com.example.ui.screens.SubmitRepairRequestScreen
import com.example.ui.screens.UnserviceableAreaScreen
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.AndroidRepairNotificationDispatcher
import com.example.util.NoOpRepairNotificationDispatcher
import com.example.util.RepairRuntimeConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkBookingId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkBookingId = intent?.getStringExtra(AndroidRepairNotificationDispatcher.EXTRA_BOOKING_ID)
        setContent {
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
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
                    targetActivityClass = MainActivity::class.java
                )
                true
            }

            var isGuestBrowsing by rememberSaveable { mutableStateOf(false) }
            var customerAccessState by remember(currentUser?.uid) {
                mutableStateOf<CustomerAccessState>(
                    if (currentUser == null) CustomerAccessState.Unauthenticated else CustomerAccessState.Verifying
                )
            }

            LaunchedEffect(currentUser) {
                if (currentUser != null) {
                    isGuestBrowsing = false
                }
            }

            LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
                val user = currentUser
                if (user == null) {
                    customerAccessState = CustomerAccessState.Unauthenticated
                } else {
                    customerAccessState = CustomerAccessState.Verifying
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    customerAccessState = CustomerAccessChecker.verifyCustomerAccess(
                        user = user,
                        firestore = firestore
                    )
                }
            }

            LaunchedEffect(Unit) {
                if (auth.currentUser == null) {
                    GoogleAuthHelper.attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = coroutineScope,
                        serverClientId = webClientId
                    )
                }
            }

            RepairDekhoTheme {
                val user = currentUser
                if (user == null && !isGuestBrowsing) {
                    AuthSignInScreen(
                        onAuthSuccess = {},
                        onBrowseAsGuest = { isGuestBrowsing = true },
                        serverClientId = webClientId
                    )
                } else if (user == null) {
                    key("guest") {
                        val guestViewModel: RepairViewModel = viewModel(
                            key = "guest",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val database = RepairDatabase.getInstance(app)
                                    val repository = RepairRepository(
                                        database = database,
                                        firestore = null,
                                        currentUserId = "",
                                        currentUserEmail = "",
                                        auth = null,
                                        isAdminSession = false,
                                        notificationDispatcher = NoOpRepairNotificationDispatcher,
                                        context = app
                                    )
                                    RepairViewModel(repository)
                                }
                            }
                        )
                        RepairDekhoApp(
                            viewModel = guestViewModel,
                            isGuestMode = true,
                            onRequireSignIn = { isGuestBrowsing = false }
                        )
                    }
                } else {
                    when (val access = customerAccessState) {
                        CustomerAccessState.Unauthenticated,
                        CustomerAccessState.Verifying -> {
                            CustomerVerifyingScreen()
                        }

                        is CustomerAccessState.Denied -> {
                            CustomerAccessDeniedScreen(
                                accountEmail = access.email,
                                conflictingRole = access.conflictingRole,
                                reason = access.reason,
                                onSignOutAndSwitch = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        RepairRepository.clearUserSessionCache(
                                            RepairDatabase.getInstance(context),
                                            context
                                        )
                                    }
                                    GoogleAuthHelper.signOut(
                                        credentialManager = credentialManager,
                                        scope = coroutineScope
                                    )
                                },
                                onBrowseAsGuest = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        RepairRepository.clearUserSessionCache(
                                            RepairDatabase.getInstance(context),
                                            context
                                        )
                                    }
                                    GoogleAuthHelper.signOut(
                                        credentialManager = credentialManager,
                                        scope = coroutineScope,
                                        onSignOutComplete = { isGuestBrowsing = true }
                                    )
                                }
                            )
                        }

                        is CustomerAccessState.Authorized -> {
                            val uid = access.uid
                            val email = access.email
                            key(uid) {
                                val viewModel: RepairViewModel = viewModel(
                                    key = uid,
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
                                                isAdminSession = false,
                                                notificationDispatcher = AndroidRepairNotificationDispatcher(
                                                    context = app,
                                                    targetActivityClass = MainActivity::class.java
                                                ),
                                                context = app
                                            )
                                            RepairViewModel(repository)
                                        }
                                    }
                                )
                                RepairDekhoApp(
                                    viewModel = viewModel,
                                    userEmail = email,
                                    focusedBookingId = pendingDeepLinkBookingId,
                                    onFocusConsumed = { pendingDeepLinkBookingId = null },
                                    onSignOut = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            RepairRepository.clearUserSessionCache(
                                                RepairDatabase.getInstance(context),
                                                context
                                            )
                                        }
                                        GoogleAuthHelper.signOut(
                                            credentialManager = credentialManager,
                                            scope = coroutineScope
                                        )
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
fun RepairDekhoApp(
    viewModel: RepairViewModel,
    userEmail: String = "",
    focusedBookingId: String? = null,
    onFocusConsumed: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
    isGuestMode: Boolean = false,
    onRequireSignIn: () -> Unit = {}
) {
    val context = LocalContext.current

    // Onboarding & Serviceability Gate States
    val hasCompletedOnboarding by viewModel.repository.hasCompletedOnboarding.collectAsState()
    val isCurrentAreaServiceable by viewModel.repository.isCurrentAreaServiceable.collectAsState()
    val isLocationPermissionGranted by viewModel.repository.isLocationPermissionGranted.collectAsState()
    val currentPincode by viewModel.repository.currentPincode.collectAsState()
    val serviceableAreas by viewModel.repository.serviceableAreas.collectAsState()

    // Dialog & Navigation states
    val currentTab by viewModel.currentTab.collectAsState()
    val selectedCity by viewModel.selectedCity.collectAsState()
    val selectedDeviceType by viewModel.repository.selectedDeviceType.collectAsState()
    val selectedBrandId by viewModel.repository.selectedBrandId.collectAsState()
    val selectedModel by viewModel.repository.selectedModel.collectAsState()
    val searchQuery by viewModel.repository.searchQuery.collectAsState()
    val selectedIssueIds by viewModel.repository.selectedIssueIds.collectAsState()
    val filteredModels by viewModel.filteredModels.collectAsState()
    val brands by viewModel.brandsFlow.collectAsStateWithLifecycle()
    val categorizedServicesCatalog by viewModel.categorizedServicesCatalogFlow.collectAsStateWithLifecycle()
    val catalogSearchQuery by viewModel.catalogSearchQueryFlow.collectAsStateWithLifecycle()
    val searchedCategorizedCatalog by viewModel.searchedCategorizedCatalogFlow.collectAsStateWithLifecycle()
    val mobileRepairOrders by viewModel.mobileRepairOrdersFlow.collectAsStateWithLifecycle()
    val allModels by viewModel.allModelsFlow.collectAsState()
    val repairIssues by viewModel.repairIssuesFlow.collectAsState()
    val roomRepairServices by viewModel.repairServicesCatalogFlow.collectAsState()
    val bookings by viewModel.repository.bookings.collectAsState()
    val proofPhotoSyncVersion by viewModel.proofPhotoSyncVersionFlow.collectAsStateWithLifecycle()
    val warrantyClaims by viewModel.warrantyClaims.collectAsState()
    val cartItemIds by viewModel.repository.cartItemIds.collectAsState()
    val deviceServices by viewModel.deviceServicesFlow.collectAsState()
    val discountCodes by viewModel.discountCodesFlow.collectAsState()
    val customerReviews by viewModel.customerReviewsFlow.collectAsState()
    val wikiInfo = selectedModel?.let { viewModel.getWikiInfoForModel(it) }

    val savedCustomerName by viewModel.repository.savedCustomerName.collectAsState()
    val savedCustomerPhone by viewModel.repository.savedCustomerPhone.collectAsState()
    val savedAddress by viewModel.repository.savedAddress.collectAsState()

    val submitRequestIsInspection by viewModel.submitRequestIsInspection.collectAsStateWithLifecycle()
    val submitRequestCouponCode by viewModel.submitRequestCouponCode.collectAsStateWithLifecycle()

    fun requireSignedInAction(action: () -> Unit) {
        if (isGuestMode) {
            onRequireSignIn()
        } else {
            action()
        }
    }

    val showSerialGuideDialog by viewModel.showSerialGuideDialog.collectAsState()
    val showOffersDialog by viewModel.showOffersDialog.collectAsState()
    val showLocationRationaleDialog by viewModel.showLocationRationaleDialog.collectAsState()
    val showUnsupportedAreaDialog by viewModel.showUnsupportedAreaDialog.collectAsState()
    val serviceEligibility by viewModel.serviceEligibility.collectAsState()
    val permissionRequestTrigger by viewModel.permissionRequestTrigger.collectAsState()
    val bookingSuccessMessage by viewModel.bookingSuccessMessage.collectAsState()

    var showCityDialog by remember { mutableStateOf(false) }
    var showQuickMenuSheet by remember { mutableStateOf(false) }
    var showUnserviceableScreen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(focusedBookingId) {
        if (!focusedBookingId.isNullOrBlank()) {
            viewModel.setTab(AppTab.MY_REPAIRS)
        }
    }

    // Runtime Permission Launcher for Location and Notifications
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val notifGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            results[Manifest.permission.POST_NOTIFICATIONS] == true
        } else true

        val anyLocation = fineGranted || coarseGranted
        viewModel.repository.setLocationPermissionGranted(anyLocation)
        viewModel.repository.setNotificationPermissionGranted(notifGranted)

        if (anyLocation) {
            // Trigger Fused Location Provider to detect user pincode in background
            viewModel.detectLocationWithFusedProvider(context)
        }
    }

    // Trigger permission dialog when requested by user click on locked price
    LaunchedEffect(permissionRequestTrigger) {
        if (permissionRequestTrigger > 0) {
            val perms = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    // Check device location permission on startup and detect location via Fused Location Provider if granted
    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val anyLocation = fineGranted || coarseGranted
        viewModel.repository.setLocationPermissionGranted(anyLocation)
        if (anyLocation) {
            viewModel.detectLocationWithFusedProvider(context)
        }
    }

    // SnackBar message
    LaunchedEffect(bookingSuccessMessage) {
        bookingSuccessMessage?.let { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Long
            )
            viewModel.dismissSuccessMessage()
        }
    }

    // Top-Level Screen Routing:
    // 1. First Launch Onboarding & Serviceability Gate (authenticated users only; guests browse catalog freely)
    if (!isGuestMode && !hasCompletedOnboarding) {
        OnboardingGateScreen(
            serviceableAreas = serviceableAreas,
            initialName = savedCustomerName,
            initialPhone = savedCustomerPhone,
            userEmail = userEmail,
            onOnboardingSuccess = { name, phone, address, pincode ->
                viewModel.repository.completeOnboarding(name, phone, address, pincode)
            },
            onAreaUnserviceable = { pincode, _ ->
                viewModel.repository.setCustomerPincode(pincode)
                showUnserviceableScreen = true
            }
        )
        return
    }

    // 2. Unserviceable Area Notice Screen (triggered when user enters an unserviceable pincode)
    if (showUnserviceableScreen) {
        UnserviceableAreaScreen(
            unserviceablePincode = currentPincode.ifBlank { "Unknown" },
            detectedArea = savedAddress,
            onTryAnotherPincode = {
                showUnserviceableScreen = false
                viewModel.repository.setCustomerPincode("")
                viewModel.repository.resetOnboardingForTesting()
            },
            onContinueBrowsing = {
                showUnserviceableScreen = false
            }
        )
        return
    }

    if (currentTab != AppTab.HOME) {
        BackHandler {
            viewModel.setTab(AppTab.HOME)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomNavBarWithFab(
                currentTab = currentTab,
                onTabSelected = { tab ->
                    if (isGuestMode && tab in setOf(
                            AppTab.MY_REPAIRS,
                            AppTab.ORDER_TRACKING,
                            AppTab.PROFILE,
                            AppTab.SUBMIT_REQUEST,
                            AppTab.BOOK_REPAIR
                        )
                    ) {
                        onRequireSignIn()
                    } else if (tab == AppTab.BOOK_REPAIR) {
                        viewModel.openSubmitRequestScreen()
                    } else {
                        viewModel.setTab(tab)
                    }
                },
                onBookRepairClick = { requireSignedInAction { viewModel.openSubmitRequestScreen() } }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            if (isGuestMode) {
                Surface(
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Guest Catalog • Sign in to book repairs & track orders",
                            color = BrandDarkNavy,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequireSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("guest_sign_in_cta")
                        ) {
                            Text(
                                text = "Sign In",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentTab) {
                AppTab.HOME -> {
                    HomeScreen(
                        selectedCity = selectedCity,
                        onCityClick = { showCityDialog = true },
                        onSupportClick = { requireSignedInAction { viewModel.setTab(AppTab.PROFILE) } },
                        onOffersClick = { viewModel.openOffers() },
                        onMenuClick = { showQuickMenuSheet = true },
                        onAccessoriesClick = { viewModel.setTab(AppTab.ACCESSORIES) },
                        selectedDeviceType = selectedDeviceType,
                        onSelectDeviceType = { viewModel.repository.selectDeviceType(it) },
                        brands = brands.ifEmpty { viewModel.repository.brands },
                        selectedBrandId = selectedBrandId,
                        onSelectBrand = { viewModel.repository.selectBrand(it) },
                        models = filteredModels,
                        allModels = allModels,
                        selectedModel = selectedModel,
                        onSelectModel = { viewModel.repository.selectModel(it) },
                        onClearDevice = { viewModel.clearSelectedDevice() },
                        searchQuery = searchQuery,
                        onSearchChange = { viewModel.repository.setSearchQuery(it) },
                        onHowToFindSnClick = { viewModel.openSerialGuide() },
                        onInitiateRepairClick = { requireSignedInAction { viewModel.openSubmitRequestScreen() } },
                        issues = repairIssues,
                        selectedIssueIds = selectedIssueIds,
                        onToggleIssue = { viewModel.repository.toggleIssue(it) },
                        onStartRepairClick = { requireSignedInAction { viewModel.openSubmitRequestScreen() } },
                        onBookInspectionClick = { requireSignedInAction { viewModel.openSubmitRequestScreen(inspectionOnly = true) } },
                        accessories = viewModel.repository.accessories,
                        onAccessoryItemClick = { viewModel.setTab(AppTab.ACCESSORIES) },
                        associatedServices = deviceServices,
                        activeCoupons = discountCodes.filter { it.isActive },
                        onBookServiceForDevice = { model, service ->
                            requireSignedInAction {
                                viewModel.openSubmitRequestForService(model, service.serviceId)
                            }
                        },
                        isLocationGranted = isLocationPermissionGranted,
                        onEnableLocationClick = { viewModel.promptLocationPermission() },
                        serviceEligibility = serviceEligibility,
                        onUnsupportedClick = { _, _ -> viewModel.showUnsupportedAreaNotice() },
                        reviews = customerReviews,
                        wikiInfo = wikiInfo,
                        onUpvoteReview = { reviewId ->
                            requireSignedInAction { viewModel.upvoteReviewHelpful(reviewId) }
                        },
                        onSubmitReview = { name, location, modelName, serviceTitle, rating, text ->
                            requireSignedInAction {
                                val (resolvedModelId, resolvedBrandId) = viewModel.resolveModelAndBrandForReview(modelName)
                                val resolvedServiceId = viewModel.inferServiceIdFromTitle(serviceTitle)
                                viewModel.submitCustomerReview(
                                    customerName = name,
                                    location = location,
                                    deviceModelId = resolvedModelId,
                                    deviceModelName = modelName,
                                    brandId = resolvedBrandId,
                                    serviceId = resolvedServiceId,
                                    serviceTitle = serviceTitle,
                                    rating = rating,
                                    reviewText = text
                                )
                            }
                        },
                        onSubmitModelServiceReview = { name, location, modelId, modelName, brandId, serviceId, serviceTitle, rating, text ->
                            requireSignedInAction {
                                viewModel.submitCustomerReview(
                                    customerName = name,
                                    location = location,
                                    deviceModelId = modelId,
                                    deviceModelName = modelName,
                                    brandId = brandId,
                                    serviceId = serviceId,
                                    serviceTitle = serviceTitle,
                                    rating = rating,
                                    reviewText = text
                                )
                            }
                        },
                        onBrowseServicesClick = { viewModel.openServicesCatalog() },
                        onOpenBookRepairForm = { requireSignedInAction { viewModel.openSubmitRequestScreen() } },
                        onOpenOrderTracker = { requireSignedInAction { viewModel.openOrderStatusTracking() } }
                    )
                }

                AppTab.SERVICES -> {
                    val activeCatalog = if (catalogSearchQuery.isNotBlank()) {
                        searchedCategorizedCatalog
                    } else {
                        categorizedServicesCatalog
                    }
                    MobileRepairServicesScreen(
                        categorizedCatalog = activeCatalog,
                        fallbackBrands = brands,
                        fallbackModels = allModels,
                        fallbackDeviceServices = deviceServices,
                        initialBrandId = selectedBrandId.takeIf { it.isNotBlank() },
                        initialModelId = selectedModel?.id,
                        searchQuery = catalogSearchQuery,
                        onSearchQueryChange = { viewModel.updateCatalogSearchQuery(it) },
                        onBookService = { model, serviceId ->
                            requireSignedInAction {
                                viewModel.openSubmitRequestForService(model, serviceId)
                            }
                        },
                        onBackClick = { viewModel.setTab(AppTab.HOME) }
                    )
                }

                AppTab.BOOK_REPAIR,
                AppTab.SUBMIT_REQUEST -> {
                    SubmitRepairRequestScreen(
                        brands = brands.ifEmpty { viewModel.repository.brands },
                        allModels = allModels,
                        roomServices = roomRepairServices,
                        fallbackIssues = repairIssues,
                        deviceServices = deviceServices,
                        discountCodes = discountCodes,
                        serviceableAreas = serviceableAreas,
                        initialSelectedModel = selectedModel,
                        initialSelectedServiceIds = selectedIssueIds,
                        initialIsInspection = submitRequestIsInspection,
                        initialCouponCode = submitRequestCouponCode,
                        savedCustomerName = savedCustomerName,
                        savedCustomerPhone = savedCustomerPhone,
                        savedAddress = savedAddress,
                        savedPincode = currentPincode,
                        onBackClick = { viewModel.setTab(AppTab.HOME) },
                        onSubmitRequest = { brandName, modelName, selectedIssues, isInspection, name, phone, address, date, slot, customerNote, landmark, issuesDetails, customPrice, appliedCouponCode, discountAmount, paymentMethod, paymentReference ->
                            requireSignedInAction {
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
                        }
                    )
                }

                AppTab.ORDER_TRACKING -> {
                    RepairOrderStatusScreen(
                        orders = mobileRepairOrders,
                        onUpdateOrderStatus = { orderId, nextStatus, note ->
                            viewModel.updateRepairOrderSimpleStatus(orderId, nextStatus, note)
                        },
                        onBookNewRepairClick = { requireSignedInAction { viewModel.openSubmitRequestScreen() } },
                        onBackClick = { viewModel.setTab(AppTab.MY_REPAIRS) },
                        allowStageTransition = false
                    )
                }

                AppTab.MY_REPAIRS -> {
                    MyRepairsScreen(
                        bookings = bookings,
                        allModels = allModels,
                        deviceServices = deviceServices,
                        warrantyClaims = warrantyClaims,
                        proofPhotoSyncVersion = proofPhotoSyncVersion,
                        focusedBookingId = focusedBookingId,
                        onFocusConsumed = onFocusConsumed,
                        onBookNewRepairClick = { viewModel.openSubmitRequestScreen() },
                        onOpenOrderStatusTracker = { viewModel.openOrderStatusTracking() },
                        onRescheduleBooking = { id, date, slot ->
                            viewModel.rescheduleBooking(id, date, slot)
                        },
                        onCancelBooking = { id, reason ->
                            viewModel.cancelBooking(id, reason)
                        },
                        onSubmitWarrantyClaim = { bookingId, desc ->
                            viewModel.submitWarrantyClaim(bookingId, desc)
                        },
                        onSubmitRating = { id, stars, reviewText ->
                            viewModel.submitRating(id, stars)
                            if (reviewText.isNotBlank()) {
                                val booking = bookings.firstOrNull { it.bookingId == id }
                                if (booking != null) {
                                    val (resolvedModelId, resolvedBrandId) = viewModel.resolveModelAndBrandForReview(booking.deviceModelName)
                                    val primaryIssue = booking.selectedIssues.firstOrNull()
                                    val serviceSummary = if (booking.selectedIssues.isNotEmpty()) {
                                        booking.selectedIssues.joinToString(", ") { it.title }
                                    } else {
                                        booking.issuesDetails.ifBlank { "Doorstep Repair" }
                                    }
                                    val resolvedServiceId = primaryIssue?.id ?: viewModel.inferServiceIdFromTitle(serviceSummary)
                                    viewModel.submitCustomerReview(
                                        customerName = booking.customerName.ifBlank { savedCustomerName.ifBlank { "Verified Customer" } },
                                        location = selectedCity,
                                        deviceModelId = resolvedModelId,
                                        deviceModelName = booking.deviceModelName,
                                        brandId = resolvedBrandId,
                                        serviceId = resolvedServiceId,
                                        serviceTitle = serviceSummary,
                                        rating = stars,
                                        reviewText = reviewText
                                    )
                                }
                            }
                        }
                    )
                }



                AppTab.ACCESSORIES -> {
                    AccessoriesScreen(
                        accessories = viewModel.repository.accessories,
                        cartItemIds = cartItemIds,
                        onToggleCart = { viewModel.repository.toggleCart(it) },
                        isLocationGranted = isLocationPermissionGranted,
                        onEnableLocationClick = { viewModel.promptLocationPermission() },
                        customerAddress = savedAddress,
                        customerPhone = savedCustomerPhone,
                        onCheckoutCart = { items ->
                            requireSignedInAction {
                                val names = items.joinToString(", ") { it.name }
                                val total = items.sumOf { it.price }
                                viewModel.confirmWizardBooking(
                                    brandName = "Genuine Accessories",
                                    modelName = "${items.size} Items",
                                    selectedIssues = emptyList(),
                                    isInspection = false,
                                    name = savedCustomerName.ifBlank { "Customer" },
                                    phone = savedCustomerPhone.ifBlank { "+91 98765 43210" },
                                    address = savedAddress.ifBlank { "Doorstep NCR Express" },
                                    date = "Today (Express 2-hr)",
                                    slot = "Immediate Doorstep",
                                    customerNote = "Accessories delivery: $names",
                                    alternatePhone = "",
                                    landmark = "",
                                    issuesDetails = "Accessories Ordered: $names",
                                    customPrice = total,
                                    appliedCouponCode = null,
                                    discountAmount = 0,
                                    selectedAccessories = items.map { it.name }
                                )
                                viewModel.clearCart()
                            }
                        }
                    )
                }

                AppTab.PROFILE -> {
                    ProfileScreen(
                        customerName = savedCustomerName,
                        customerPhone = savedCustomerPhone,
                        customerAddress = savedAddress,
                        userEmail = userEmail,
                        selectedCity = selectedCity,
                        onCityClick = { showCityDialog = true },
                        onViewMyRepairsClick = { viewModel.setTab(AppTab.MY_REPAIRS) },
                        onResetOnboarding = if (BuildConfig.DEBUG) {
                            { viewModel.repository.resetOnboardingForTesting() }
                        } else {
                            null
                        },
                        onUpdateProfile = { name, phone, address ->
                            viewModel.updateCustomerProfile(name, phone, address)
                        },
                        onSignOut = onSignOut
                    )
                }
            }
            }
        }
    }

    // Unified booking entry uses SubmitRepairRequestScreen across all customer triggers.

    // S/N Guide Dialog
    if (showSerialGuideDialog) {
        SerialGuideDialog(
            onDismiss = { viewModel.closeSerialGuide() }
        )
    }

    // Offers Dialog
    if (showOffersDialog) {
        OffersDialog(
            offers = discountCodes.filter { it.isActive },
            onDismiss = { viewModel.closeOffers() },
            onApplyCoupon = { code ->
                requireSignedInAction {
                    viewModel.applyCouponAndOpenWizard(code)
                }
            }
        )
    }

    // City Selector Dialog
    if (showCityDialog) {
        CitySelectorDialog(
            selectedCity = selectedCity,
            onSelectCity = { viewModel.selectCity(it) },
            onDismiss = { showCityDialog = false }
        )
    }

    // Location Permission Rationale Dialog (Explains mandatory pricing rule)
    if (showLocationRationaleDialog) {
        LocationPermissionRationaleDialog(
            onEnablePermissionClick = {
                viewModel.triggerPermissionRequest()
            },
            onDismiss = {
                viewModel.dismissLocationRationale()
            }
        )
    }

    // Unsupported Service Area Dialog (Restricts booking when user location is outside admin-approved hubs)
    if (showUnsupportedAreaDialog) {
        val hubs = serviceableAreas.filter { it.isActive }.map { "${it.areaName} (${it.pincode})" }
        UnsupportedAreaNoticeDialog(
            detectedPincode = currentPincode,
            detectedArea = savedAddress,
            authorizedHubs = hubs,
            onDismiss = { viewModel.dismissUnsupportedAreaDialog() },
            onChangePincode = {
                viewModel.dismissUnsupportedAreaDialog()
                showUnserviceableScreen = true
            }
        )
    }

    // Quick Action Navigation Sheet
    if (showQuickMenuSheet) {
        QuickActionNavigationSheet(
            selectedCity = selectedCity,
            onDismiss = { showQuickMenuSheet = false },
            onBookRepair = {
                requireSignedInAction { viewModel.openSubmitRequestScreen() }
            },
            onViewMyRepairs = {
                requireSignedInAction { viewModel.setTab(AppTab.MY_REPAIRS) }
            },
            onViewAccessories = {
                viewModel.setTab(AppTab.ACCESSORIES)
            },
            onOpenOffers = {
                viewModel.openOffers()
            },
            onSelectCity = {
                showCityDialog = true
            },
            onOpenProfile = {
                requireSignedInAction { viewModel.setTab(AppTab.PROFILE) }
            },
            onBrowseServices = {
                viewModel.openServicesCatalog()
            },
            onOpenBookRepairForm = {
                requireSignedInAction { viewModel.openSubmitRequestScreen() }
            },
            onOpenOrderTracker = {
                requireSignedInAction { viewModel.openOrderStatusTracking() }
            }
        )
    }
}

@Composable
fun CustomerVerifyingScreen(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BrandDarkNavy, Color(0xFF1E293B))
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
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Verifying Customer Account",
                    tint = RepairDekhoOrange,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                color = RepairDekhoOrange,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("customer_verifying_progress")
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Verifying Customer Account",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Checking separate role isolation...",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CustomerAccessDeniedScreen(
    accountEmail: String,
    conflictingRole: String,
    reason: String,
    onSignOutAndSwitch: () -> Unit,
    onBrowseAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BrandDarkNavy, Color(0xFF1E293B))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customer_access_denied_card"),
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
                        contentDescription = "Separate Customer Gmail Required",
                        tint = BrandRed,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Restricted to $conflictingRole App",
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
                        .testTag("customer_denied_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out & Use Customer Gmail",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onBrowseAsGuest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("customer_denied_guest_button")
                ) {
                    Text(
                        text = "Sign Out & Browse as Guest",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

