package com.example.timerboxing.presentation.permission

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationPermissionTest {
    @Test
    fun permissionIsGrantedWhenRuntimePermissionIsNotRequired() {
        val state = notificationPermissionState(
            isRuntimePermissionRequired = false,
            isPermissionGranted = false,
            requestCount = 0,
        )

        assertEquals(NotificationPermissionState.Granted, state)
    }

    @Test
    fun permissionIsGrantedWhenAndroidReportsItGranted() {
        val state = notificationPermissionState(
            isRuntimePermissionRequired = true,
            isPermissionGranted = true,
            requestCount = 2,
        )

        assertEquals(NotificationPermissionState.Granted, state)
    }

    @Test
    fun permissionIsNotRequestedBeforeTheFirstPrompt() {
        val state = notificationPermissionState(
            isRuntimePermissionRequired = true,
            isPermissionGranted = false,
            requestCount = 0,
        )

        assertEquals(NotificationPermissionState.NotRequested, state)
    }

    @Test
    fun permissionCanBeRequestedAgainAfterTheFirstDenial() {
        val state = notificationPermissionState(
            isRuntimePermissionRequired = true,
            isPermissionGranted = false,
            requestCount = 1,
        )

        assertEquals(NotificationPermissionState.RequestAgain, state)
    }

    @Test
    fun permissionIsDeniedAfterTheSecondUnsuccessfulRequest() {
        val state = notificationPermissionState(
            isRuntimePermissionRequired = true,
            isPermissionGranted = false,
            requestCount = 2,
        )

        assertEquals(NotificationPermissionState.Denied, state)
    }
}
