package com.example.util

import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Holds app-module specific configuration resolved statically from each standalone APK's R.string
 * and package metadata so :core never hardcodes Firebase IDs or cross-APK Activity classes.
 */
object RepairRuntimeConfig {
    const val CUSTOMER_APP_PACKAGE = "com.aistudio.repairdekho.nvkxyz"
    const val ADMIN_APP_PACKAGE = "com.aistudio.repairdekho.admin.nvkxyz"
    const val TECH_APP_PACKAGE = "com.aistudio.repairdekho.tech.nvkxyz"

    @Volatile
    var firestoreDatabaseId: String = ""
        private set

    @Volatile
    var webClientId: String = ""
        private set

    @Volatile
    var notificationTargetActivity: Class<*>? = null
        private set

    fun configure(
        databaseId: String,
        defaultWebClientId: String,
        targetActivityClass: Class<*>? = null
    ) {
        if (databaseId.isNotBlank()) {
            firestoreDatabaseId = databaseId.trim()
        }
        if (defaultWebClientId.isNotBlank()) {
            webClientId = defaultWebClientId.trim()
        }
        if (targetActivityClass != null) {
            notificationTargetActivity = targetActivityClass
        }
    }

    fun launchCustomerApp(context: Context): Boolean {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(CUSTOMER_APP_PACKAGE)
            ?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
        return if (launchIntent != null) {
            context.startActivity(launchIntent)
            true
        } else {
            Toast.makeText(
                context,
                "RepairDekho Customer app is not installed on this device.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }
}
