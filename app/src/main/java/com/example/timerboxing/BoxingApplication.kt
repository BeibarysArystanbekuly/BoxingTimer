package com.example.timerboxing

import android.app.Application
import com.example.timerboxing.notifications.PushTokens
import com.example.timerboxing.notifications.createPushNotificationChannel
import com.example.timerboxing.di.appModule
import com.example.timerboxing.di.firebaseModule
import com.example.timerboxing.di.networkModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class BoxingApplication : Application() {
    lateinit var pushTokens: PushTokens
        private set

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@BoxingApplication)
            modules(networkModule, firebaseModule, appModule)
        }
        createPushNotificationChannel(this)
        pushTokens = PushTokens().also { it.start() }
    }
}
