package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.local.entity.MobileRepairOrderEntity
import com.example.data.local.entity.MobileRepairOrderWithHistory
import com.example.data.local.entity.RepairOrderStatusHistoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for managing user mobile repair orders and tracking status state changes in Room.
 */
@Dao
interface MobileRepairOrderDao {

    @Query("SELECT * FROM mobile_repair_orders ORDER BY createdAtMillis DESC")
    fun getAllOrders(): Flow<List<MobileRepairOrderEntity>>

    @Transaction
    @Query("SELECT * FROM mobile_repair_orders ORDER BY createdAtMillis DESC")
    fun observeOrdersWithStatusHistory(): Flow<List<MobileRepairOrderWithHistory>>

    @Transaction
    @Query("SELECT * FROM mobile_repair_orders WHERE orderId = :orderId LIMIT 1")
    fun observeOrderWithHistory(orderId: String): Flow<MobileRepairOrderWithHistory?>

    @Query("SELECT * FROM mobile_repair_orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getOrderByIdSync(orderId: String): MobileRepairOrderEntity?

    @Query("SELECT * FROM mobile_repair_orders WHERE bookingId = :bookingId LIMIT 1")
    suspend fun getOrderByBookingIdSync(bookingId: String): MobileRepairOrderEntity?

    @Query("SELECT * FROM repair_order_status_history WHERE orderId = :orderId ORDER BY changedAtMillis ASC, id ASC")
    fun getStatusHistoryForOrder(orderId: String): Flow<List<RepairOrderStatusHistoryEntity>>

    @Query("SELECT * FROM repair_order_status_history ORDER BY changedAtMillis DESC, id DESC")
    fun getAllStatusHistory(): Flow<List<RepairOrderStatusHistoryEntity>>

    @Query("SELECT COUNT(*) FROM mobile_repair_orders")
    suspend fun getOrderCount(): Int

    @Query("SELECT COUNT(*) FROM repair_order_status_history WHERE orderId = :orderId")
    suspend fun getStatusHistoryCountForOrder(orderId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: MobileRepairOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusHistory(event: RepairOrderStatusHistoryEntity)

    @Query("UPDATE mobile_repair_orders SET status = :newStatus, updatedAtMillis = :updatedAtMillis WHERE orderId = :orderId")
    suspend fun updateOrderStatus(orderId: String, newStatus: String, updatedAtMillis: Long)

    @Transaction
    suspend fun createOrderWithInitialStatus(
        order: MobileRepairOrderEntity,
        initialNote: String = "Repair booking submitted by user",
        updatedBy: String = "Customer"
    ) {
        insertOrder(order)
        insertStatusHistory(
            RepairOrderStatusHistoryEntity(
                orderId = order.orderId,
                previousStatus = "",
                newStatus = order.status,
                statusNote = initialNote,
                updatedBy = updatedBy,
                changedAtMillis = order.createdAtMillis
            )
        )
    }

    @Transaction
    suspend fun recordStatusTransition(
        orderId: String,
        newStatus: String,
        statusNote: String = "",
        updatedBy: String = "System",
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val existing = getOrderByIdSync(orderId) ?: return
        if (existing.status.equals(newStatus, ignoreCase = true) && statusNote.isBlank()) {
            return
        }
        updateOrderStatus(
            orderId = orderId,
            newStatus = newStatus,
            updatedAtMillis = timestampMillis
        )
        insertStatusHistory(
            RepairOrderStatusHistoryEntity(
                orderId = orderId,
                previousStatus = existing.status,
                newStatus = newStatus,
                statusNote = statusNote.ifBlank { "Status updated from ${existing.status} to $newStatus" },
                updatedBy = updatedBy,
                changedAtMillis = timestampMillis
            )
        )
    }

    @Query("SELECT * FROM repair_order_status_history WHERE orderId = :orderId ORDER BY changedAtMillis ASC, id ASC")
    suspend fun getStatusHistoryForOrderSync(orderId: String): List<RepairOrderStatusHistoryEntity>

    @Query("DELETE FROM repair_order_status_history WHERE orderId = :orderId AND updatedBy = 'Cloud Sync'")
    suspend fun deleteCloudSyncPlaceholderHistory(orderId: String)

    @Transaction
    suspend fun mergeRemoteStatusHistory(
        orderId: String,
        remoteEvents: List<RepairOrderStatusHistoryEntity>
    ) {
        if (remoteEvents.isEmpty()) return
        deleteCloudSyncPlaceholderHistory(orderId)
        val existing = getStatusHistoryForOrderSync(orderId).toMutableList()
        remoteEvents.sortedBy { it.changedAtMillis }.forEach { remote ->
            val duplicate = existing.any { local ->
                local.newStatus.equals(remote.newStatus, ignoreCase = true) && (
                    local.changedAtMillis == remote.changedAtMillis ||
                        kotlin.math.abs(local.changedAtMillis - remote.changedAtMillis) <= 2_000L
                    )
            }
            if (!duplicate) {
                val entry = remote.copy(id = 0L, orderId = orderId)
                insertStatusHistory(entry)
                existing.add(entry)
            }
        }
    }

    @Query("DELETE FROM repair_order_status_history WHERE orderId = :orderId")
    suspend fun deleteHistoryForOrder(orderId: String)

    @Query("DELETE FROM mobile_repair_orders WHERE orderId = :orderId")
    suspend fun deleteOrderById(orderId: String)

    @Query("DELETE FROM repair_order_status_history")
    suspend fun clearAllStatusHistory()

    @Query("DELETE FROM mobile_repair_orders")
    suspend fun clearAllOrders()
}
