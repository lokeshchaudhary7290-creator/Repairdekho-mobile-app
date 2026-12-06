package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SyncAttemptStatus
import com.example.data.model.SyncHistoryItem
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HistoryHeaderStart = Color(0xFF062C24)
private val HistoryHeaderEnd = Color(0xFF0F172A)
private val HistoryEmerald = Color(0xFF059669)
private val HistoryEmeraldDark = Color(0xFF064E3B)

@Composable
fun TechnicianSyncHistoryScreen(
    technicianName: String,
    syncHistory: List<SyncHistoryItem>,
    pendingOfflineSyncCount: Int,
    isManualSyncing: Boolean,
    onTriggerSyncNow: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    var selectedStatusName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedStatus = remember(selectedStatusName) {
        selectedStatusName?.let { SyncAttemptStatus.fromName(it) }
    }
    val filteredHistory = remember(syncHistory, selectedStatus) {
        if (selectedStatus == null) syncHistory
        else syncHistory.filter { it.status == selectedStatus }
    }

    val totalCount = syncHistory.size
    val successCount = remember(syncHistory) { syncHistory.count { it.status == SyncAttemptStatus.SUCCESS } }
    val failedCount = remember(syncHistory) { syncHistory.count { it.status == SyncAttemptStatus.FAILED } }
    val partialCount = remember(syncHistory) { syncHistory.count { it.status == SyncAttemptStatus.PARTIAL } }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tech_sync_history_screen"),
        containerColor = Color(0xFFF1F5F9),
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(HistoryHeaderStart, HistoryHeaderEnd)))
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
                            .testTag("tech_sync_history_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to technician settings",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Sync History",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${technicianName.ifBlank { "Doorstep Technician" }} • $totalCount logged attempt(s)",
                            color = Color(0xFFA7F3D0),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (syncHistory.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_sync_history_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear sync history",
                                tint = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("tech_sync_history_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SyncHistorySummaryCard(
                    totalCount = totalCount,
                    successCount = successCount,
                    failedOrPartialCount = failedCount + partialCount,
                    pendingOfflineSyncCount = pendingOfflineSyncCount,
                    isManualSyncing = isManualSyncing,
                    onTriggerSyncNow = onTriggerSyncNow
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatusName = null },
                            label = {
                                Text(
                                    text = "All ($totalCount)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HistoryHeaderStart,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("tech_sync_history_filter_all")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStatus == SyncAttemptStatus.SUCCESS,
                            onClick = {
                                selectedStatusName = if (selectedStatus == SyncAttemptStatus.SUCCESS) null else SyncAttemptStatus.SUCCESS.name
                            },
                            label = {
                                Text(
                                    text = "Synced ($successCount)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HistoryEmerald,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("tech_sync_history_filter_success")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStatus == SyncAttemptStatus.PARTIAL,
                            onClick = {
                                selectedStatusName = if (selectedStatus == SyncAttemptStatus.PARTIAL) null else SyncAttemptStatus.PARTIAL.name
                            },
                            label = {
                                Text(
                                    text = "Partial ($partialCount)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFD97706),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("tech_sync_history_filter_partial")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedStatus == SyncAttemptStatus.FAILED,
                            onClick = {
                                selectedStatusName = if (selectedStatus == SyncAttemptStatus.FAILED) null else SyncAttemptStatus.FAILED.name
                            },
                            label = {
                                Text(
                                    text = "Failed ($failedCount)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandRed,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("tech_sync_history_filter_failed")
                        )
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tech_sync_history_empty")
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(Color(0xFFF1F5F9), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = HistoryEmerald,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (syncHistory.isEmpty()) {
                                    "No Sync Attempts Logged Yet"
                                } else {
                                    "No ${selectedStatus?.label.orEmpty()} Logs Found"
                                },
                                color = BrandDarkNavy,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (syncHistory.isEmpty()) {
                                    "Every manual or automatic push of pending offline job updates to Firestore will be recorded here with its timestamp and outcome."
                                } else {
                                    "Try switching back to All to inspect other synchronization attempts."
                                },
                                color = Color(0xFF64748B),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredHistory,
                    key = { "${it.id}_${it.timestampMillis}" }
                ) { item ->
                    SyncHistoryEntryCard(item = item)
                }
            }
        }
    }
}

@Composable
private fun SyncHistorySummaryCard(
    totalCount: Int,
    successCount: Int,
    failedOrPartialCount: Int,
    pendingOfflineSyncCount: Int,
    isManualSyncing: Boolean,
    onTriggerSyncNow: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tech_sync_history_summary_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SyncStatBox(
                    label = "Total Logs",
                    value = totalCount.toString(),
                    containerColor = Color(0xFFF8FAFC),
                    valueColor = BrandDarkNavy,
                    modifier = Modifier.weight(1f)
                )
                SyncStatBox(
                    label = "Succeeded",
                    value = successCount.toString(),
                    containerColor = Color(0xFFECFDF5),
                    valueColor = HistoryEmeraldDark,
                    modifier = Modifier.weight(1f)
                )
                SyncStatBox(
                    label = "Failed",
                    value = failedOrPartialCount.toString(),
                    containerColor = if (failedOrPartialCount > 0) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                    valueColor = if (failedOrPartialCount > 0) BrandRed else Color(0xFF475569),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = if (pendingOfflineSyncCount > 0) {
                            "$pendingOfflineSyncCount offline job update(s) queued"
                        } else {
                            "Offline queue is clean"
                        },
                        color = if (pendingOfflineSyncCount > 0) Color(0xFFB45309) else HistoryEmeraldDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap Run Sync to push queued edits & log result.",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                }

                Button(
                    onClick = onTriggerSyncNow,
                    enabled = !isManualSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HistoryHeaderStart,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tech_sync_history_trigger_sync_btn")
                ) {
                    if (isManualSyncing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isManualSyncing) "Syncing..." else "Run Sync",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncStatBox(
    label: String,
    value: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = valueColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = Color(0xFF64748B),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyncHistoryEntryCard(
    item: SyncHistoryItem
) {
    val formattedTimestamp = remember(item.timestampMillis) {
        SimpleDateFormat("dd MMM yyyy • hh:mm:ss a", Locale.getDefault())
            .format(Date(item.timestampMillis))
    }

    val (statusBg, statusFg, borderColor, statusIcon) = when (item.status) {
        SyncAttemptStatus.SUCCESS -> QuadStyle(
            Color(0xFFECFDF5),
            HistoryEmeraldDark,
            Color(0xFFA7F3D0),
            Icons.Default.CloudDone
        )
        SyncAttemptStatus.PARTIAL -> QuadStyle(
            Color(0xFFFFFBEB),
            Color(0xFF92400E),
            Color(0xFFFCD34D),
            Icons.Default.WarningAmber
        )
        SyncAttemptStatus.FAILED -> QuadStyle(
            Color(0xFFFEF2F2),
            BrandRed,
            Color(0xFFFECACA),
            Icons.Default.CloudOff
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tech_sync_history_item_${item.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                    modifier = Modifier.testTag("tech_sync_history_status_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.status.label,
                            color = statusFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = formattedTimestamp,
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("tech_sync_history_timestamp_${item.id}")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Text(
                        text = item.triggerSource,
                        color = BrandDarkNavy,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                if (item.bookingId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFEFF6FF)
                    ) {
                        Text(
                            text = "Job: ${item.bookingId}",
                            color = Color(0xFF1D4ED8),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Text(
                        text = "Attempted ${item.attemptedCount} • Synced ${item.syncedCount} • Failed ${item.failedCount}",
                        color = Color(0xFF475569),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.message,
                color = BrandDarkNavy,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private data class QuadStyle(
    val background: Color,
    val foreground: Color,
    val border: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
