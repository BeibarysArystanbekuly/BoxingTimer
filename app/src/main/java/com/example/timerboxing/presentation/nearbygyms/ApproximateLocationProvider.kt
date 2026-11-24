package com.example.timerboxing.presentation.nearbygyms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.example.timerboxing.domain.model.GymLocation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class ApproximateLocationProvider(private val context: Context) {
    suspend fun currentLocation(): GymLocation {
        check(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        ) { "Allow approximate location to find nearby gyms." }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        check(LocationManagerCompat.isLocationEnabled(manager)) {
            "Location is turned off. Enable Location in system settings, then tap Retry."
        }

        val preferredProviders = listOfNotNull(
            if (Build.VERSION.SDK_INT >= 31) LocationManager.FUSED_PROVIDER else null,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        val enabledProviders = manager.getProviders(true)
        val candidateProviders = (preferredProviders + enabledProviders).distinct().filter {
            manager.isProviderEnabled(it)
        }

        if (candidateProviders.isEmpty()) {
            error("Approximate location is unavailable. Enable Location in system settings, then tap Retry.")
        }

        // 1. Try last known location first across all available providers
        for (provider in candidateProviders) {
            try {
                val lastKnown = manager.getLastKnownLocation(provider)
                if (lastKnown != null) {
                    return GymLocation(lastKnown.latitude, lastKnown.longitude)
                }
            } catch (_: SecurityException) {
                // Ignore if provider requires fine location permission that isn't granted
            }
        }

        // 2. Request current location from candidate providers
        for (provider in candidateProviders) {
            try {
                val location = withTimeoutOrNull(5_000L) {
                    suspendCancellableCoroutine { continuation ->
                        val cancellation = CancellationSignal()
                        continuation.invokeOnCancellation { cancellation.cancel() }
                        LocationManagerCompat.getCurrentLocation(
                            manager, provider, cancellation, ContextCompat.getMainExecutor(context)
                        ) { location ->
                            continuation.resume(location?.let { GymLocation(it.latitude, it.longitude) })
                        }
                    }
                }
                if (location != null) {
                    return location
                }
            } catch (_: SecurityException) {
                // Ignore security exceptions for specific providers
            }
        }

        // 3. Fallback: check last known location again in case a provider updated it
        for (provider in candidateProviders) {
            try {
                val lastKnown = manager.getLastKnownLocation(provider)
                if (lastKnown != null) {
                    return GymLocation(lastKnown.latitude, lastKnown.longitude)
                }
            } catch (_: SecurityException) {
            }
        }

        error("Could not get your location. Make sure Location is enabled (or set a location in emulator Extended Controls) and tap Retry.")
    }
}
