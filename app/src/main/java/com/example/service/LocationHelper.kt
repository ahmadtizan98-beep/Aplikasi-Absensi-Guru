package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToInt

data class UserLocationInfo(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val distanceToSchoolMeters: Double,
    val isWithinRadius: Boolean,
    val isMockLocation: Boolean,
    val statusText: String,
    val addressEstimate: String
)

class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun getLocationFlow(targetLat: Double, targetLng: Double, allowedRadius: Int): Flow<UserLocationInfo> = callbackFlow {
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    val info = processLocation(location, targetLat, targetLng, allowedRadius)
                    trySend(info)
                }
            }
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateIntervalMillis(1500L)
            .build()

        // Fetch last known first for instantaneous UI update
        fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
            if (lastLoc != null) {
                trySend(processLocation(lastLoc, targetLat, targetLng, allowedRadius))
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        } catch (e: Exception) {
            // Fallback to Android LocationManager if Google Play Services fails
            fallbackToLocationManager(targetLat, targetLng, allowedRadius) { info ->
                trySend(info)
            }
        }

        awaitClose {
            try {
                fusedLocationClient.removeLocationUpdates(locationCallback)
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    private fun fallbackToLocationManager(
        targetLat: Double,
        targetLng: Double,
        allowedRadius: Int,
        onLocation: (UserLocationInfo) -> Unit
    ) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val gpsLoc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val netLoc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val best = gpsLoc ?: netLoc
        if (best != null) {
            onLocation(processLocation(best, targetLat, targetLng, allowedRadius))
        }
    }

    fun processLocation(
        location: Location,
        targetLat: Double,
        targetLng: Double,
        allowedRadius: Int
    ): UserLocationInfo {
        val results = FloatArray(1)
        Location.distanceBetween(
            location.latitude,
            location.longitude,
            targetLat,
            targetLng,
            results
        )
        val distance = results[0].toDouble()
        val isWithin = distance <= allowedRadius

        // Anti-mock location check (Anti titip absen / Fake GPS)
        val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }

        val statusText = when {
            isMock -> "Terdeteksi Mock GPS / Fake Location! Absensi ditolak."
            isWithin -> "Valid: Berada di area SMP IT Al-Hidayah (${distance.roundToInt()}m dari titik pusat)"
            else -> "Di luar area sekolah (${distance.roundToInt()}m, maks ${allowedRadius}m)"
        }

        val addressEstimate = if (isWithin) {
            "Komplek SMP IT Al-Hidayah Mancak, Banten"
        } else {
            "Sekitar Kec. Mancak / Serang (${String.format("%.4f", location.latitude)}, ${String.format("%.4f", location.longitude)})"
        }

        return UserLocationInfo(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            distanceToSchoolMeters = distance,
            isWithinRadius = isWithin && !isMock,
            isMockLocation = isMock,
            statusText = statusText,
            addressEstimate = addressEstimate
        )
    }

    companion object {
        fun calculateDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val results = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, results)
            return results[0].toDouble()
        }
    }
}
