package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.core.R

data class RepairAlertItem(
    val id: String,
    val bookingId: String,
    val title: String,
    val message: String,
    val audience: String, // "CUSTOMER" or "TECHNICIAN"
    val timestampMillis: Long = System.currentTimeMillis()
)

interface RepairNotificationDispatcher {
    fun notifyCustomerBookingUpdate(bookingId: String, title: String, message: String)
    fun notifyTechnicianDispatch(bookingId: String, title: String, message: String)
    fun notifyAdminBookingAlert(bookingId: String, title: String, message: String) = Unit
}

object NoOpRepairNotificationDispatcher : RepairNotificationDispatcher {
    override fun notifyCustomerBookingUpdate(bookingId: String, title: String, message: String) = Unit
    override fun notifyTechnicianDispatch(bookingId: String, title: String, message: String) = Unit
    override fun notifyAdminBookingAlert(bookingId: String, title: String, message: String) = Unit
}

class AndroidRepairNotificationDispatcher(
    context: Context,
    private val targetActivityClass: Class<*>? = RepairRuntimeConfig.notificationTargetActivity
) : RepairNotificationDispatcher {

    private val appContext = context.applicationContext

    init {
        ensureChannelsCreated()
    }

    private fun buildTargetIntent(bookingId: String): Intent? {
        val baseIntent = if (targetActivityClass != null) {
            Intent(appContext, targetActivityClass)
        } else {
            appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        } ?: return null
        return baseIntent.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_BOOKING_ID, bookingId)
        }
    }

    private fun ensureChannelsCreated() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val bookingChannel = NotificationChannel(
                CHANNEL_BOOKING_UPDATES,
                "Booking & Repair Status",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live updates when a technician is assigned, departs, or completes your repair."
            }

            val dispatchChannel = NotificationChannel(
                CHANNEL_TECHNICIAN_DISPATCH,
                "Technician Job Dispatch",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant alerts for field technicians when a new doorstep repair job is assigned."
            }

            val adminChannel = NotificationChannel(
                CHANNEL_ADMIN_ALERTS,
                "Admin Dispatch Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Operational alerts for RepairDekho HQ administrators on new bookings and status changes."
            }

            manager.createNotificationChannel(bookingChannel)
            manager.createNotificationChannel(dispatchChannel)
            manager.createNotificationChannel(adminChannel)
        }
    }

    override fun notifyCustomerBookingUpdate(bookingId: String, title: String, message: String) {
        val intent = buildTargetIntent(bookingId) ?: return
        postNotification(
            channelId = CHANNEL_BOOKING_UPDATES,
            notificationId = (bookingId.hashCode() and 0x7FFFFFFF),
            title = title,
            message = message,
            targetIntent = intent
        )
    }

    override fun notifyTechnicianDispatch(bookingId: String, title: String, message: String) {
        val intent = buildTargetIntent(bookingId) ?: return
        postNotification(
            channelId = CHANNEL_TECHNICIAN_DISPATCH,
            notificationId = ((bookingId + "_tech").hashCode() and 0x7FFFFFFF),
            title = title,
            message = message,
            targetIntent = intent
        )
    }

    override fun notifyAdminBookingAlert(bookingId: String, title: String, message: String) {
        val intent = buildTargetIntent(bookingId) ?: return
        postNotification(
            channelId = CHANNEL_ADMIN_ALERTS,
            notificationId = ((bookingId + "_admin").hashCode() and 0x7FFFFFFF),
            title = title,
            message = message,
            targetIntent = intent
        )
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        targetIntent: Intent
    ) {
        if (!hasNotificationPermission(appContext)) {
            Log.i(TAG, "Skipping OS notification ($title): POST_NOTIFICATIONS not granted.")
            return
        }
        ensureChannelsCreated()
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_notification_repair)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission rejected by OS: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Unable to post notification: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "RepairNotifications"
        const val CHANNEL_BOOKING_UPDATES = "booking_updates"
        const val CHANNEL_TECHNICIAN_DISPATCH = "technician_dispatch"
        const val CHANNEL_ADMIN_ALERTS = "admin_alerts"
        const val EXTRA_BOOKING_ID = "extra_booking_id"

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
    }
}
