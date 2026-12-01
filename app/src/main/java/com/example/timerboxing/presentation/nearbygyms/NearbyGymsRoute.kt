package com.example.timerboxing.presentation.nearbygyms

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.example.timerboxing.presentation.analytics.TrackScreenView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NearbyGymsRoute(onBack: () -> Unit, model: NearbyGymsViewModel = koinViewModel()) {
    TrackScreenView("nearby_gyms")
    val context = LocalContext.current
    val application = context.applicationContext
    val activity = remember(context) {
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
    }
    val preferences = remember(application) {
        application.getSharedPreferences("gym_location_permission", android.content.Context.MODE_PRIVATE)
    }
    val permission = Manifest.permission.ACCESS_COARSE_LOCATION
    fun isGranted() = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    fun isBlocked() = !isGranted() && preferences.getBoolean("requested", false) &&
        activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    var granted by remember { mutableStateOf(isGranted()) }
    var blocked by remember { mutableStateOf(isBlocked()) }
    var requestInFlight by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        requestInFlight = false
        granted = allowed
        blocked = isBlocked()
        if (allowed) model.onRetry() else model.onPermissionLost()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, model) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !requestInFlight) {
                val wasGranted = granted
                granted = isGranted()
                blocked = isBlocked()
                if (!granted) model.onPermissionLost()
                else if (!wasGranted) model.onRetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val state by model.uiState.collectAsStateWithLifecycle()
    fun open(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app is available to open this link.", Toast.LENGTH_SHORT).show()
        }
    }
    NearbyGymsScreen(
        state = state,
        permissionGranted = granted,
        permissionBlocked = blocked,
        requestInFlight = requestInFlight,
        onBack = onBack,
        onSearch = {
            if (isGranted()) {
                granted = true
                model.onRetry()
            } else if (isBlocked()) {
                blocked = true
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)))
            } else {
                preferences.edit { putBoolean("requested", true) }
                requestInFlight = true
                launcher.launch(permission)
            }
        },
        onLocationSettings = { open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        onOpenGym = { gym ->
            val position = "${gym.location.latitude},${gym.location.longitude}"
            open(Intent(Intent.ACTION_VIEW, "https://www.google.com/maps/search/?api=1&query=$position".toUri()))
        },
        onAttribution = { open(Intent(Intent.ACTION_VIEW, "https://www.openstreetmap.org/copyright".toUri())) },
    )
}
