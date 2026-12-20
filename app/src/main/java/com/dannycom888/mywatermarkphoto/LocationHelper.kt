package com.dannycom888.mywatermarkphoto

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle

/**
 * Offline location via the system LocationManager (GPS + network provider).
 * No Play services, no network calls from the app itself.
 */
class LocationHelper(context: Context) {
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var listener: LocationListener? = null

    var onFix: ((Location) -> Unit)? = null

    @SuppressLint("MissingPermission")
    fun lastKnown(): Location? {
        val gps = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        val net = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        return listOfNotNull(gps, net).maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (listener != null) return
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onFix?.invoke(location)
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        listener = l
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            runCatching {
                if (lm.isProviderEnabled(provider)) {
                    lm.requestLocationUpdates(provider, 3_000L, 5f, l)
                }
            }
        }
        lastKnown()?.let { onFix?.invoke(it) }
    }

    fun stop() {
        listener?.let { runCatching { lm.removeUpdates(it) } }
        listener = null
    }
}
