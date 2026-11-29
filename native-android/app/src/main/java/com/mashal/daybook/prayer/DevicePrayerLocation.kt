package com.mashal.daybook.prayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.TimeZone

object DevicePrayerLocation {
    fun request(context: Context, onResult: (PrayerLocation?, String?) -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            onResult(null, "Location permission is not granted.")
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            val cached = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (cached != null && System.currentTimeMillis() - cached.time <= 6 * 60 * 60 * 1000L) {
                onResult(cached.toPrayerLocation(), null)
                return
            }
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { manager.removeUpdates(this) }
                    onResult(location.toPrayerLocation(), null)
                }
                @Deprecated("Deprecated by Android")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            manager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, Looper.getMainLooper())
        } catch (_: SecurityException) {
            onResult(null, "Location permission is required.")
        } catch (_: IllegalArgumentException) {
            onResult(null, "Network location is unavailable. Choose a city manually.")
        }
    }

    private fun Location.toPrayerLocation() = PrayerLocation(
        id = "device",
        name = "My location",
        latitude = latitude,
        longitude = longitude,
        timeZone = TimeZone.getDefault().id
    )
}
