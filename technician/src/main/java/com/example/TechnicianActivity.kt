package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Engineering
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
import com.example.auth.GoogleAuthHelper
import com.example.auth.TechnicianAccessChecker
import com.example.auth.TechnicianAccessState
import com.example.auth.authStateFlow
import com.example.data.local.RepairDatabase
import com.example.data.repository.RepairRepository
import com.example.technician.R
import com.example.ui.TechnicianViewModel
import com.example.ui.screens.AuthSignInScreen
import com.example.ui.screens.TechnicianPanelScreen
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoTheme
import com.example.util.AndroidRepairNotificationDispatcher
import com.example.util.RepairRuntimeConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val TechPortalAccent = Color(0xFF10B981)

class TechnicianActivity : ComponentActivity() {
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
                    targetActivityClass = TechnicianActivity::class.java
                )
                true
            }

            var hasNotificationPermission by remember {
                mutableStateOf(AndroidRepairNotificationDispatcher.hasNotificationPermission(context))
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasNotificationPermission = granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            }

            var accessState by remember(currentUser?.uid) {
                mutableStateOf<TechnicianAccessState>(
                    if (currentUser == null) TechnicianAccessState.Unauthenticated else TechnicianAccessState.Verifying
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
                    accessState = TechnicianAccessState.Unauthenticated
                } else {
                    accessState = TechnicianAccessState.Verifying
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    accessState = TechnicianAccessChecker.verifyTechnicianAccess(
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
                    TechnicianAccessState.Unauthenticated -> {
                        AuthSignInScreen(
                            title = "RepairDekho Field Tech Sign-In",
                            subtitle = "Sign in with the separate Technician Gmail invited by your Admin in RepairDekho Admin.",
                            onAuthSuccess = {},
                            serverClientId = webClientId
                        )
                    }

                    TechnicianAccessState.Verifying -> {
                        TechnicianVerifyingScreen(
                            onCancel = { finish() }
                        )
                    }

                    is TechnicianAccessState.Denied -> {
                        TechnicianAccessDeniedScreen(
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

                    is TechnicianAccessState.Authorized -> {
                        key(state.uid) {
                            val techViewModel: TechnicianViewModel = viewModel(
                                key = "tech_${state.uid}",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) {
                                            "APPLICATION_KEY missing from CreationExtras"
                                        }
                                        val database = RepairDatabase.getInstance(app)
                                        val appDbId = app.getString(R.string.firestore_database_id)
                                        val firestore = FirebaseFirestore.getInstance(appDbId)
                                        val dispatcher = AndroidRepairNotificationDispatcher(
                                            context = app,
                                            targetActivityClass = TechnicianActivity::class.java
                                        )
                                        val repository = RepairRepository(
                                            database = database,
                                            firestore = firestore,
                                            currentUserId = state.uid,
                                            currentUserEmail = state.email,
                                            auth = auth,
                                            isAdminSession = false,
                                            isTechnicianSession = true,
                                            technicianNameFilter = state.technicianName,
                                            notificationDispatcher = dispatcher,
                                            context = app
                                        )
                                        TechnicianViewModel(
                                            repository = repository,
                                            activeTechnicianUid = state.uid,
                                            activeTechnicianName = state.technicianName,
                                            isFleetLead = false
                                        )
                                    }
                                }
                            )

                            LaunchedEffect(hasNotificationPermission) {
                                techViewModel.repository.setNotificationPermissionGranted(hasNotificationPermission)
                            }

                            val targetDeepLinkId = pendingDeepLinkBookingId
                            LaunchedEffect(targetDeepLinkId) {
                                if (!targetDeepLinkId.isNullOrBlank()) {
                                    techViewModel.openJobDetail(targetDeepLinkId)
                                    pendingDeepLinkBookingId = null
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                TechnicianPanelScreen(
                                    viewModel = techViewModel,
                                    hasNotificationPermission = hasNotificationPermission,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onOpenCustomerApp = {
                                        RepairRuntimeConfig.launchCustomerApp(context)
                                    },
                                    onExitTechnicianPortal = { finish() },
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
fun TechnicianVerifyingScreen(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF062C24), Color(0xFF0F172A))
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
                    .background(TechPortalAccent.copy(alpha = 0.16f), CircleShape)
                    .border(1.5.dp, TechPortalAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Engineering,
                    contentDescription = "Verifying Field Technician",
                    tint = TechPortalAccent,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                color = TechPortalAccent,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("tech_verifying_progress")
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Verifying Field Technician Roster",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Checking server-side technician authorization...",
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
                    .testTag("tech_verifying_cancel_button")
            ) {
                Text("Cancel", color = Color(0xFFE2E8F0), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun TechnicianAccessDeniedScreen(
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
                    colors = listOf(Color(0xFF062C24), Color(0xFF0F172A))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tech_access_denied_card"),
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
                        contentDescription = "Technician Access Restricted",
                        tint = BrandRed,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Technician Access Restricted",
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tech_denied_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out & Switch Account",
                        color = Color.White,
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
                        .testTag("tech_denied_customer_app_button")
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
