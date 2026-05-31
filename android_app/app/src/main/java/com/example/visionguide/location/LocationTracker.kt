package com.example.visionguide.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import java.util.Locale

class LocationTracker(
    private val context: Context,
    private val onLocationText: (String) -> Unit,
    private val onCoordinates: (Double, Double) -> Unit
) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        10000L
    ).setMinUpdateIntervalMillis(5000L).build()

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return

            onCoordinates(location.latitude, location.longitude)

            try {
                val geocoder = Geocoder(context, Locale("es", "ES"))
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)

                if (!addresses.isNullOrEmpty()) {
                    val a = addresses[0]
                    val text = buildString {
                        if (!a.thoroughfare.isNullOrBlank()) append(a.thoroughfare)
                        if (!a.subLocality.isNullOrBlank()) {
                            if (isNotBlank()) append(", ")
                            append(a.subLocality)
                        }
                        if (!a.locality.isNullOrBlank()) {
                            if (isNotBlank()) append(", ")
                            append(a.locality)
                        }
                    }

                    onLocationText(
                        if (text.isNotBlank()) text
                        else "Latitud ${location.latitude}, longitud ${location.longitude}"
                    )
                } else {
                    onLocationText("Latitud ${location.latitude}, longitud ${location.longitude}")
                }
            } catch (_: Exception) {
                onLocationText("Latitud ${location.latitude}, longitud ${location.longitude}")
            }
        }
    }

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasPermission()) return
        fusedClient.requestLocationUpdates(locationRequest, callback, Looper.getMainLooper())
    }

    fun stop() {
        fusedClient.removeLocationUpdates(callback)
    }
}