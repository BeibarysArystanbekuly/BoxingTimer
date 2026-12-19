package com.example.timerboxing.presentation.auth

import com.example.timerboxing.AppStrings
import com.example.timerboxing.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

internal fun Throwable.toUserMessage(strings: AppStrings): String = when (this) {
    is FirebaseAuthWeakPasswordException -> reason ?: strings.get(R.string.choose_a_stronger_password)
    is FirebaseAuthInvalidCredentialsException -> strings.get(R.string.wrong_email_or_password)
    is FirebaseAuthUserCollisionException -> strings.get(R.string.this_email_already_has_an_account)
    is FirebaseNetworkException -> strings.get(R.string.no_connection_try_again)
    is FirebaseTooManyRequestsException -> strings.get(R.string.too_many_attempts_please_try_again_later)
    is FirebaseAuthException -> when (errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" -> strings.get(R.string.email_password_sign_in_is_currently_unavailable)
        "ERROR_USER_DISABLED" -> strings.get(R.string.this_account_is_disabled)
        "ERROR_USER_NOT_FOUND", "ERROR_INVALID_LOGIN_CREDENTIALS" -> strings.get(R.string.wrong_email_or_password)
        else -> strings.get(R.string.something_went_wrong_try_again)
    }
    else -> strings.get(R.string.something_went_wrong_try_again)
}
