package com.example.timerboxing

import androidx.annotation.StringRes

fun interface AppStrings {
    fun get(@StringRes id: Int, vararg args: Any): String
}
