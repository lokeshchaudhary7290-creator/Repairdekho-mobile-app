package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SyncHistoryItem
import com.example.ui.theme.BrandDarkNavy
import com.example.util.RepairAlertItem

private val SettingsHeaderStart = Color(0xFF062C24)
private val SettingsHeaderEnd = Color(0xFF0F172A)
private val SettingsEmerald = Color(0xFF059669)
private val SettingsEmeraldDark = Color(0xFF064E3B)

@Composable
fun TechnicianSettingsScreen(
    technicianName: String,
    manualForceSyncEnabled: Boolean,
    pendingOfflineSyncCount: Int,
    isManualSyncing: Boolean,
    lastOfflineSyncMessage: String?,
    autoPushNotificationsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    recentAlerts: List<RepairAlertItem>,
    syncHistoryCount: Int = 0,
    latestSyncHistoryItem: SyncHistoryItem? = null,
    onToggleManualOfflineSync: (Boolean) -> Unit,
    onForceSyncNow: () -> Unit,
    onToggleAutoPushNotifications: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenSyncHistory: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tech_settings_menu"),
        containerColor = Color(0xFFF1F5F9),
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(SettingsHeaderStart, SettingsHeaderEnd)))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tech_settings_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to technician jobs",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Technician Settings",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = technicianName.ifBlank { "Doorstep Technician" } + " • Sync & Alerts",
                            color = Color(0xFFA7F3D0),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Manual Offline Synchronization Toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(
                    1.dp,
                    if (pendingOfflineSyncCount > 0) Color(0xFFFCD34D) else Color(0xFFE2E8F0)
                ),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tech_settings_offline_sync_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        if (pendingOfflineSyncCount > 0) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (pendingOfflineSyncCount > 0) Icons.Default.CloudSync else Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = if (pendingOfflineSyncCount > 0) Color(0xFFB45309) else SettingsEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Firestore Offline Sync",
                                    color = BrandDarkNavy,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Room offline queue & manual push",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (pendingOfflineSyncCount > 0) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                            modifier = Modifier.testTag("tech_setting_pending_count")
                        ) {
                            Text(
                                text = if (pendingOfflineSyncCount > 0) {
                                    "$pendingOfflineSyncCount Pending"
                                } else {
                                    "All Synced"
                                },
                                color = if (pendingOfflineSyncCount > 0) Color(0xFF92400E) else SettingsEmeraldDark,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Force Sync Pending Updates",
                                color = BrandDarkNavy,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manually push queued offline job stages, notes, proof photos, and payment updates to Firestore.",
                                color = Color(0xFF475569),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }

                        Switch(
                            checked = manualForceSyncEnabled,
                            onCheckedChange = onToggleManualOfflineSync,
                            enabled = !isManualSyncing,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SettingsEmerald,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_setting_force_sync_toggle")
                        )
                    }

                    if (isManualSyncing || lastOfflineSyncMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val isErrorState = lastOfflineSyncMessage?.contains("Offline", ignoreCase = true) == true ||
                            lastOfflineSyncMessage?.contains("unavailable", ignoreCase = true) == true ||
                            lastOfflineSyncMessage?.contains("failed", ignoreCase = true) == true ||
                            lastOfflineSyncMessage?.contains("Sign in", ignoreCase = true) == true
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isManualSyncing -> Color(0xFFEFF6FF)
                                isErrorState -> Color(0xFFFFFBEB)
                                else -> Color(0xFFECFDF5)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isManualSyncing -> Color(0xFFBFDBFE)
                                    isErrorState -> Color(0xFFFCD34D)
                                    else -> Color(0xFF6EE7B7)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tech_setting_sync_status")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isManualSyncing) {
                                    CircularProgressIndicator(
                                        color = SettingsEmerald,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isErrorState) Icons.Default.WarningAmber else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isErrorState) Color(0xFFB45309) else SettingsEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isManualSyncing) {
                                        "Pushing $pendingOfflineSyncCount pending offline update(s) to Firestore..."
                                    } else {
                                        lastOfflineSyncMessage.orEmpty()
                                    },
                                    color = if (isErrorState) Color(0xFF92400E) else SettingsEmeraldDark,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (pendingOfflineSyncCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onForceSyncNow,
                            enabled = !isManualSyncing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SettingsHeaderStart,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("tech_force_sync_now_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sync $pendingOfflineSyncCount Pending Update(s) Now",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        onClick = onOpenSyncHistory,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("tech_open_sync_history_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = SettingsEmeraldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "View Sync History ($syncHistoryCount)",
                                        color = BrandDarkNavy,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = latestSyncHistoryItem?.let {
                                            "Latest: ${it.status.label} • ${it.triggerSource}"
                                        } ?: "Inspect timestamps & success/failure logs",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open sync history",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Card 2: Automatic Push Notifications Feature
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tech_settings_notifications_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        if (autoPushNotificationsEnabled) Color(0xFFECFDF5) else Color(0xFFF1F5F9),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (autoPushNotificationsEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (autoPushNotificationsEnabled) SettingsEmerald else Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Automatic Push Notifications",
                                    color = BrandDarkNavy,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Instant dispatch, job update & sync alerts",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (autoPushNotificationsEnabled) Color(0xFFECFDF5) else Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = if (autoPushNotificationsEnabled) "Active" else "Muted",
                                color = if (autoPushNotificationsEnabled) SettingsEmeraldDark else Color(0xFF475569),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Push Alerts Automatically",
                                color = BrandDarkNavy,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Automatically push notifications for new assignments, booking status changes, and completed offline syncs.",
                                color = Color(0xFF475569),
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }

                        Switch(
                            checked = autoPushNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                onToggleAutoPushNotifications(enabled)
                                if (enabled && !hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SettingsEmerald,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_setting_auto_notifications_toggle")
                        )
                    }

                    if (!hasNotificationPermission) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Allow OS notification permission for system tray alerts.",
                                    color = Color(0xFF78350F),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFB45309),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("tech_settings_request_notif_perm_btn")
                                ) {
                                    Text("Allow", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (recentAlerts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recent Dispatched Alerts (${recentAlerts.size})",
                            color = BrandDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recentAlerts.take(3).forEach { alert ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = alert.title,
                                            color = BrandDarkNavy,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = alert.message,
                                            color = Color(0xFF475569),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
