package com.example.timerboxing.presentation.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

enum class NotificationPermissionState {
    Granted,
    NotRequested,
    RequestAgain,
    Denied,
}

data class NotificationPermissionController(
    val state: NotificationPermissionState,
    val requestPermission: () -> Unit,
    val openSettings: () -> Unit,
)

@Composable
fun rememberNotificationPermissionController(context: Context): NotificationPermissionController {
    var permissionState by remember(context) {
        mutableStateOf(context.notificationPermissionState())
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionRequest = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        permissionState = if (isGranted) {
            NotificationPermissionState.Granted
        } else {
            context.notificationPermissionState()
        }
    }

    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = context.notificationPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return NotificationPermissionController(
        state = permissionState,
        requestPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                permissionState != NotificationPermissionState.Denied
            ) {
                context.recordNotificationPermissionRequest()
                permissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        openSettings = context::openNotificationSettings,
    )
}

private fun Context.notificationPermissionState(): NotificationPermissionState {
    val isGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    return notificationPermissionState(
        isRuntimePermissionRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        isPermissionGranted = isGranted,
        requestCount = notificationPermissionRequestCount(),
    )
}

internal fun notificationPermissionState(
    isRuntimePermissionRequired: Boolean,
    isPermissionGranted: Boolean,
    requestCount: Int,
): NotificationPermissionState = when {
    !isRuntimePermissionRequired || isPermissionGranted -> NotificationPermissionState.Granted
    requestCount <= 0 -> NotificationPermissionState.NotRequested
    requestCount == 1 -> NotificationPermissionState.RequestAgain
    else -> NotificationPermissionState.Denied
}

private fun Context.recordNotificationPermissionRequest() {
    val nextRequestCount = (notificationPermissionRequestCount() + 1)
        .coerceAtMost(MAX_PERMISSION_REQUESTS)
    notificationPermissionPreferences()
        .edit()
        .putInt(PERMISSION_REQUEST_COUNT_KEY, nextRequestCount)
        .remove(LEGACY_PERMISSION_REQUESTED_KEY)
        .apply()
}

private fun Context.notificationPermissionRequestCount(): Int {
    val preferences = notificationPermissionPreferences()
    return if (preferences.contains(PERMISSION_REQUEST_COUNT_KEY)) {
        preferences.getInt(PERMISSION_REQUEST_COUNT_KEY, 0)
    } else if (preferences.getBoolean(LEGACY_PERMISSION_REQUESTED_KEY, false)) {
        1
    } else {
        0
    }
}

private fun Context.notificationPermissionPreferences() =
    getSharedPreferences(PERMISSION_PREFERENCES, Context.MODE_PRIVATE)

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}

private const val PERMISSION_PREFERENCES = "notification_permission"
private const val PERMISSION_REQUEST_COUNT_KEY = "request_count"
private const val LEGACY_PERMISSION_REQUESTED_KEY = "requested"
private const val MAX_PERMISSION_REQUESTS = 2
