package com.example.timerboxing.presentation.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal fun Throwable.toUserMessage(): String = when (this) {
    is FirebaseAuthWeakPasswordException -> reason ?: "Choose a stronger password."
    is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
    is FirebaseAuthUserCollisionException -> "This email already has an account."
    is FirebaseNetworkException -> "No connection. Try again."
    is FirebaseTooManyRequestsException -> "Too many attempts. Please try again later."
    is FirebaseAuthException -> when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" -> "Email/password sign-in is currently unavailable."
        "ERROR_USER_DISABLED" -> "This account is disabled."
        "ERROR_USER_NOT_FOUND", "ERROR_INVALID_LOGIN_CREDENTIALS" -> "Wrong email or password."
        else -> "Something went wrong. Try again."
    }
    else -> "Something went wrong. Try again."
}
