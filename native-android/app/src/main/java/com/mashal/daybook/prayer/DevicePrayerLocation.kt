package com.mashal.daybook.prayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean

object DevicePrayerLocation {
    private const val MAX_CACHED_AGE_MILLIS = 6 * 60 * 60 * 1000L
    private const val REQUEST_TIMEOUT_MILLIS = 15_000L

    fun request(context: Context, onResult: (PrayerLocation?, String?) -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            onResult(null, "Location permission is not granted.")
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            val cached = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (cached != null && System.currentTimeMillis() - cached.time in 0..MAX_CACHED_AGE_MILLIS) {
                onResult(cached.toPrayerLocation(), null)
                return
            }
            if (!manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                onResult(null, "Network location is turned off. Choose a city manually.")
                return
            }

            val handler = Handler(Looper.getMainLooper())
            val completed = AtomicBoolean(false)
            lateinit var listener: LocationListener
            fun finish(location: Location?, error: String?) {
                if (!completed.compareAndSet(false, true)) return
                handler.removeCallbacksAndMessages(listener)
                runCatching { manager.removeUpdates(listener) }
                onResult(location?.toPrayerLocation(), error)
            }
            listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    finish(location, null)
                }
                @Deprecated("Deprecated by Android")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) {
                    finish(null, "Network location became unavailable. Choose a city manually.")
                }
            }
            handler.postAtTime(
                { finish(null, "Could not determine your location. Choose a city manually.") },
                listener,
                android.os.SystemClock.uptimeMillis() + REQUEST_TIMEOUT_MILLIS
            )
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
