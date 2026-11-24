package com.example.timerboxing

import android.app.Application
import com.example.timerboxing.di.appModule
import com.example.timerboxing.di.firebaseModule
import com.example.timerboxing.di.networkModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class BoxingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@BoxingApplication)
            modules(networkModule, firebaseModule, appModule)
        }
    }
}
