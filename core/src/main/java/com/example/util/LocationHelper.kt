package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocationResult(
    val hasPermission: Boolean,
    val isLocationEnabled: Boolean,
    val pincode: String = "",
    val fullAddress: String = "",
    val city: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isAddressResolved: Boolean = false
)

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationProviderEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    /**
     * Uses Google Play Services Fused Location Provider to get high accuracy or last known device location.
     * Safely falls back to Android LocationManager if Google Play Services fails or is unavailable.
     */
    @SuppressLint("MissingPermission")
    suspend fun getFusedLocation(context: Context): Location? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) return@withContext null

        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val fusedLocation = suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }

                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            if (cont.isActive) cont.resume(loc)
                        } else {
                            fusedClient.lastLocation
                                .addOnSuccessListener { last ->
                                    if (cont.isActive) cont.resume(last)
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(null)
                                }
                        }
                    }
                    .addOnFailureListener {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
            }

            if (fusedLocation != null) return@withContext fusedLocation
        } catch (_: Throwable) {
            // Fallback to LocationManager if FusedLocationProviderClient throws
        }

        // LocationManager fallback
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    val gpsLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    if (gpsLoc != null) return@withContext gpsLoc
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    val netLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    if (netLoc != null) return@withContext netLoc
                }
            }
        } catch (_: Throwable) {
            // Ignore
        }

        return@withContext null
    }

    /**
     * Detects user location via Fused Location Provider and reverse geocodes the 6-digit Pincode and Address.
     * Never fabricates a fake serviceable pincode if GPS or Geocoder fails.
     */
    @Suppress("DEPRECATION")
    suspend fun detectLocationSilently(context: Context): DetectedLocationResult = withContext(Dispatchers.IO) {
        val hasPerm = hasLocationPermission(context)
        val isEnabled = isLocationProviderEnabled(context)

        if (!hasPerm || !isEnabled) {
            return@withContext DetectedLocationResult(
                hasPermission = hasPerm,
                isLocationEnabled = isEnabled
            )
        }

        val location = getFusedLocation(context)

        if (location != null) {
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    val address = addresses?.firstOrNull()

                    if (address != null) {
                        val rawPostal = address.postalCode?.trim().orEmpty()
                        val normalizedPostal = rawPostal.filter { it.isDigit() }
                            .takeIf { it.length == 6 } ?: rawPostal
                        val locality = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                        val line = address.getAddressLine(0)
                            ?: listOf(locality, normalizedPostal).filter { it.isNotBlank() }.joinToString(" ")

                        return@withContext DetectedLocationResult(
                            hasPermission = true,
                            isLocationEnabled = true,
                            pincode = normalizedPostal,
                            fullAddress = line,
                            city = locality,
                            latitude = location.latitude,
                            longitude = location.longitude,
                            isAddressResolved = normalizedPostal.isNotBlank() || line.isNotBlank()
                        )
                    }
                }
            } catch (_: Exception) {
                // Reverse geocoding unavailable; return coordinates without spoofing a serviceable pincode
            }

            return@withContext DetectedLocationResult(
                hasPermission = true,
                isLocationEnabled = true,
                pincode = "",
                fullAddress = "",
                city = "",
                latitude = location.latitude,
                longitude = location.longitude,
                isAddressResolved = false
            )
        }

        // Location enabled and granted, but no fix acquired yet
        return@withContext DetectedLocationResult(
            hasPermission = true,
            isLocationEnabled = true,
            pincode = "",
            fullAddress = "",
            city = "",
            isAddressResolved = false
        )
    }
}
