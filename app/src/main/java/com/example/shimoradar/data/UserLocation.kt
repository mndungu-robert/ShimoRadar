package com.example.shimoradar.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.util.Locale

/** The phone's last known position. Screens read [current] and update automatically. */
object UserLocation {
    var current by mutableStateOf<Location?>(null)
        private set

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun refresh(context: Context) {
        if (!hasPermission(context)) return
        fetchLocation(context) { location -> if (location != null) current = location }
    }
}

/** Straight-line distance in metres from the user to the report, or null if either is unknown. */
fun distanceMeters(report: RoadReport): Float? {
    val here = UserLocation.current ?: return null
    val lat = report.latitude ?: return null
    val lng = report.longitude ?: return null
    val result = FloatArray(1)
    Location.distanceBetween(here.latitude, here.longitude, lat, lng, result)
    return result[0]
}

fun distanceText(report: RoadReport): String? {
    val metres = distanceMeters(report) ?: return null
    return if (metres < 1000f) {
        "${(metres / 10).toInt() * 10} m"
    } else {
        String.format(Locale.getDefault(), "%.1f km", metres / 1000f)
    }
}
